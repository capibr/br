package io.github.capibr.boleto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.capibr.core.RandomSource;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class GenerateTest {
    @AfterEach
    void restoreSource() {
        RandomSource.useSource(null);
    }

    /** Todo sorteio devolve o menor valor do seu intervalo; devolve os intervalos pedidos. */
    private static List<List<Integer>> lowest() {
        List<List<Integer>> calls = new ArrayList<>();
        RandomSource.useSource((min, max) -> {
            calls.add(List.of(min, max));
            return min;
        });
        return calls;
    }

    /** Todo sorteio devolve o maior valor do seu intervalo. */
    private static void highest() {
        RandomSource.useSource((min, max) -> max);
    }

    @Test
    void generatesValidBoletosOfBothFamilies() {
        for (int i = 0; i < 200; i++) {
            String bancario = Boleto.generate();
            String arrecadacao = Boleto.generate(BoletoType.ARRECADACAO);
            BoletoInfo info = Boleto.parse(bancario).orElseThrow();
            assertEquals(BoletoType.BANCARIO, info.type());
            assertEquals(47, bancario.length());
            assertNotEquals('8', bancario.charAt(0));
            assertTrue(info.dueFactor() >= 1000 && info.dueFactor() <= 9999);
            assertEquals(BoletoType.ARRECADACAO, Boleto.parse(arrecadacao).orElseThrow().type());
            assertEquals(48, arrecadacao.length());
            assertTrue(Boleto.isValid(Boleto.generate(BoletoType.BANCARIO)));
        }
    }

    @Test
    void drawsEveryPartFromItsRange() {
        List<List<Integer>> calls = lowest();
        assertEquals("00090000010000000000000000000000110000000000000", Boleto.generate());
        List<List<Integer>> expected = new ArrayList<>();
        expected.add(List.of(0, 8));
        for (int i = 0; i < 2; i++) {
            expected.add(List.of(0, 9));
        }
        expected.add(List.of(1000, 9999));
        for (int i = 0; i < 35; i++) {
            expected.add(List.of(0, 9));
        }
        assertEquals(expected, calls);

        calls.clear();
        assertEquals(
                "816900000000000000000000000000000000000000000000",
                Boleto.generate(BoletoType.ARRECADACAO));
        expected.clear();
        expected.add(List.of(0, 7));
        expected.add(List.of(0, 3));
        for (int i = 0; i < 40; i++) {
            expected.add(List.of(0, 9));
        }
        assertEquals(expected, calls);

        highest();
        assertEquals("99999999999999999999099999999990799999999999999", Boleto.generate());
        assertEquals(
                "899099999994999999999997999999999997999999999997",
                Boleto.generate(BoletoType.ARRECADACAO));
        assertEquals(
                "99999.99999 99999.999990 99999.999990 7 99999999999999",
                Boleto.generate(BoletoType.BANCARIO, true));
        assertEquals(
                "89909999999-4 99999999999-7 99999999999-7 99999999999-7",
                Boleto.generate(BoletoType.ARRECADACAO, true));
    }

    @Test
    void skipsTheEightOfArrecadacaoInTheBankCode() {
        RandomSource.useSource((min, max) -> max == 8 ? 8 : 0);
        assertEquals('9', Boleto.generate().charAt(0));
        RandomSource.useSource((min, max) -> max == 8 ? 7 : 0);
        assertEquals('7', Boleto.generate().charAt(0));
    }

    @Test
    void drawsEachSegmentAndValueIdentifier() {
        String segments = "12345679";
        for (int i = 0; i < segments.length(); i++) {
            int index = i;
            RandomSource.useSource((min, max) -> max == 7 ? index : 0);
            assertEquals(segments.charAt(i), Boleto.generate(BoletoType.ARRECADACAO).charAt(1));
        }
        for (int i = 0; i < 4; i++) {
            int index = i;
            RandomSource.useSource((min, max) -> max == 3 ? index : 0);
            String line = Boleto.generate(BoletoType.ARRECADACAO);
            assertEquals("6789".charAt(i), line.charAt(2));
            assertTrue(Boleto.isValid(line), line);
        }
    }

    @Test
    void throwsForANullType() {
        IllegalArgumentException e =
                assertThrows(IllegalArgumentException.class, () -> Boleto.generate(null));
        assertEquals("Unknown boleto type: null", e.getMessage());
    }
}
