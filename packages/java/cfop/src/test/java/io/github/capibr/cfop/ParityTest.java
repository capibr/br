package io.github.capibr.cfop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
import java.util.Optional;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/** Paridade: spec/cfop.json, lido por toda linguagem. Inclua ou altere casos só nesse JSON. */
class ParityTest {
    private static final Gson GSON = new GsonBuilder().serializeNulls().create();

    private static JsonObject spec() throws IOException {
        Path file = SpecFiles.find("cfop.json");
        return JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8))
                .getAsJsonObject();
    }

    private static Stream<Arguments> list(String name) throws IOException {
        List<Arguments> out = new ArrayList<>();
        int i = 0;
        for (JsonElement c : spec().getAsJsonArray(name)) {
            out.add(Arguments.of(i++, c.getAsJsonObject()));
        }
        return out.stream();
    }

    static Stream<Arguments> findCases() throws IOException {
        return list("find");
    }

    static Stream<Arguments> isValidCases() throws IOException {
        return list("isValid");
    }

    static Stream<Arguments> formatCases() throws IOException {
        return list("format");
    }

    static Stream<Arguments> searchCases() throws IOException {
        return list("search");
    }

    @Test
    void isTheCfopSpec() throws IOException {
        JsonObject spec = spec();
        assertEquals("cfop", spec.get("document").getAsString());
        assertFalse(spec.getAsJsonArray("find").isEmpty());
    }

    @Test
    void listsEveryEntryEachAnsweredByFind() throws IOException {
        JsonObject spec = spec();
        List<CfopInfo> entries = Cfop.all();
        assertEquals(spec.get("count").getAsInt(), entries.size());
        List<String> codes = new ArrayList<>();
        for (JsonElement code : spec.getAsJsonArray("codes")) {
            codes.add(code.getAsString());
        }
        assertEquals(codes, entries.stream().map(CfopInfo::code).toList());
        for (CfopInfo entry : entries) {
            assertEquals(Optional.of(entry), Cfop.find(entry.code()));
        }
    }

    @Test
    void findReportsAMissingFile(@TempDir Path dir) {
        FileNotFoundException e =
                assertThrows(FileNotFoundException.class, () -> SpecFiles.find(dir, "nope.json"));
        assertTrue(e.getMessage().startsWith("spec/nope.json not found above "));
    }

    @ParameterizedTest(name = "find case {0}")
    @MethodSource("findCases")
    void find(int index, JsonObject c) {
        JsonPrimitive input = c.getAsJsonPrimitive("input");
        Optional<CfopInfo> info =
                input.isNumber() ? Cfop.find(input.getAsInt()) : Cfop.find(input.getAsString());
        assertEquals(
                c.has("info") ? c.get("info") : null,
                info.map(entry -> GSON.toJsonTree(entry.toMap())).orElse(null));
    }

    @ParameterizedTest(name = "isValid case {0}")
    @MethodSource("isValidCases")
    void isValid(int index, JsonObject c) {
        JsonPrimitive input = c.getAsJsonPrimitive("input");
        String date = c.has("date") ? c.get("date").getAsString() : null;
        if (c.has("error")) {
            assertThrows(IllegalArgumentException.class, () -> isValid(input, date));
        } else {
            assertEquals(c.get("valid").getAsBoolean(), isValid(input, date));
        }
    }

    private static boolean isValid(JsonPrimitive input, String date) {
        if (date == null) {
            return input.isNumber()
                    ? Cfop.isValid(input.getAsInt())
                    : Cfop.isValid(input.getAsString());
        }
        return input.isNumber()
                ? Cfop.isValid(input.getAsInt(), date)
                : Cfop.isValid(input.getAsString(), date);
    }

    @ParameterizedTest(name = "format case {0}")
    @MethodSource("formatCases")
    void format(int index, JsonObject c) {
        JsonPrimitive input = c.getAsJsonPrimitive("input");
        Optional<String> formatted =
                input.isNumber() ? Cfop.format(input.getAsInt()) : Cfop.format(input.getAsString());
        JsonElement expected = c.get("formatted");
        assertEquals(expected.isJsonNull() ? null : expected.getAsString(), formatted.orElse(null));
    }

    @ParameterizedTest(name = "search case {0}")
    @MethodSource("searchCases")
    void search(int index, JsonObject c) {
        List<String> expected = new ArrayList<>();
        for (JsonElement code : c.getAsJsonArray("codes")) {
            expected.add(code.getAsString());
        }
        assertEquals(
                expected,
                Cfop.search(c.get("text").getAsString()).stream().map(CfopInfo::code).toList());
    }
}
