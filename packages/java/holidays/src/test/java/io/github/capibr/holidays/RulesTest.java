package io.github.capibr.feriados;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
import java.util.Locale;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Rules.java é packages/js/feriados/scripts/regras.json, gerado de novo. */
class RulesTest {
    /** Sobe a partir de {@code start} até packages/js/feriados/scripts/regras.json. */
    static Path findSource(Path start) throws FileNotFoundException {
        for (Path dir = start.toAbsolutePath(); dir != null; dir = dir.getParent()) {
            Path candidate = dir.resolve("js/feriados/scripts/regras.json");
            if (Files.isRegularFile(candidate)) {
                return candidate;
            }
        }
        throw new FileNotFoundException("regras.json not found above " + start);
    }

    private static int number(JsonObject rule, String key) {
        JsonElement value = rule.get(key);
        return value == null || value.isJsonNull() ? 0 : value.getAsInt();
    }

    @Test
    void rulesAreRegrasJsonRegenerated() throws IOException {
        JsonObject data =
                JsonParser.parseString(
                                Files.readString(findSource(Path.of("")), StandardCharsets.UTF_8))
                        .getAsJsonObject();
        List<Rule> expected = new ArrayList<>();
        for (JsonElement element : data.getAsJsonArray("rules")) {
            JsonObject rule = element.getAsJsonObject();
            JsonElement uf = rule.get("uf");
            JsonElement easter = rule.get("easter");
            expected.add(
                    new Rule(
                            rule.get("id").getAsString(),
                            rule.get("name").getAsString(),
                            HolidayType.valueOf(
                                    rule.get("type").getAsString().toUpperCase(Locale.ROOT)),
                            uf.isJsonNull() ? null : uf.getAsString(),
                            number(rule, "month"),
                            number(rule, "day"),
                            easter == null || easter.isJsonNull() ? null : easter.getAsInt(),
                            number(rule, "since"),
                            rule.get("law").getAsString()));
        }
        assertEquals(expected, Rules.RULES);
    }

    @Test
    void findSourceReportsAMissingFile(@TempDir Path dir) {
        FileNotFoundException e = assertThrows(FileNotFoundException.class, () -> findSource(dir));
        assertTrue(e.getMessage().startsWith("regras.json not found above "));
    }
}
