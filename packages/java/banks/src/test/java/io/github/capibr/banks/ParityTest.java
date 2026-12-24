package io.github.capibr.banks;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

/** Paridade: spec/banks.json, lido por toda linguagem. Inclua ou altere casos só nesse JSON. */
class ParityTest {
    private static JsonObject spec() throws IOException {
        Path file = SpecFiles.find("banks.json");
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

    static Stream<Arguments> codeCases() throws IOException {
        return list("codeCases");
    }

    static Stream<Arguments> ispbCases() throws IOException {
        return list("ispbCases");
    }

    /**
     * Um participante do spec como o mapa de {@link Bank#toMap()} ({@code null} para JSON null).
     */
    private static Map<String, Object> expected(JsonElement bank) {
        if (bank.isJsonNull()) {
            return null;
        }
        Map<String, Object> map = new LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> e : bank.getAsJsonObject().entrySet()) {
            JsonElement v = e.getValue();
            if (v.isJsonNull()) {
                map.put(e.getKey(), null);
            } else if (v.getAsJsonPrimitive().isBoolean()) {
                map.put(e.getKey(), v.getAsBoolean());
            } else {
                map.put(e.getKey(), v.getAsString());
            }
        }
        return map;
    }

    @Test
    void isTheBanksSpec() throws IOException {
        JsonObject spec = spec();
        assertEquals("banks", spec.get("document").getAsString());
        assertFalse(spec.getAsJsonArray("codeCases").isEmpty());
        assertFalse(spec.getAsJsonArray("ispbCases").isEmpty());
    }

    @Test
    void listsEveryParticipant() throws IOException {
        JsonObject spec = spec();
        List<Bank> all = Banks.all();
        assertEquals(spec.get("count").getAsInt(), all.size());
        assertEquals(
                spec.get("withCode").getAsInt(),
                all.stream().filter(bank -> bank.code() != null).count());
        assertEquals(expected(spec.get("first")), all.get(0).toMap());
        assertEquals(expected(spec.get("last")), all.get(all.size() - 1).toMap());
    }

    @Test
    void findsEveryParticipantByIspbAndThoseWithACodeByTheCode() {
        for (Bank bank : Banks.all()) {
            assertEquals(Optional.of(bank), Banks.findByIspb(bank.ispb()));
            if (bank.code() != null) {
                assertEquals(Optional.of(bank), Banks.findByCode(bank.code()));
            }
        }
    }

    @Test
    void findReportsAMissingFile(@TempDir Path dir) {
        FileNotFoundException e =
                assertThrows(FileNotFoundException.class, () -> SpecFiles.find(dir, "nope.json"));
        assertTrue(e.getMessage().startsWith("spec/nope.json not found above "));
    }

    @ParameterizedTest(name = "code case {0}")
    @MethodSource("codeCases")
    void codeMatchesTheSpec(int index, JsonObject c) {
        JsonPrimitive input = c.getAsJsonPrimitive("input");
        Optional<Bank> bank =
                input.isNumber()
                        ? Banks.findByCode(input.getAsInt())
                        : Banks.findByCode(input.getAsString());
        assertEquals(expected(c.get("bank")), bank.map(Bank::toMap).orElse(null));
    }

    @ParameterizedTest(name = "ISPB case {0}")
    @MethodSource("ispbCases")
    void ispbMatchesTheSpec(int index, JsonObject c) {
        JsonPrimitive input = c.getAsJsonPrimitive("input");
        Optional<Bank> bank =
                input.isNumber()
                        ? Banks.findByIspb(input.getAsInt())
                        : Banks.findByIspb(input.getAsString());
        assertEquals(expected(c.get("bank")), bank.map(Bank::toMap).orElse(null));
    }
}
