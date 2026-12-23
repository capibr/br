package io.github.capibr.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ValuesTest {
    private static Map<String, Object> mapOf(Object... pairs) {
        Map<String, Object> map = new HashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            map.put((String) pairs[i], pairs[i + 1]);
        }
        return map;
    }

    @Test
    void aBuilderWithNothingSetGivesEveryComponentNull() {
        DocumentMeta meta = DocumentMeta.builder().build();
        assertEquals(new DocumentMeta(null, null, null, null, null, null, null), meta);
    }

    @Test
    void theBuilderSetsEachComponent() {
        DocumentMeta meta =
                DocumentMeta.builder()
                        .uf("SP")
                        .type("definitive")
                        .brand("visa")
                        .keyType("email")
                        .isHeadOffice(true)
                        .isAlphanumeric(false)
                        .pattern("mercosul")
                        .build();

        assertEquals("SP", meta.uf());
        assertEquals("definitive", meta.type());
        assertEquals("visa", meta.brand());
        assertEquals("email", meta.keyType());
        assertTrue(meta.isHeadOffice());
        assertFalse(meta.isAlphanumeric());
        assertEquals("mercosul", meta.pattern());
    }

    @Test
    void metaToMapUsesTheCamelCaseKeysInOrder() {
        DocumentMeta meta = new DocumentMeta("SP", "t", "b", "cpf", true, false, "old");
        Map<String, Object> map = meta.toMap();

        assertEquals(
                List.of(
                        "uf",
                        "type",
                        "brand",
                        "keyType",
                        "isHeadOffice",
                        "isAlphanumeric",
                        "pattern"),
                List.copyOf(map.keySet()));
        assertEquals(
                mapOf(
                        "uf", "SP",
                        "type", "t",
                        "brand", "b",
                        "keyType", "cpf",
                        "isHeadOffice", true,
                        "isAlphanumeric", false,
                        "pattern", "old"),
                map);
        assertThrows(UnsupportedOperationException.class, () -> map.put("uf", "RJ"));
    }

    @Test
    void metaToMapKeepsAbsentComponentsAsNull() {
        Map<String, Object> map = DocumentMeta.builder().uf("MG").build().toMap();
        assertEquals(7, map.size());
        assertEquals("MG", map.get("uf"));
        assertTrue(map.containsKey("pattern"));
        assertNull(map.get("pattern"));
    }

    @Test
    void successAndFailureBuildTheExpectedResults() {
        DocumentMeta meta = DocumentMeta.builder().uf("RS").build();

        assertEquals(new ValidationResult(true, null, "1", null), ValidationResult.success("1"));
        assertEquals(
                new ValidationResult(true, null, "1", meta), ValidationResult.success("1", meta));
        assertEquals(
                new ValidationResult(false, ReasonCode.DENIED, "2", null),
                ValidationResult.failure(ReasonCode.DENIED, "2"));
    }

    @Test
    void resultToMapIsShapedLikeTheTypeScriptObject() {
        DocumentMeta meta = DocumentMeta.builder().uf("RS").build();
        Map<String, Object> valid = ValidationResult.success("1", meta).toMap();
        Map<String, Object> invalid =
                ValidationResult.failure(ReasonCode.WRONG_LENGTH, "12").toMap();

        assertEquals(List.of("valid", "reason", "normalized", "meta"), List.copyOf(valid.keySet()));
        assertEquals(
                mapOf("valid", true, "reason", null, "normalized", "1", "meta", meta.toMap()),
                valid);
        assertEquals(
                mapOf("valid", false, "reason", "wrong_length", "normalized", "12", "meta", null),
                invalid);
        assertThrows(UnsupportedOperationException.class, () -> valid.put("valid", false));
    }

    @Test
    void theExceptionCarriesItsContext() {
        ValidationException e = new ValidationException("cpf", ReasonCode.BAD_CHECK_DIGIT, "123");

        assertEquals("cpf", e.document());
        assertSame(ReasonCode.BAD_CHECK_DIGIT, e.reason());
        assertEquals("123", e.normalized());
        assertEquals("cpf: bad_check_digit", e.getMessage());
        assertTrue(RuntimeException.class.isInstance(e));
        assertFalse(Arrays.asList(e.getStackTrace()).isEmpty());
    }
}
