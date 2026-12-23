package io.github.capibr.feriados;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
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

/** Parity: spec/feriados.json, read by every language. Add or change cases only in that JSON. */
class ParityTest {
    private static final Gson GSON = new GsonBuilder().serializeNulls().create();

    private static JsonObject spec() throws IOException {
        Path file = SpecFiles.find("feriados.json");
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

    /** The holiday as the spec writes it: without the law. */
    private static Map<String, Object> plain(Holiday holiday) {
        Map<String, Object> map = new LinkedHashMap<>(holiday.toMap());
        map.remove("law");
        return map;
    }

    private static Object run(JsonObject c) {
        JsonObject args = c.getAsJsonObject("args");
        String uf = args.has("uf") ? args.get("uf").getAsString() : null;
        HolidayOptions options =
                HolidayOptions.defaults()
                        .withUf(uf)
                        .withOptional(args.has("optional") && args.get("optional").getAsBoolean());
        return switch (c.get("function").getAsString()) {
            case "holidays" -> {
                List<Object> list = new ArrayList<>();
                for (Holiday holiday : Feriados.holidays(args.get("year").getAsInt(), uf)) {
                    list.add(plain(holiday));
                }
                yield list;
            }
            case "isHoliday" -> Feriados.isHoliday(args.get("date").getAsString(), options);
            case "nextHoliday" ->
                    plain(Feriados.nextHoliday(args.get("date").getAsString(), options));
            case "easter" -> Feriados.easter(args.get("year").getAsInt()).toString();
            default -> throw new AssertionError(c.get("function"));
        };
    }

    @Test
    void isTheFeriadosSpec() throws IOException {
        JsonObject spec = spec();
        assertEquals("feriados", spec.get("document").getAsString());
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
