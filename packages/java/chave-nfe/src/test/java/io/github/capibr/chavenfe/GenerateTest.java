package io.github.capibr.chavenfe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.capibr.core.RandomSource;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class GenerateTest {
    private static final List<String> MODELS =
            List.of("55", "57", "58", "62", "63", "64", "65", "66", "67", "75", "76", "99");

    @AfterEach
    void restoreSource() {
        RandomSource.useSource(null);
    }

    @Test
    void generatesAnUnformattedKeyWithANumericCnpjByDefault() {
        for (int i = 0; i < 20; i++) {
            String key = ChaveNfe.generate();
            assertTrue(key.matches("[0-9]{20}55[0-9]{22}"), key);
            assertTrue(ChaveNfe.isValid(key));
        }
    }

    @Test
    void generatesValidKeysOfEveryModel() {
        for (String model : MODELS) {
            for (int i = 0; i < 50; i++) {
                ChaveNfeInfo info = ChaveNfe.parse(ChaveNfe.generate(model)).orElseThrow();
                assertEquals(model, info.model());
                assertEquals(IssuerType.CNPJ, info.issuerType());
                assertTrue(info.month() >= 1 && info.month() <= 12);
            }
        }
    }

    @Test
    void generatesKeysWithAnAlphanumericCnpjWhenAsked() {
        for (int i = 0; i < 50; i++) {
            String key = ChaveNfe.generateAlphanumeric("57", false);
            assertTrue(ChaveNfe.validate(key).meta().isAlphanumeric(), key);
            assertEquals("57", ChaveNfe.parse(key).orElseThrow().model());
            assertTrue(ChaveNfe.validate(ChaveNfe.generateAlphanumeric()).meta().isAlphanumeric());
        }
    }

    @Test
    void formatsWhenAsked() {
        String key = ChaveNfe.generate("65", true);
        assertTrue(key.matches("([0-9]{4} ){10}[0-9]{4}"), key);
        assertTrue(ChaveNfe.isValid(key));
        String alphanumeric = ChaveNfe.generateAlphanumeric("55", true);
        assertTrue(alphanumeric.matches("([0-9A-Z]{4} ){10}[0-9A-Z]{4}"), alphanumeric);
        assertTrue(ChaveNfe.isValid(alphanumeric));
    }

    /**
     * Devolve {@code first} nos primeiros sorteios (cada um escolhido do seu intervalo pela função)
     * e depois números sorteados de verdade: o gerador de CNPJ sorteia de novo um número de dígitos
     * todos iguais.
     */
    private static List<List<Integer>> draw(int count, java.util.function.IntBinaryOperator first) {
        List<List<Integer>> calls = new ArrayList<>();
        java.util.Random random = new java.util.Random(7);
        RandomSource.useSource((min, max) -> {
            calls.add(List.of(min, max));
            return calls.size() <= count
                    ? first.applyAsInt(min, max)
                    : min + random.nextInt(max - min + 1);
        });
        return calls;
    }

    @Test
    void drawsTheStateAndTheMonthFromTheirWholeRanges() {
        List<List<Integer>> calls = draw(4, (min, max) -> min);
        assertTrue(ChaveNfe.generate().startsWith("110001"));
        assertEquals(
                List.of(List.of(0, 26), List.of(0, 9), List.of(0, 9), List.of(1, 12)),
                calls.subList(0, 4));
        assertEquals(List.of(0, 9), calls.get(calls.size() - 1));
        draw(4, (min, max) -> max);
        String key = ChaveNfe.generate();
        assertTrue(key.startsWith("539912"), key);
    }

    @Test
    void drawsEveryState() {
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < 27; i++) {
            int index = i;
            draw(1, (min, max) -> index);
            seen.add(ChaveNfe.generate().substring(0, 2));
        }
        assertEquals(27, seen.size());
    }

    @Test
    void throwsForAnUnknownModel() {
        assertEquals(
                "Unknown model: 01",
                assertThrows(IllegalArgumentException.class, () -> ChaveNfe.generate("01"))
                        .getMessage());
        assertEquals(
                "Unknown model: null",
                assertThrows(IllegalArgumentException.class, () -> ChaveNfe.generate(null))
                        .getMessage());
        assertThrows(
                IllegalArgumentException.class, () -> ChaveNfe.generateAlphanumeric("56", false));
    }
}
