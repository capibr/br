package io.github.capibr.numbertowords;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class NumberToWordsTest {
    private static final CardinalOptions FEMININE = CardinalOptions.defaults().withFeminine(true);

    private static void assertMessage(String message, Runnable call) {
        assertEquals(message, assertThrows(IllegalArgumentException.class, call::run).getMessage());
    }

    @Test
    void writesEveryNumberBelowTwenty() {
        List<String> words = new ArrayList<>();
        for (int n = 0; n < 20; n++) {
            words.add(NumberToWords.cardinal(n));
        }
        assertEquals(
                List.of(
                        "zero",
                        "um",
                        "dois",
                        "três",
                        "quatro",
                        "cinco",
                        "seis",
                        "sete",
                        "oito",
                        "nove",
                        "dez",
                        "onze",
                        "doze",
                        "treze",
                        "catorze",
                        "quinze",
                        "dezesseis",
                        "dezessete",
                        "dezoito",
                        "dezenove"),
                words);
    }

    @Test
    void writesEveryNumberBelowOneHundred() {
        assertEquals("vinte", NumberToWords.cardinal(20));
        assertEquals("vinte e um", NumberToWords.cardinal(21));
        assertEquals("trinta e dois", NumberToWords.cardinal(32));
        assertEquals("quarenta", NumberToWords.cardinal(40));
        assertEquals("cinquenta e cinco", NumberToWords.cardinal(55));
        assertEquals("sessenta", NumberToWords.cardinal(60));
        assertEquals("setenta e sete", NumberToWords.cardinal(77));
        assertEquals("oitenta", NumberToWords.cardinal(80));
        assertEquals("noventa", NumberToWords.cardinal(90));
        assertEquals("noventa e nove", NumberToWords.cardinal(99));
    }

    @Test
    void writesTheHundreds() {
        assertEquals("cem", NumberToWords.cardinal(100));
        assertEquals("cento e um", NumberToWords.cardinal(101));
        assertEquals("cento e dez", NumberToWords.cardinal(110));
        assertEquals("duzentos", NumberToWords.cardinal(200));
        assertEquals("trezentos e três", NumberToWords.cardinal(303));
        assertEquals("quatrocentos", NumberToWords.cardinal(400));
        assertEquals("quinhentos", NumberToWords.cardinal(500));
        assertEquals("seiscentos", NumberToWords.cardinal(600));
        assertEquals("setecentos", NumberToWords.cardinal(700));
        assertEquals("oitocentos", NumberToWords.cardinal(800));
        assertEquals("novecentos e noventa e nove", NumberToWords.cardinal(999));
        assertEquals("duzentas", NumberToWords.cardinal(200, FEMININE));
        assertEquals("cem", NumberToWords.cardinal(100, FEMININE));
        assertEquals("cento e uma", NumberToWords.cardinal(101, FEMININE));
        assertEquals("cento e duas", NumberToWords.cardinal(102, FEMININE));
        assertEquals("trezentas e duas", NumberToWords.cardinal(302, FEMININE));
    }

    @Test
    void joinsTheClassesWithEOnlyBeforeARoundHundredOrANumberBelowOneHundred() {
        assertEquals("mil", NumberToWords.cardinal(1000));
        assertEquals("mil e um", NumberToWords.cardinal(1001));
        assertEquals("mil e noventa e nove", NumberToWords.cardinal(1099));
        assertEquals("mil e cem", NumberToWords.cardinal(1100));
        assertEquals("mil cento e um", NumberToWords.cardinal(1101));
        assertEquals("mil e duzentos", NumberToWords.cardinal(1200));
        assertEquals("mil duzentos e dez", NumberToWords.cardinal(1210));
        assertEquals("mil novecentos e noventa e nove", NumberToWords.cardinal(1999));
        assertEquals("dois mil", NumberToWords.cardinal(2000));
        assertEquals("cem mil", NumberToWords.cardinal(100000));
        assertEquals("cento e um mil", NumberToWords.cardinal(101000));
        assertEquals("um milhão e um", NumberToWords.cardinal(1000001));
        assertEquals("um milhão e cem mil e cem", NumberToWords.cardinal(1100100));
        assertEquals(
                "um milhão duzentos e trinta e quatro mil quinhentos e sessenta e sete",
                NumberToWords.cardinal(1234567));
    }

    @Test
    void writesEveryClassUpToTheQuadrillions() {
        assertEquals("um milhão", NumberToWords.cardinal(1_000_000));
        assertEquals("dois milhões", NumberToWords.cardinal(2_000_000));
        assertEquals("um bilhão", NumberToWords.cardinal(1_000_000_000L));
        assertEquals("três bilhões", NumberToWords.cardinal(3_000_000_000L));
        assertEquals("um trilhão", NumberToWords.cardinal(1_000_000_000_000L));
        assertEquals("quatro trilhões", NumberToWords.cardinal(4_000_000_000_000L));
        assertEquals("um quatrilhão", NumberToWords.cardinal(1_000_000_000_000_000L));
        assertEquals(
                "cinco quatrilhões",
                NumberToWords.cardinal(BigInteger.valueOf(5_000_000_000_000_000L)));
    }

    @Test
    void keepsMillionsMasculineInTheFeminine() {
        assertEquals("uma", NumberToWords.cardinal(1, FEMININE));
        assertEquals("duas", NumberToWords.cardinal(2, FEMININE));
        assertEquals("três", NumberToWords.cardinal(3, FEMININE));
        assertEquals("mil e uma", NumberToWords.cardinal(1001, FEMININE));
        assertEquals("duzentas e uma mil", NumberToWords.cardinal(201000, FEMININE));
        assertEquals("um milhão", NumberToWords.cardinal(1000000, FEMININE));
        assertEquals("duzentos milhões", NumberToWords.cardinal(200000000, FEMININE));
        assertEquals(
                "dois milhões e duzentas mil e duas", NumberToWords.cardinal(2200002, FEMININE));
        assertEquals("doze", NumberToWords.cardinal(12, FEMININE));
        assertEquals("vinte e duas", NumberToWords.cardinal(22, FEMININE));
    }

    @Test
    void takesLongsBigIntegersAndDigitStrings() {
        assertEquals("menos um", NumberToWords.cardinal(-1));
        assertEquals("zero", NumberToWords.cardinal(-0));
        assertEquals("doze", NumberToWords.cardinal(BigInteger.valueOf(12)));
        assertEquals("menos doze", NumberToWords.cardinal(BigInteger.valueOf(-12)));
        assertEquals(
                "menos doze",
                NumberToWords.cardinal(BigInteger.valueOf(-12), CardinalOptions.defaults()));
        assertEquals("doze", NumberToWords.cardinal("0012"));
        assertEquals("menos doze", NumberToWords.cardinal("-0012"));
        assertEquals("zero", NumberToWords.cardinal("000"));
        assertEquals("zero", NumberToWords.cardinal("-000"));
        assertEquals(
                "nove quatrilhões e sete trilhões cento e noventa e nove bilhões duzentos e cinquenta"
                        + " e quatro milhões setecentos e quarenta mil novecentos e noventa e um",
                NumberToWords.cardinal(9007199254740991L));
    }

    @Test
    void rejectsWhatIsNotAWholeNumberUpTo18Digits() {
        assertMessage("Expected an integer, got \"1e3\".", () -> NumberToWords.cardinal("1e3"));
        for (String value : List.of("12 ", "--1", "+5", "", "1.5", "\u0665")) {
            assertThrows(
                    IllegalArgumentException.class, () -> NumberToWords.cardinal(value), value);
        }
        assertMessage(
                "Up to 999 quatrilhões (18 digits).",
                () -> NumberToWords.cardinal(BigInteger.TEN.pow(18)));
        assertMessage(
                "Up to 999 quatrilhões (18 digits).", () -> NumberToWords.cardinal(Long.MAX_VALUE));
        assertMessage(
                "Up to 999 quatrilhões (18 digits).", () -> NumberToWords.cardinal(Long.MIN_VALUE));
        assertTrue(
                NumberToWords.cardinal("000999999999999999999")
                        .startsWith("novecentos e noventa e nove quatrilhões"));
        assertMessage(
                "Expected an integer, got \"null\".", () -> NumberToWords.cardinal((String) null));
        assertMessage(
                "Expected a number or a string of digits.",
                () -> NumberToWords.cardinal((BigInteger) null));
    }

    @Test
    void writesReaisAndCents() {
        assertEquals("um real e um centavo", NumberToWords.currency(101));
        assertEquals("um real", NumberToWords.currency(100));
        assertEquals("um real e noventa e nove centavos", NumberToWords.currency(199));
        assertEquals("dez reais", NumberToWords.currency(1000));
        assertEquals("mil reais", NumberToWords.currency(100000));
        assertEquals("nove centavos", NumberToWords.currency(9));
        assertEquals("um centavo", NumberToWords.currency(1));
        assertEquals("zero reais", NumberToWords.currency(0));
        assertEquals("dez centavos", NumberToWords.currency(BigInteger.TEN));
        assertEquals("menos dez centavos", NumberToWords.currency(-10));
        assertEquals(
                "menos um real",
                NumberToWords.currency(BigInteger.valueOf(-100), CurrencyOptions.defaults()));
    }

    @Test
    void saysDeReaisAfterARoundMillionOrMore() {
        assertEquals("um milhão de reais", NumberToWords.currency("1000000"));
        assertEquals("dez milhões de reais", NumberToWords.currency("10000000"));
        assertEquals("um bilhão e um milhão de reais", NumberToWords.currency("1001000000"));
        assertEquals("um trilhão de reais", NumberToWords.currency("1000000000000"));
        assertEquals("um milhão e um reais", NumberToWords.currency("1000001"));
        assertEquals("um milhão e cem reais", NumberToWords.currency("1000100"));
        assertEquals("cem mil reais", NumberToWords.currency("100000"));
        assertEquals("dois milhões de reais e dez centavos", NumberToWords.currency("2000000.10"));
    }

    @Test
    void readsStringsAsReaisWithUpToTwoDecimals() {
        assertEquals("dois reais", NumberToWords.currency("2"));
        assertEquals("dois reais e cinco centavos", NumberToWords.currency("2,05"));
        assertEquals("dois reais e cinquenta centavos", NumberToWords.currency("2.5"));
        assertEquals("um centavo", NumberToWords.currency("0.01"));
        assertEquals("zero reais", NumberToWords.currency("-0.00"));
        assertEquals("menos um real", NumberToWords.currency("-1"));
        assertEquals("noventa e nove reais e noventa centavos", NumberToWords.currency("0099,90"));
        assertMessage(
                "Expected an amount like 1234.56 or 1234,56, got \"2,055\".",
                () -> NumberToWords.currency("2,055"));
        for (String value : List.of(".5", "1 000", "1,", "R$ 1,00", "+1", "")) {
            assertThrows(
                    IllegalArgumentException.class, () -> NumberToWords.currency(value), value);
        }
        assertMessage(
                "Expected an amount like 1234.56 or 1234,56, got \"null\".",
                () -> NumberToWords.currency((String) null));
        assertMessage(
                "Expected a number or a string of digits.",
                () -> NumberToWords.currency((BigInteger) null));
    }

    @Test
    void limitsTheReaisTo18Digits() {
        assertTrue(NumberToWords.currency("999999999999999999").endsWith(" reais"));
        assertMessage(
                "Up to 999 quatrilhões de reais (18 digits).",
                () -> NumberToWords.currency(BigInteger.TEN.pow(20)));
        assertMessage(
                "Up to 999 quatrilhões de reais (18 digits).",
                () -> NumberToWords.currency("1000000000000000000"));
        assertTrue(
                NumberToWords.currency(BigInteger.TEN.pow(20).subtract(BigInteger.ONE))
                        .endsWith("noventa e nove centavos"));
    }

    @Test
    void canWriteTheAlternateFourteen() {
        CurrencyOptions alternateFourteen = CurrencyOptions.defaults().withAlternateFourteen(true);
        assertEquals(
                "quatorze reais e quatorze centavos",
                NumberToWords.currency(1414, alternateFourteen));
        assertEquals("quatorze reais", NumberToWords.currency("14", alternateFourteen));
        assertEquals("catorze reais e catorze centavos", NumberToWords.currency(1414));
        assertEquals(
                "mil quinhentos e dezesseis",
                NumberToWords.cardinal(
                        1516, CardinalOptions.defaults().withAlternateFourteen(true)));
        assertEquals(
                "quatorze mil e quatorze",
                NumberToWords.cardinal(
                        14014, CardinalOptions.defaults().withAlternateFourteen(true)));
        assertEquals("catorze", NumberToWords.cardinal(14));
    }

    @Test
    void writesOrdinalUnitsTensAndHundreds() {
        List<String> units =
                List.of(
                        "primeiro",
                        "segundo",
                        "terceiro",
                        "quarto",
                        "quinto",
                        "sexto",
                        "sétimo",
                        "oitavo",
                        "nono");
        for (int i = 0; i < units.size(); i++) {
            assertEquals(units.get(i), NumberToWords.ordinal(i + 1));
        }
        List<String> tens =
                List.of(
                        "décimo",
                        "vigésimo",
                        "trigésimo",
                        "quadragésimo",
                        "quinquagésimo",
                        "sexagésimo",
                        "septuagésimo",
                        "octogésimo",
                        "nonagésimo");
        for (int i = 0; i < tens.size(); i++) {
            assertEquals(tens.get(i), NumberToWords.ordinal((i + 1) * 10L));
        }
        List<String> hundreds =
                List.of(
                        "centésimo",
                        "ducentésimo",
                        "tricentésimo",
                        "quadringentésimo",
                        "quingentésimo",
                        "sexcentésimo",
                        "septingentésimo",
                        "octingentésimo",
                        "noningentésimo");
        for (int i = 0; i < hundreds.size(); i++) {
            assertEquals(hundreds.get(i), NumberToWords.ordinal((i + 1) * 100L));
        }
        assertEquals("milésimo", NumberToWords.ordinal(1000));
        assertEquals("milésimo noningentésimo nonagésimo nono", NumberToWords.ordinal(1999));
        assertEquals("milésimo primeiro", NumberToWords.ordinal(1001));
        assertEquals("centésimo quinto", NumberToWords.ordinal(105));
        assertEquals("noningentésimo nonagésimo nono", NumberToWords.ordinal(999));
    }

    @Test
    void writesTheFeminineOrdinals() {
        OrdinalOptions feminine = OrdinalOptions.defaults().withFeminine(true);
        assertEquals("primeira", NumberToWords.ordinal(1, feminine));
        assertEquals(
                "milésima noningentésima nonagésima nona", NumberToWords.ordinal(1999, feminine));
        assertEquals("segundo", NumberToWords.ordinal(2, feminine.withFeminine(false)));
        assertEquals("vigésima segunda", NumberToWords.ordinal("22", feminine));
    }

    @Test
    void ordinalTakesStringsAndChecksTheRange() {
        assertEquals("quarto", NumberToWords.ordinal("0004"));
        assertMessage("An ordinal goes from 1 to 1999.", () -> NumberToWords.ordinal(0));
        assertMessage("An ordinal goes from 1 to 1999.", () -> NumberToWords.ordinal(2000));
        assertMessage("An ordinal goes from 1 to 1999.", () -> NumberToWords.ordinal(-1));
        assertMessage("An ordinal goes from 1 to 1999.", () -> NumberToWords.ordinal("-1"));
        assertMessage("An ordinal goes from 1 to 1999.", () -> NumberToWords.ordinal("-0"));
        assertMessage("An ordinal goes from 1 to 1999.", () -> NumberToWords.ordinal("10000"));
        assertMessage(
                "An ordinal goes from 1 to 1999.", () -> NumberToWords.ordinal("99999999999"));
        assertMessage(
                "An ordinal goes from 1 to 1999.",
                () -> NumberToWords.ordinal("99999999999999999999999"));
        assertMessage("Expected an integer, got \"x\".", () -> NumberToWords.ordinal("x"));
    }

    @Test
    void options() {
        assertEquals(new CardinalOptions(false, false), CardinalOptions.defaults());
        assertEquals(new CardinalOptions(true, true), FEMININE.withAlternateFourteen(true));
        assertEquals(
                new CardinalOptions(false, true),
                new CardinalOptions(true, true).withFeminine(false));
        assertEquals(
                new CardinalOptions(true, false),
                new CardinalOptions(true, true).withAlternateFourteen(false));
        assertEquals(new CurrencyOptions(false), CurrencyOptions.defaults());
        assertEquals(
                new CurrencyOptions(true), CurrencyOptions.defaults().withAlternateFourteen(true));
        assertEquals(new OrdinalOptions(false), OrdinalOptions.defaults());
        assertEquals(new OrdinalOptions(true), OrdinalOptions.defaults().withFeminine(true));
    }
}
