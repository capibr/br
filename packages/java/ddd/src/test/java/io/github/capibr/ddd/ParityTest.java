package io.github.capibr.ddd;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.Gson;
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

/** Paridade: spec/ddd.json, lido por toda linguagem. Inclua ou altere casos só nesse JSON. */
class ParityTest {
    private static final Gson GSON = new Gson();

    private static JsonObject spec() throws IOException {
        Path file = SpecFiles.find("ddd.json");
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

    static Stream<Arguments> cases() throws IOException {
        return list("cases");
    }

    static Stream<Arguments> byUfCases() throws IOException {
        return list("byUf");
    }

    @Test
    void isTheDddSpec() throws IOException {
        JsonObject spec = spec();
        assertEquals("ddd", spec.get("document").getAsString());
        assertFalse(spec.getAsJsonArray("cases").isEmpty());
        assertEquals(spec.get("count").getAsInt(), Ddd.all().size());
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
        JsonPrimitive input = c.getAsJsonPrimitive("input");
        Optional<DddInfo> info =
                input.isNumber() ? Ddd.info(input.getAsInt()) : Ddd.info(input.getAsString());
        boolean valid =
                input.isNumber() ? Ddd.isValid(input.getAsInt()) : Ddd.isValid(input.getAsString());
        assertEquals(c.get("valid").getAsBoolean(), valid, "valid");
        assertEquals(
                c.has("info") ? c.get("info") : null,
                info.map(i -> GSON.toJsonTree(i.toMap())).orElse(null),
                "info");
    }

    @ParameterizedTest(name = "byUf {0}")
    @MethodSource("byUfCases")
    void byUfMatchesTheSpec(int index, JsonObject c) {
        assertEquals(c.get("ddds"), GSON.toJsonTree(Ddd.byUf(c.get("uf").getAsString())));
    }
}
