package io.github.capibr.ie;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import io.github.capibr.core.ReasonCode;
import io.github.capibr.core.ValidationResult;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/** Parity: spec/ie.json, read by every language. Add or change cases only in that JSON. */
class ParityTest {
    private static final List<String> META_KEYS =
            List.of("uf", "type", "brand", "keyType", "isMatriz", "isAlphanumeric", "pattern");

    private static JsonObject spec() throws IOException {
        Path file = SpecFiles.find("ie.json");
        return JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8))
                .getAsJsonObject();
    }

    private static Stream<Arguments> list(String key) throws IOException {
        List<Arguments> out = new ArrayList<>();
        int i = 0;
        for (JsonElement c : spec().getAsJsonArray(key)) {
            out.add(Arguments.of(i++, c.getAsJsonObject()));
        }
        return out.stream();
    }

    static Stream<Arguments> cases() throws IOException {
        return list("cases");
    }

    static Stream<Arguments> stateCases() throws IOException {
        return list("stateCases");
    }

    /** The spec's meta with every field it leaves out as null, as DocumentMeta.toMap() gives. */
    private static Map<String, Object> expectedMeta(JsonObject meta) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (String key : META_KEYS) {
            JsonElement value = meta.get(key);
            if (value == null || value.isJsonNull()) {
                map.put(key, null);
            } else if (value.getAsJsonPrimitive().isBoolean()) {
                map.put(key, value.getAsBoolean());
            } else {
                map.put(key, value.getAsString());
            }
        }
        return map;
    }

    /**
     * validate() as the spec reads it: an unknown state throws InvalidStateRuleException from the
     * constructor, and its reason and normalized value stand in for the result.
     */
    private static ValidationResult outcome(String value, String state) {
        try {
            return Ie.validate(value, state);
        } catch (InvalidStateRuleException e) {
            return ValidationResult.failure(e.reason(), e.normalized());
        }
    }

    /** A new Ie with the state as the spec writes it: the IBGE code or a string. */
    private static Ie ie(String value, JsonPrimitive state) {
        return state.isNumber()
                ? new Ie(value, state.getAsInt())
                : new Ie(value, state.getAsString());
    }

    @Test
    void isTheIeSpec() throws IOException {
        JsonObject spec = spec();
        assertEquals("ie", spec.get("document").getAsString());
        assertFalse(spec.getAsJsonArray("cases").isEmpty());
        assertFalse(spec.getAsJsonArray("stateCases").isEmpty());
    }

    @Test
    void findReportsAMissingFile(@TempDir Path dir) {
        FileNotFoundException e =
                assertThrows(FileNotFoundException.class, () -> SpecFiles.find(dir, "nope.json"));
        assertTrue(e.getMessage().startsWith("spec/nope.json not found above "));
    }

    @ParameterizedTest(name = "case {0}")
    @MethodSource("cases")
    void matchesTheSpec(int index, JsonObject c) {
        String input = c.get("input").getAsString();
        String state = c.get("state").getAsString();
        ValidationResult result = outcome(input, state);

        assertEquals(c.get("valid").getAsBoolean(), result.valid(), "valid");
        assertEquals(
                c.has("reason") ? c.get("reason").getAsString() : null,
                result.reason() == null ? null : result.reason().code(),
                "reason");
        if (c.has("normalized")) {
            assertEquals(c.get("normalized").getAsString(), result.normalized(), "normalized");
            assertEquals(c.get("normalized").getAsString(), Ie.strip(input), "strip");
        }
        if (c.has("formatted")) {
            assertEquals(c.get("formatted").getAsString(), Ie.format(input, state), "formatted");
        }
        if (!result.valid()) {
            assertNull(result.meta(), "meta");
        } else if (c.has("meta")) {
            // A field the spec leaves out is expected to be null.
            JsonElement meta = c.get("meta");
            assertEquals(
                    meta.isJsonNull() ? null : expectedMeta(meta.getAsJsonObject()),
                    result.meta() == null ? null : result.meta().toMap(),
                    "meta");
        }
    }

    @ParameterizedTest(name = "state case {0}")
    @MethodSource("stateCases")
    void resolvesTheStateAsTheSpecSays(int index, JsonObject c) {
        String input = c.get("input").getAsString();
        JsonPrimitive state = c.getAsJsonPrimitive("state");
        if (c.get("uf").isJsonNull()) {
            InvalidStateRuleException e =
                    assertThrows(InvalidStateRuleException.class, () -> ie(input, state));
            assertEquals(ReasonCode.UNKNOWN_UF, e.reason());
        } else {
            assertEquals(c.get("uf").getAsString(), ie(input, state).validate().meta().uf());
        }
    }
}
