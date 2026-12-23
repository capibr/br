package io.github.capibr.ddd;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.Gson;
import com.google.gson.JsonParser;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Codes.java é packages/js/ddd/scripts/codigos-nacionais.json, gerado de novo. */
class CodesTest {
    /** Sobe a partir de {@code start} até packages/js/ddd/scripts/codigos-nacionais.json. */
    static Path findSource(Path start) throws FileNotFoundException {
        for (Path dir = start.toAbsolutePath(); dir != null; dir = dir.getParent()) {
            Path candidate = dir.resolve("js/ddd/scripts/codigos-nacionais.json");
            if (Files.isRegularFile(candidate)) {
                return candidate;
            }
        }
        throw new FileNotFoundException("codigos-nacionais.json not found above " + start);
    }

    @Test
    void codesAreTheJsonRegenerated() throws IOException {
        assertEquals(
                JsonParser.parseString(
                                Files.readString(findSource(Path.of("")), StandardCharsets.UTF_8))
                        .getAsJsonObject()
                        .get("codes"),
                new Gson().toJsonTree(Codes.CODES.stream().map(DddInfo::toMap).toList()));
    }

    @Test
    void findSourceReportsAMissingFile(@TempDir Path dir) {
        FileNotFoundException e = assertThrows(FileNotFoundException.class, () -> findSource(dir));
        assertTrue(e.getMessage().startsWith("codigos-nacionais.json not found above "));
    }
}
