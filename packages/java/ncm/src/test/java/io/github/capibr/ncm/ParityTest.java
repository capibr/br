package io.github.capibr.ncm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/** Paridade: spec/ncm.json, lido por toda linguagem. Inclua ou altere casos só nesse JSON. */
class ParityTest {
    private static final Gson GSON = new Gson();
    private static final Type MAP = Map.class;

    private static JsonObject spec() throws IOException {
        Path file = SpecFiles.find("ncm.json");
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

    static Stream<Arguments> formatCases() throws IOException {
        return list("format");
    }

    static Stream<Arguments> chapterCases() throws IOException {
        return list("chapter");
    }

    static Stream<Arguments> searchCases() throws IOException {
        return list("search");
    }

    static Stream<Arguments> isValidOnCases() throws IOException {
        return list("isValidOn");
    }

    /** Um valor do JSON como o Gson o lê num mapa, para comparar com {@code toMap()}. */
    private static Object plain(JsonElement element) {
        return element == null || element.isJsonNull() ? null : GSON.fromJson(element, MAP);
    }

    @Test
    void isTheNcmSpecWithTheCountsOfTheEmbeddedData() throws IOException {
        JsonObject spec = spec();
        JsonObject counts = spec.getAsJsonObject("counts");
        assertEquals("ncm", spec.get("document").getAsString());
        assertEquals(counts.get("items").getAsInt(), Data.ROWS.size());
        assertEquals(counts.get("codes").getAsInt(), Data.LEAVES.size());
        assertEquals(
                counts.get("chapters").getAsInt(),
                Data.ROWS.keySet().stream().filter(code -> code.length() == 2).count());
        assertEquals(
                counts.get("endedPeriods").getAsInt(),
                Data.PERIODS.values().stream().mapToInt(List::size).sum());
    }

    @Test
    void findReportsAMissingFile(@TempDir Path dir) {
        assertThrows(FileNotFoundException.class, () -> SpecFiles.find(dir, "nope.json"));
    }

    @ParameterizedTest(name = "case {0}")
    @MethodSource("cases")
    void isValidAndFind(int i, JsonObject c) {
        String input = c.get("input").getAsString();
        assertEquals(c.get("valid").getAsBoolean(), Ncm.isValid(input), input);
        assertEquals(
                plain(c.get("find")),
                plain(GSON.toJsonTree(Ncm.find(input).map(NcmInfo::toMap).orElse(null))),
                input);
    }

    @ParameterizedTest(name = "format case {0}")
    @MethodSource("formatCases")
    void format(int i, JsonObject c) {
        String input = c.get("input").getAsString();
        JsonElement expected = c.get("formatted");
        assertEquals(
                expected.isJsonNull() ? null : expected.getAsString(),
                Ncm.format(input).orElse(null),
                input);
    }

    @ParameterizedTest(name = "chapter case {0}")
    @MethodSource("chapterCases")
    void chapter(int i, JsonObject c) {
        String input = c.get("input").getAsString();
        assertEquals(
                plain(c.get("chapter")),
                plain(GSON.toJsonTree(Ncm.chapter(input).map(NcmItem::toMap).orElse(null))),
                input);
    }

    @ParameterizedTest(name = "search case {0}")
    @MethodSource("searchCases")
    void search(int i, JsonObject c) {
        String text = c.get("text").getAsString();
        List<NcmInfo> found =
                c.has("limit") ? Ncm.search(text, c.get("limit").getAsInt()) : Ncm.search(text);
        List<String> expected = new ArrayList<>();
        c.getAsJsonArray("codes").forEach(code -> expected.add(code.getAsString()));
        assertEquals(expected, found.stream().map(NcmInfo::code).toList(), text);
    }

    @Test
    void searchRejectsTheLimitsOfSearchLimitErrors() throws IOException {
        for (JsonElement limit : spec().getAsJsonArray("searchLimitErrors")) {
            assertThrows(
                    IllegalArgumentException.class,
                    () -> Ncm.search("cavalos", limit.getAsInt()),
                    limit.toString());
        }
    }

    @ParameterizedTest(name = "isValidOn case {0}")
    @MethodSource("isValidOnCases")
    void isValidOn(int i, JsonObject c) {
        String input = c.get("input").getAsString();
        String date = c.get("date").getAsString();
        assertEquals(c.get("valid").getAsBoolean(), Ncm.isValidOn(input, date), input + " " + date);
    }

    @Test
    void isValidOnRejectsTheDatesOfDateErrors() throws IOException {
        for (JsonElement date : spec().getAsJsonArray("dateErrors")) {
            assertThrows(
                    IllegalArgumentException.class,
                    () -> Ncm.isValidOn("01012100", date.getAsString()),
                    date.getAsString());
        }
    }
}
