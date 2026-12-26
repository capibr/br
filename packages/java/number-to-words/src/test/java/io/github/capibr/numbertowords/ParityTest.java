package io.github.capibr.numbertowords;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Paridade: spec/number-to-words.json, lido por toda linguagem. Inclua ou altere casos só nesse
 * JSON.
 */
class ParityTest {
    private static final Gson GSON = new GsonBuilder().serializeNulls().create();

    private static JsonObject spec() throws IOException {
        Path file = SpecFiles.find("number-to-words.json");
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

    private static boolean flag(JsonObject args, String name) {
        return args.has(name) && args.get(name).getAsBoolean();
    }

    /** Um número JSON como long (é sempre inteiro), uma string JSON como está. */
    private static Object run(JsonObject c) {
        JsonObject args = c.getAsJsonObject("args");
        JsonPrimitive value = args.getAsJsonPrimitive("value");
        String function = c.get("function").getAsString();
        if (function.equals("cardinal")) {
            CardinalOptions options =
                    CardinalOptions.defaults()
                            .withFeminine(flag(args, "feminine"))
                            .withAlternateFourteen(flag(args, "alternateFourteen"));
            return value.isNumber()
                    ? NumberToWords.cardinal(value.getAsLong(), options)
                    : NumberToWords.cardinal(value.getAsString(), options);
        }
        if (function.equals("currency")) {
            CurrencyOptions options =
                    CurrencyOptions.defaults()
                            .withAlternateFourteen(flag(args, "alternateFourteen"));
            return value.isNumber()
                    ? NumberToWords.currency(value.getAsLong(), options)
                    : NumberToWords.currency(value.getAsString(), options);
        }
        assertEquals("ordinal", function);
        OrdinalOptions options = OrdinalOptions.defaults().withFeminine(flag(args, "feminine"));
        return value.isNumber()
                ? NumberToWords.ordinal(value.getAsLong(), options)
                : NumberToWords.ordinal(value.getAsString(), options);
    }

    @Test
    void isTheNumberToWordsSpec() throws IOException {
        JsonObject spec = spec();
        assertEquals("number-to-words", spec.get("document").getAsString());
        assertTrue(spec.getAsJsonArray("cases").size() >= 30);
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
        if (c.has("error") && c.get("error").getAsBoolean()) {
            assertThrows(IllegalArgumentException.class, () -> run(c));
        } else {
            assertEquals(c.get("expected"), GSON.toJsonTree(run(c)));
        }
    }
}
