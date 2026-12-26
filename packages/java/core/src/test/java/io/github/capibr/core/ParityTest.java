package io.github.capibr.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Paridade: ReasonCode confere com spec/schema/reasons.json, lido por toda linguagem. */
class ParityTest {
    @Test
    void reasonCodesMatchTheSpecInOrder() throws IOException {
        String json =
                Files.readString(SpecFiles.find("schema/reasons.json"), StandardCharsets.UTF_8);
        List<JsonElement> reasons = new ArrayList<>();
        JsonParser.parseString(json).getAsJsonArray().forEach(reasons::add);
        reasons.sort(Comparator.comparingInt(r -> r.getAsJsonObject().get("order").getAsInt()));
        List<String> ordered =
                reasons.stream().map(r -> r.getAsJsonObject().get("code").getAsString()).toList();

        assertEquals(ordered, Arrays.stream(ReasonCode.values()).map(ReasonCode::code).toList());
    }

    @Test
    void findReportsAMissingFile(@TempDir Path dir) {
        FileNotFoundException e =
                assertThrows(FileNotFoundException.class, () -> SpecFiles.find(dir, "nope.json"));
        assertTrue(e.getMessage().startsWith("spec/nope.json not found above "));
    }
}
