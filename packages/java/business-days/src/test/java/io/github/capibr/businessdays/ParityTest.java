package io.github.capibr.businessdays;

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
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Paridade: spec/business-days.json, lido por toda linguagem. Inclua ou altere casos só nesse JSON.
 */
class ParityTest {
    private static final Gson GSON = new GsonBuilder().serializeNulls().create();

    private static JsonObject spec() throws IOException {
        Path file = SpecFiles.find("business-days.json");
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

    private static Object run(JsonObject c) {
        JsonObject args = c.getAsJsonObject("args");
        BusinessDayOptions options =
                BusinessDayOptions.defaults()
                        .withUf(args.has("uf") ? args.get("uf").getAsString() : null)
                        .withOptional(args.has("optional") && args.get("optional").getAsBoolean());
        return switch (c.get("function").getAsString()) {
            case "isBusinessDay" ->
                    BusinessDays.isBusinessDay(args.get("date").getAsString(), options);
            case "addBusinessDays" ->
                    BusinessDays.addBusinessDays(
                                    args.get("date").getAsString(),
                                    args.get("amount").getAsInt(),
                                    options)
                            .toString();
            case "businessDaysBetween" ->
                    BusinessDays.businessDaysBetween(
                            args.get("start").getAsString(),
                            args.get("end").getAsString(),
                            options);
            case "nextBusinessDay" ->
                    BusinessDays.nextBusinessDay(args.get("date").getAsString(), options)
                            .toString();
            default -> throw new AssertionError(c.get("function"));
        };
    }

    @Test
    void isTheBusinessDaysSpec() throws IOException {
        JsonObject spec = spec();
        assertEquals("business-days", spec.get("document").getAsString());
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
