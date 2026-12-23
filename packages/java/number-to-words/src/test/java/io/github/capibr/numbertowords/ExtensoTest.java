package io.github.capibr.numbertowords;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class ExtensoTest {
    private static final NumeroOptions FEMININO = NumeroOptions.defaults().withFeminino(true);

    private static void assertMessage(String message, Runnable call) {
        assertEquals(message, assertThrows(IllegalArgumentException.class, call::run).getMessage());
    }

    @Test
    void writesEveryNumberBelowTwenty() {
        List<String> words = new ArrayList<>();
        for (int n = 0; n < 20; n++) {
            words.add(Extenso.numero(n));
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
        assertEquals("vinte", Extenso.numero(20));
        assertEquals("vinte e um", Extenso.numero(21));
        assertEquals("trinta e dois", Extenso.numero(32));
        assertEquals("quarenta", Extenso.numero(40));
        assertEquals("cinquenta e cinco", Extenso.numero(55));
        assertEquals("sessenta", Extenso.numero(60));
        assertEquals("setenta e sete", Extenso.numero(77));
        assertEquals("oitenta", Extenso.numero(80));
        assertEquals("noventa", Extenso.numero(90));
        assertEquals("noventa e nove", Extenso.numero(99));
    }

    @Test
    void writesTheHundreds() {
        assertEquals("cem", Extenso.numero(100));
        assertEquals("cento e um", Extenso.numero(101));
        assertEquals("cento e dez", Extenso.numero(110));
        assertEquals("duzentos", Extenso.numero(200));
        assertEquals("trezentos e três", Extenso.numero(303));
        assertEquals("quatrocentos", Extenso.numero(400));
        assertEquals("quinhentos", Extenso.numero(500));
        assertEquals("seiscentos", Extenso.numero(600));
        assertEquals("setecentos", Extenso.numero(700));
        assertEquals("oitocentos", Extenso.numero(800));
        assertEquals("novecentos e noventa e nove", Extenso.numero(999));
        assertEquals("duzentas", Extenso.numero(200, FEMININO));
        assertEquals("cem", Extenso.numero(100, FEMININO));
        assertEquals("cento e uma", Extenso.numero(101, FEMININO));
        assertEquals("cento e duas", Extenso.numero(102, FEMININO));
        assertEquals("trezentas e duas", Extenso.numero(302, FEMININO));
    }

    @Test
    void joinsTheClassesWithEOnlyBeforeARoundHundredOrANumberBelowOneHundred() {
        assertEquals("mil", Extenso.numero(1000));
        assertEquals("mil e um", Extenso.numero(1001));
        assertEquals("mil e noventa e nove", Extenso.numero(1099));
        assertEquals("mil e cem", Extenso.numero(1100));
        assertEquals("mil cento e um", Extenso.numero(1101));
        assertEquals("mil e duzentos", Extenso.numero(1200));
        assertEquals("mil duzentos e dez", Extenso.numero(1210));
        assertEquals("mil novecentos e noventa e nove", Extenso.numero(1999));
        assertEquals("dois mil", Extenso.numero(2000));
        assertEquals("cem mil", Extenso.numero(100000));
        assertEquals("cento e um mil", Extenso.numero(101000));
        assertEquals("um milhão e um", Extenso.numero(1000001));
        assertEquals("um milhão e cem mil e cem", Extenso.numero(1100100));
        assertEquals(
                "um milhão duzentos e trinta e quatro mil quinhentos e sessenta e sete",
                Extenso.numero(1234567));
    }

    @Test
    void writesEveryClassUpToTheQuatrilhoes() {
        assertEquals("um milhão", Extenso.numero(1_000_000));
        assertEquals("dois milhões", Extenso.numero(2_000_000));
        assertEquals("um bilhão", Extenso.numero(1_000_000_000L));
        assertEquals("três bilhões", Extenso.numero(3_000_000_000L));
        assertEquals("um trilhão", Extenso.numero(1_000_000_000_000L));
        assertEquals("quatro trilhões", Extenso.numero(4_000_000_000_000L));
        assertEquals("um quatrilhão", Extenso.numero(1_000_000_000_000_000L));
        assertEquals(
                "cinco quatrilhões", Extenso.numero(BigInteger.valueOf(5_000_000_000_000_000L)));
    }

    @Test
    void keepsMillionsMasculineInTheFeminine() {
        assertEquals("uma", Extenso.numero(1, FEMININO));
        assertEquals("duas", Extenso.numero(2, FEMININO));
        assertEquals("três", Extenso.numero(3, FEMININO));
        assertEquals("mil e uma", Extenso.numero(1001, FEMININO));
        assertEquals("duzentas e uma mil", Extenso.numero(201000, FEMININO));
        assertEquals("um milhão", Extenso.numero(1000000, FEMININO));
        assertEquals("duzentos milhões", Extenso.numero(200000000, FEMININO));
        assertEquals("dois milhões e duzentas mil e duas", Extenso.numero(2200002, FEMININO));
        assertEquals("doze", Extenso.numero(12, FEMININO));
        assertEquals("vinte e duas", Extenso.numero(22, FEMININO));
    }

    @Test
    void takesLongsBigIntegersAndDigitStrings() {
        assertEquals("menos um", Extenso.numero(-1));
        assertEquals("zero", Extenso.numero(-0));
        assertEquals("doze", Extenso.numero(BigInteger.valueOf(12)));
        assertEquals("menos doze", Extenso.numero(BigInteger.valueOf(-12)));
        assertEquals(
                "menos doze", Extenso.numero(BigInteger.valueOf(-12), NumeroOptions.defaults()));
        assertEquals("doze", Extenso.numero("0012"));
        assertEquals("menos doze", Extenso.numero("-0012"));
        assertEquals("zero", Extenso.numero("000"));
        assertEquals("zero", Extenso.numero("-000"));
        assertEquals(
                "nove quatrilhões e sete trilhões cento e noventa e nove bilhões duzentos e cinquenta"
                        + " e quatro milhões setecentos e quarenta mil novecentos e noventa e um",
                Extenso.numero(9007199254740991L));
    }

    @Test
    void rejectsWhatIsNotAWholeNumberUpTo18Digits() {
        assertMessage("Expected an integer, got \"1e3\".", () -> Extenso.numero("1e3"));
        for (String value : List.of("12 ", "--1", "+5", "", "1.5", "\u0665")) {
            assertThrows(IllegalArgumentException.class, () -> Extenso.numero(value), value);
        }
        assertMessage(
                "Up to 999 quatrilhões (18 digits).", () -> Extenso.numero(BigInteger.TEN.pow(18)));
        assertMessage("Up to 999 quatrilhões (18 digits).", () -> Extenso.numero(Long.MAX_VALUE));
        assertMessage("Up to 999 quatrilhões (18 digits).", () -> Extenso.numero(Long.MIN_VALUE));
        assertTrue(
                Extenso.numero("000999999999999999999")
                        .startsWith("novecentos e noventa e nove quatrilhões"));
        assertMessage("Expected an integer, got \"null\".", () -> Extenso.numero((String) null));
        assertMessage(
                "Expected a number or a string of digits.",
                () -> Extenso.numero((BigInteger) null));
    }

    @Test
    void writesReaisAndCentavos() {
        assertEquals("um real e um centavo", Extenso.moeda(101));
        assertEquals("um real", Extenso.moeda(100));
        assertEquals("um real e noventa e nove centavos", Extenso.moeda(199));
        assertEquals("dez reais", Extenso.moeda(1000));
        assertEquals("mil reais", Extenso.moeda(100000));
        assertEquals("nove centavos", Extenso.moeda(9));
        assertEquals("um centavo", Extenso.moeda(1));
        assertEquals("zero reais", Extenso.moeda(0));
        assertEquals("dez centavos", Extenso.moeda(BigInteger.TEN));
        assertEquals("menos dez centavos", Extenso.moeda(-10));
        assertEquals(
                "menos um real", Extenso.moeda(BigInteger.valueOf(-100), MoedaOptions.defaults()));
    }

    @Test
    void saysDeReaisAfterARoundMillionOrMore() {
        assertEquals("um milhão de reais", Extenso.moeda("1000000"));
        assertEquals("dez milhões de reais", Extenso.moeda("10000000"));
        assertEquals("um bilhão e um milhão de reais", Extenso.moeda("1001000000"));
        assertEquals("um trilhão de reais", Extenso.moeda("1000000000000"));
        assertEquals("um milhão e um reais", Extenso.moeda("1000001"));
        assertEquals("um milhão e cem reais", Extenso.moeda("1000100"));
        assertEquals("cem mil reais", Extenso.moeda("100000"));
        assertEquals("dois milhões de reais e dez centavos", Extenso.moeda("2000000.10"));
    }

    @Test
    void readsStringsAsReaisWithUpToTwoDecimals() {
        assertEquals("dois reais", Extenso.moeda("2"));
        assertEquals("dois reais e cinco centavos", Extenso.moeda("2,05"));
        assertEquals("dois reais e cinquenta centavos", Extenso.moeda("2.5"));
        assertEquals("um centavo", Extenso.moeda("0.01"));
        assertEquals("zero reais", Extenso.moeda("-0.00"));
        assertEquals("menos um real", Extenso.moeda("-1"));
        assertEquals("noventa e nove reais e noventa centavos", Extenso.moeda("0099,90"));
        assertMessage(
                "Expected an amount like 1234.56 or 1234,56, got \"2,055\".",
                () -> Extenso.moeda("2,055"));
        for (String value : List.of(".5", "1 000", "1,", "R$ 1,00", "+1", "")) {
            assertThrows(IllegalArgumentException.class, () -> Extenso.moeda(value), value);
        }
        assertMessage(
                "Expected an amount like 1234.56 or 1234,56, got \"null\".",
                () -> Extenso.moeda((String) null));
        assertMessage(
                "Expected a number or a string of digits.", () -> Extenso.moeda((BigInteger) null));
    }

    @Test
    void limitsTheReaisTo18Digits() {
        assertTrue(Extenso.moeda("999999999999999999").endsWith(" reais"));
        assertMessage(
                "Up to 999 quatrilhões de reais (18 digits).",
                () -> Extenso.moeda(BigInteger.TEN.pow(20)));
        assertMessage(
                "Up to 999 quatrilhões de reais (18 digits).",
                () -> Extenso.moeda("1000000000000000000"));
        assertTrue(
                Extenso.moeda(BigInteger.TEN.pow(20).subtract(BigInteger.ONE))
                        .endsWith("noventa e nove centavos"));
    }

    @Test
    void canWriteQuatorze() {
        MoedaOptions quatorze = MoedaOptions.defaults().withQuatorze(true);
        assertEquals("quatorze reais e quatorze centavos", Extenso.moeda(1414, quatorze));
        assertEquals("quatorze reais", Extenso.moeda("14", quatorze));
        assertEquals("catorze reais e catorze centavos", Extenso.moeda(1414));
        assertEquals(
                "mil quinhentos e dezesseis",
                Extenso.numero(1516, NumeroOptions.defaults().withQuatorze(true)));
        assertEquals(
                "quatorze mil e quatorze",
                Extenso.numero(14014, NumeroOptions.defaults().withQuatorze(true)));
        assertEquals("catorze", Extenso.numero(14));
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
            assertEquals(units.get(i), Extenso.ordinal(i + 1));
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
            assertEquals(tens.get(i), Extenso.ordinal((i + 1) * 10L));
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
            assertEquals(hundreds.get(i), Extenso.ordinal((i + 1) * 100L));
        }
        assertEquals("milésimo", Extenso.ordinal(1000));
        assertEquals("milésimo noningentésimo nonagésimo nono", Extenso.ordinal(1999));
        assertEquals("milésimo primeiro", Extenso.ordinal(1001));
        assertEquals("centésimo quinto", Extenso.ordinal(105));
        assertEquals("noningentésimo nonagésimo nono", Extenso.ordinal(999));
    }

    @Test
    void writesTheFeminineOrdinals() {
        OrdinalOptions feminina = OrdinalOptions.defaults().withFeminino(true);
        assertEquals("primeira", Extenso.ordinal(1, feminina));
        assertEquals("milésima noningentésima nonagésima nona", Extenso.ordinal(1999, feminina));
        assertEquals("segundo", Extenso.ordinal(2, feminina.withFeminino(false)));
        assertEquals("vigésima segunda", Extenso.ordinal("22", feminina));
    }

    @Test
    void ordinalTakesStringsAndChecksTheRange() {
        assertEquals("quarto", Extenso.ordinal("0004"));
        assertMessage("An ordinal goes from 1 to 1999.", () -> Extenso.ordinal(0));
        assertMessage("An ordinal goes from 1 to 1999.", () -> Extenso.ordinal(2000));
        assertMessage("An ordinal goes from 1 to 1999.", () -> Extenso.ordinal(-1));
        assertMessage("An ordinal goes from 1 to 1999.", () -> Extenso.ordinal("-1"));
        assertMessage("An ordinal goes from 1 to 1999.", () -> Extenso.ordinal("-0"));
        assertMessage("An ordinal goes from 1 to 1999.", () -> Extenso.ordinal("10000"));
        assertMessage("An ordinal goes from 1 to 1999.", () -> Extenso.ordinal("99999999999"));
        assertMessage(
                "An ordinal goes from 1 to 1999.",
                () -> Extenso.ordinal("99999999999999999999999"));
        assertMessage("Expected an integer, got \"x\".", () -> Extenso.ordinal("x"));
    }

    @Test
    void options() {
        assertEquals(new NumeroOptions(false, false), NumeroOptions.defaults());
        assertEquals(new NumeroOptions(true, true), FEMININO.withQuatorze(true));
        assertEquals(
                new NumeroOptions(false, true), new NumeroOptions(true, true).withFeminino(false));
        assertEquals(
                new NumeroOptions(true, false), new NumeroOptions(true, true).withQuatorze(false));
        assertEquals(new MoedaOptions(false), MoedaOptions.defaults());
        assertEquals(new MoedaOptions(true), MoedaOptions.defaults().withQuatorze(true));
        assertEquals(new OrdinalOptions(false), OrdinalOptions.defaults());
        assertEquals(new OrdinalOptions(true), OrdinalOptions.defaults().withFeminino(true));
    }
}
