package io.github.capibr.telefone;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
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
import java.util.Optional;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/** Parity: spec/telefone.json, read by every language. Add or change cases only in that JSON. */
class ParityTest {
    private static final Gson GSON = new GsonBuilder().serializeNulls().create();

    private static final List<String> META_KEYS =
            List.of("uf", "type", "brand", "keyType", "isMatriz", "isAlphanumeric", "pattern");

    private static JsonObject spec() throws IOException {
        Path file = SpecFiles.find("telefone.json");
        return JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8))
                .getAsJsonObject();
    }

    static Stream<Arguments> cases() throws IOException {
        List<Arguments> out = new ArrayList<>();
        int i = 0;
        for (JsonElement c : spec().getAsJsonArray("cases")) {
            out.add(Arguments.of(i++, c.getAsJsonObject()));
        }
        return out.stream();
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

    @Test
    void isTheTelefoneSpec() throws IOException {
        JsonObject spec = spec();
        assertEquals("telefone", spec.get("document").getAsString());
        assertFalse(spec.getAsJsonArray("cases").isEmpty());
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
        ValidationResult result = Telefone.validate(input);

        assertEquals(c.get("valid").getAsBoolean(), result.valid(), "valid");
        assertEquals(
                c.has("reason") ? c.get("reason").getAsString() : null,
                result.reason() == null ? null : result.reason().code(),
                "reason");
        if (c.has("normalized")) {
            assertEquals(c.get("normalized").getAsString(), result.normalized(), "normalized");
            assertEquals(c.get("normalized").getAsString(), Telefone.strip(input), "strip");
        }
        if (c.has("formatted")) {
            assertEquals(c.get("formatted").getAsString(), Telefone.format(input), "formatted");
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
        if (c.has("e164")) {
            assertEquals(c.get("e164").getAsString(), Telefone.formatE164(input), "e164");
        }
        if (c.has("info")) {
            JsonElement info = c.get("info");
            assertEquals(
                    info.isJsonNull() ? null : info,
                    Telefone.info(input).map(i -> GSON.toJsonTree(i.toMap())).orElse(null),
                    "info");
        } else {
            assertEquals(Optional.empty(), Telefone.info(input), "info");
        }
    }
}
