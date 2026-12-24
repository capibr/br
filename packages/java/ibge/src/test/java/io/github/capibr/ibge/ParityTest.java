package io.github.capibr.ibge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/** Paridade: spec/ibge.json, lido por toda linguagem. Inclua ou altere casos só nesse JSON. */
class ParityTest {
    private static final Gson GSON = new Gson();

    private static JsonObject spec() throws IOException {
        Path file = SpecFiles.find("ibge.json");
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

    static Stream<Arguments> findStateCases() throws IOException {
        return list("findState");
    }

    static Stream<Arguments> findMunicipalityCases() throws IOException {
        return list("findMunicipality");
    }

    static Stream<Arguments> isValidCases() throws IOException {
        return list("isValidMunicipalityCode");
    }

    static Stream<Arguments> municipalitiesCases() throws IOException {
        return list("municipalities");
    }

    static Stream<Arguments> searchCases() throws IOException {
        return list("searchMunicipalities");
    }

    /** O SHA-256 das linhas, cada uma terminada por quebra de linha, como o spec o descreve. */
    private static String digest(List<String> lines) throws NoSuchAlgorithmException {
        String text = lines.stream().map(line -> line + "\n").collect(Collectors.joining());
        return HexFormat.of()
                .formatHex(
                        MessageDigest.getInstance("SHA-256")
                                .digest(text.getBytes(StandardCharsets.UTF_8)));
    }

    private static String line(Map<String, Object> map) {
        return map.values().stream().map(String::valueOf).collect(Collectors.joining("|"));
    }

    private static JsonElement tree(Object value) {
        return GSON.toJsonTree(value);
    }

    @Test
    void isTheIbgeSpec() throws IOException {
        JsonObject spec = spec();
        assertEquals("ibge", spec.get("document").getAsString());
        assertFalse(spec.getAsJsonArray("findState").isEmpty());
    }

    @Test
    void findReportsAMissingFile(@TempDir Path dir) {
        FileNotFoundException e =
                assertThrows(FileNotFoundException.class, () -> SpecFiles.find(dir, "nope.json"));
        assertTrue(e.getMessage().startsWith("spec/nope.json not found above "));
    }

    @Test
    void listsTheStatesTheSameInEveryLanguage() throws IOException, NoSuchAlgorithmException {
        JsonObject spec = spec();
        List<Map<String, Object>> states = Ibge.states().stream().map(StateInfo::toMap).toList();
        assertEquals(spec.get("stateCount").getAsInt(), states.size());
        assertEquals(spec.get("states"), tree(states));
        assertEquals(
                spec.get("statesSha256").getAsString(),
                digest(states.stream().map(ParityTest::line).toList()));
    }

    @Test
    void listsTheMunicipalitiesTheSameInEveryLanguage()
            throws IOException, NoSuchAlgorithmException {
        JsonObject spec = spec();
        List<Municipality> all = Ibge.municipalities();
        assertEquals(spec.get("municipalityCount").getAsInt(), all.size());
        assertEquals(
                spec.get("municipalitiesSha256").getAsString(),
                digest(all.stream().map(m -> line(m.toMap())).toList()));
    }

    @Test
    void acceptsTheCodesPublishedWithACheckDigitOutsideTheRule() throws IOException {
        for (JsonElement code : spec().getAsJsonArray("checkDigitExceptions")) {
            assertTrue(Ibge.isValidMunicipalityCode(code.getAsInt()), code.toString());
            assertEquals(code.getAsInt(), Ibge.findMunicipality(code.getAsInt()).get().code());
        }
    }

    @ParameterizedTest(name = "findState {0}")
    @MethodSource("findStateCases")
    void findStateMatchesTheSpec(int index, JsonObject c) {
        JsonPrimitive input = c.getAsJsonPrimitive("input");
        var found =
                input.isNumber()
                        ? Ibge.findState(input.getAsInt())
                        : Ibge.findState(input.getAsString());
        assertEquals(c.get("state"), found.map(s -> tree(s.toMap())).orElse(JsonNull.INSTANCE));
    }

    @ParameterizedTest(name = "findMunicipality {0}")
    @MethodSource("findMunicipalityCases")
    void findMunicipalityMatchesTheSpec(int index, JsonObject c) {
        JsonPrimitive input = c.getAsJsonPrimitive("input");
        var found =
                input.isNumber()
                        ? Ibge.findMunicipality(input.getAsInt())
                        : Ibge.findMunicipality(input.getAsString());
        assertEquals(
                c.get("municipality"), found.map(m -> tree(m.toMap())).orElse(JsonNull.INSTANCE));
    }

    @ParameterizedTest(name = "isValidMunicipalityCode {0}")
    @MethodSource("isValidCases")
    void isValidMunicipalityCodeMatchesTheSpec(int index, JsonObject c) {
        JsonPrimitive input = c.getAsJsonPrimitive("input");
        boolean valid =
                input.isNumber()
                        ? Ibge.isValidMunicipalityCode(input.getAsInt())
                        : Ibge.isValidMunicipalityCode(input.getAsString());
        assertEquals(c.get("valid").getAsBoolean(), valid);
    }

    @ParameterizedTest(name = "municipalities {0}")
    @MethodSource("municipalitiesCases")
    void municipalitiesMatchesTheSpec(int index, JsonObject c) {
        List<Municipality> list;
        if (!c.has("uf")) {
            list = Ibge.municipalities();
        } else if (c.get("uf").isJsonNull()) {
            list = Ibge.municipalities((String) null);
        } else if (c.getAsJsonPrimitive("uf").isNumber()) {
            list = Ibge.municipalities(c.get("uf").getAsInt());
        } else {
            list = Ibge.municipalities(c.get("uf").getAsString());
        }
        assertEquals(c.get("count").getAsInt(), list.size());
        assertEquals(c.get("first"), list.isEmpty() ? null : tree(list.get(0).code()));
        assertEquals(c.get("last"), list.isEmpty() ? null : tree(list.get(list.size() - 1).code()));
    }

    @ParameterizedTest(name = "searchMunicipalities {0}")
    @MethodSource("searchCases")
    void searchMunicipalitiesMatchesTheSpec(int index, JsonObject c) {
        String name = c.get("name").getAsString();
        List<Municipality> list;
        if (!c.has("uf")) {
            list = Ibge.searchMunicipalities(name);
        } else if (c.get("uf").isJsonNull()) {
            list = Ibge.searchMunicipalities(name, (String) null);
        } else if (c.getAsJsonPrimitive("uf").isNumber()) {
            list = Ibge.searchMunicipalities(name, c.get("uf").getAsInt());
        } else {
            list = Ibge.searchMunicipalities(name, c.get("uf").getAsString());
        }
        assertEquals(c.get("codes"), tree(list.stream().map(Municipality::code).toList()));
    }
}
