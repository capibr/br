package io.github.capibr.telefone;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.capibr.core.RandomSource;
import io.github.capibr.core.ReasonCode;
import io.github.capibr.core.ValidationException;
import io.github.capibr.ddd.Ddd;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntBinaryOperator;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class GenerateTest {
    @AfterEach
    void restoreSource() {
        RandomSource.useSource(null);
    }

    /**
     * {@code first} responde ao primeiro sorteio, depois vêm sorteios de verdade; devolve os
     * intervalos pedidos.
     */
    private static List<List<Integer>> draw(IntBinaryOperator first) {
        List<List<Integer>> calls = new ArrayList<>();
        java.util.Random random = new java.util.Random(3);
        RandomSource.useSource((min, max) -> {
            calls.add(List.of(min, max));
            return calls.size() == 1
                    ? first.applyAsInt(min, max)
                    : min + random.nextInt(max - min + 1);
        });
        return calls;
    }

    @Test
    void generatesValidNumbersOfEveryKind() {
        for (TelefoneType type : TelefoneType.values()) {
            for (int i = 0; i < 300; i++) {
                String value = Telefone.generate(type);
                assertEquals(type, Telefone.info(value).orElseThrow().type(), type + " " + value);
            }
        }
    }

    @Test
    void usesMobileByDefaultAndTheRangesInUse() {
        for (int i = 0; i < 300; i++) {
            String mobile = Telefone.generate();
            assertTrue(mobile.matches("[1-9]{2}9[0-9]{8}"), mobile);
            String landline = Telefone.generate(TelefoneType.LANDLINE);
            assertTrue(landline.matches("[1-9]{2}[2-5][0-9]{7}"), landline);
            String satellite = Telefone.generate(TelefoneType.SATELLITE);
            assertTrue(satellite.matches("[1-9]{2}700[0-9]{6}"), satellite);
        }
    }

    @Test
    void keepsTheAreaCodeItIsGivenInAnyAcceptedForm() {
        assertTrue(Telefone.generate(TelefoneType.MOBILE, "61", false).matches("619[0-9]{8}"));
        assertTrue(Telefone.generate(TelefoneType.LANDLINE, 21, false).matches("21[2-5][0-9]{7}"));
        assertTrue(Telefone.generate(TelefoneType.MOBILE, "(011)", false).matches("119[0-9]{8}"));
        assertTrue(Telefone.generate(TelefoneType.SATELLITE, "31", false).matches("31700[0-9]{6}"));
    }

    @Test
    void drawsTheAreaCodeAmongThe67InForceWhenNoneIsGiven() {
        int count = Ddd.all().size();
        List<List<Integer>> calls = draw((min, max) -> min);
        assertEquals("11", Telefone.generate(TelefoneType.MOBILE).substring(0, 2));
        assertEquals(List.of(0, count - 1), calls.get(0));
        draw((min, max) -> max);
        assertEquals("99", Telefone.generate(TelefoneType.MOBILE).substring(0, 2));
        calls = draw((min, max) -> 4);
        assertEquals("4", Telefone.generate(TelefoneType.LANDLINE, "11", false).substring(2, 3));
        assertEquals(List.of(2, 5), calls.get(0));
        draw((min, max) -> max);
        assertEquals("5", Telefone.generate(TelefoneType.LANDLINE, "11", false).substring(2, 3));
        draw((min, max) -> min);
        assertEquals("2", Telefone.generate(TelefoneType.LANDLINE, "11", false).substring(2, 3));
    }

    @Test
    void drawsAmongTheCodesAndSeriesOfTheKindAskedFor() {
        List<List<Integer>> calls = draw((min, max) -> 1);
        assertEquals("0303", Telefone.generate(TelefoneType.SHARED_COST).substring(0, 4));
        assertEquals(List.of(0, 1), calls.get(0));
        draw((min, max) -> 0);
        assertEquals("0300", Telefone.generate(TelefoneType.SHARED_COST).substring(0, 4));
        List<String> emergency = new ArrayList<>();
        ShortCodes.SHORT_CODES.forEach((code, kind) -> {
            if (kind == TelefoneType.EMERGENCY) {
                emergency.add(code);
            }
        });
        calls = draw((min, max) -> min);
        assertEquals("100", Telefone.generate(TelefoneType.EMERGENCY));
        assertEquals(List.of(List.of(0, emergency.size() - 1)), calls);
        draw((min, max) -> max);
        assertEquals("911", Telefone.generate(TelefoneType.EMERGENCY));
        calls = draw((min, max) -> min);
        assertEquals(
                "08000000000".substring(0, 4),
                Telefone.generate(TelefoneType.TOLL_FREE).substring(0, 4));
        assertEquals(List.of(0, 0), calls.get(0));
        assertEquals(8, calls.size());
    }

    @Test
    void ignoresTheAreaCodeForNumbersWithoutOne() {
        assertTrue(Telefone.generate(TelefoneType.TOLL_FREE, "20", false).matches("0800[0-9]{7}"));
        assertTrue(Telefone.generate(TelefoneType.EMERGENCY, 20, false).matches("[0-9]{3}"));
    }

    @Test
    void formatsWhenAsked() {
        assertTrue(
                Telefone.generate(TelefoneType.MOBILE, "11", true)
                        .matches("\\(11\\) 9[0-9]{4}-[0-9]{4}"));
        assertTrue(
                Telefone.generate(TelefoneType.LANDLINE, "11", true)
                        .matches("\\(11\\) [2-5][0-9]{3}-[0-9]{4}"));
        assertTrue(
                Telefone.generate(TelefoneType.TOLL_FREE, true).matches("0800 [0-9]{3} [0-9]{4}"));
        assertTrue(Telefone.generate(TelefoneType.MOBILE, false).matches("[0-9]{2}9[0-9]{8}"));
        assertTrue(Telefone.generate(TelefoneType.MOBILE, "11", false).matches("119[0-9]{8}"));
    }

    @Test
    void throwsForAnAreaCodeThatIsNotInForce() {
        ValidationException e =
                assertThrows(
                        ValidationException.class,
                        () -> Telefone.generate(TelefoneType.MOBILE, "20", false));
        assertEquals("telefone", e.document());
        assertEquals(ReasonCode.UNKNOWN_UF, e.reason());
        assertEquals("20", e.normalized());
        assertEquals(
                "52",
                assertThrows(
                                ValidationException.class,
                                () -> Telefone.generate(TelefoneType.LANDLINE, 52, false))
                        .normalized());
    }

    @Test
    void throwsForANullType() {
        assertEquals(
                "telefone: unknown type null",
                assertThrows(IllegalArgumentException.class, () -> Telefone.generate(null))
                        .getMessage());
    }
}
