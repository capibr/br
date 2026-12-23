package io.github.capibr.telefone;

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
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * ShortCodes.java é packages/js/telefone/scripts/codigos-utilidade-publica.json, gerado de novo.
 */
class ShortCodesTest {
    /** Sobe a partir de {@code start} até o arquivo JSON. */
    static Path findSource(Path start) throws FileNotFoundException {
        for (Path dir = start.toAbsolutePath(); dir != null; dir = dir.getParent()) {
            Path candidate = dir.resolve("js/telefone/scripts/codigos-utilidade-publica.json");
            if (Files.isRegularFile(candidate)) {
                return candidate;
            }
        }
        throw new FileNotFoundException("codigos-utilidade-publica.json not found above " + start);
    }

    @Test
    void shortCodesAreTheJsonRegenerated() throws IOException {
        JsonObject data =
                JsonParser.parseString(
                                Files.readString(findSource(Path.of("")), StandardCharsets.UTF_8))
                        .getAsJsonObject();
        Map<String, String> expected = new LinkedHashMap<>();
        for (JsonElement element : data.getAsJsonArray("codes")) {
            JsonObject code = element.getAsJsonObject();
            expected.put(code.get("code").getAsString(), code.get("type").getAsString());
        }
        Map<String, String> actual = new LinkedHashMap<>();
        ShortCodes.SHORT_CODES.forEach((code, type) -> actual.put(code, type.code()));
        assertEquals(expected, actual);
        assertEquals(String.join(",", expected.keySet()), String.join(",", actual.keySet()));
        assertThrows(
                UnsupportedOperationException.class,
                () -> ShortCodes.SHORT_CODES.put("1", TelefoneType.EMERGENCY));
    }

    @Test
    void findSourceReportsAMissingFile(@TempDir Path dir) {
        FileNotFoundException e = assertThrows(FileNotFoundException.class, () -> findSource(dir));
        assertTrue(e.getMessage().startsWith("codigos-utilidade-publica.json not found above "));
    }
}
