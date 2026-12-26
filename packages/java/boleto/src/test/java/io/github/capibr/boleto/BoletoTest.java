package io.github.capibr.boleto;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.capibr.core.DocumentMeta;
import io.github.capibr.core.ReasonCode;
import io.github.capibr.core.ValidationException;
import io.github.capibr.core.ValidationResult;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class BoletoTest {
    /** Exemplo resolvido do Santander (Cash Management, Código de Barras, Cobrança, v36). */
    private static final String SANTANDER_LINE = "03399028270335666124357800201014820460000027371";

    private static final String SANTANDER_BARCODE = "03398204600000273719028203356661245780020101";

    /** Exemplo resolvido do Bradesco (Manual 4008.524.0121, v17). */
    private static final String BRADESCO_LINE =
            "23790.03102 40031.772003 28009.527905 7 10010000000000";

    private static ReasonCode reason(String value) {
        return new Boleto(value).validate().reason();
    }

    @Test
    void validatesTheBanksWorkedExamples() {
        assertTrue(Boleto.isValid(SANTANDER_LINE));
        assertTrue(Boleto.isValid(SANTANDER_BARCODE));
        assertTrue(Boleto.isValid(BRADESCO_LINE));
        assertFalse(Boleto.isValid("1"));
    }

    @Test
    void acceptsOnly44And47And48Digits() {
        for (int length : new int[] {0, 1, 43, 45, 46, 49, 50}) {
            assertEquals(ReasonCode.WRONG_LENGTH, reason("1".repeat(length)), "length " + length);
        }
    }

    @Test
    void keepsTheDigitsOnly() {
        assertEquals(SANTANDER_LINE, Boleto.strip("linha: " + SANTANDER_LINE + "!"));
        assertTrue(Boleto.isValid("linha: " + SANTANDER_LINE + "!"));
    }

    @Test
    void acceptsOnlyTheCurrencyCodes9And0InABankBoleto() {
        String other = "34101150000000123451090000000000000000000001";
        assertTrue(Boleto.isValid(other));
        assertEquals("0", Boleto.parse(other).orElseThrow().currencyCode());
        assertTrue(Boleto.isValid("34101090070000000000000000000018115000000012345"));
        // Mesmos campos com as moedas 1, 5 e 3: os dígitos verificadores conferem, a moeda não.
        assertEquals(
                ReasonCode.INVALID_FORMAT, reason("23719204600000273719028203356661245780020101"));
        assertEquals(
                ReasonCode.INVALID_FORMAT, reason("23756204600000273719028203356661245780020101"));
        assertEquals(
                ReasonCode.INVALID_FORMAT,
                reason("23739028200335666124357800201014220460000027371"));
    }

    @Test
    void reportsTheFamilyInMeta() {
        assertEquals(
                new ValidationResult(
                        true, null, SANTANDER_LINE, DocumentMeta.builder().type("bank").build()),
                Boleto.validate(SANTANDER_LINE));
        assertEquals("bank", Boleto.validate(SANTANDER_BARCODE).meta().type());
        assertEquals(
                "collection",
                Boleto.validate(Boleto.generate(BoletoType.COLLECTION)).meta().type());
        assertEquals(
                "collection",
                Boleto.validate("86620000123456700010000000000000000000000000").meta().type());
    }

    @Test
    void validateOrFailThrowsTheReason() {
        assertDoesNotThrow(() -> new Boleto(SANTANDER_LINE).validateOrFail());
        ValidationException e =
                assertThrows(ValidationException.class, () -> new Boleto("123").validateOrFail());
        assertEquals("boleto", e.document());
        assertEquals(ReasonCode.WRONG_LENGTH, e.reason());
        assertEquals("123", e.normalized());
    }

    @Test
    void honoursTheListsComparingDigitsOnly() {
        String formatted = Boleto.format(SANTANDER_LINE);
        assertEquals(
                ReasonCode.DENIED,
                new Boleto(SANTANDER_LINE).denyList(List.of(formatted)).validate().reason());
        assertEquals(
                ReasonCode.DENIED,
                new Boleto(SANTANDER_LINE).denyList(formatted).validate().reason());
        assertEquals(
                ValidationResult.success("123"),
                new Boleto("123").allowList(List.of("1.2.3")).validate());
        assertEquals(
                ValidationResult.success("123"), new Boleto("123").allowList("1.2.3").validate());
    }

    @Test
    void listMethodsReturnTheBoleto() {
        Boleto boleto = new Boleto(SANTANDER_LINE);
        assertSame(boleto, boleto.denyList(List.of("1")));
        assertSame(boleto, boleto.denyList("1"));
        assertSame(boleto, boleto.allowList(List.of("1")));
        assertSame(boleto, boleto.allowList("1"));
    }

    @Test
    void parseReadsTheNumberItselfWithoutTheLists() {
        Boleto denied = new Boleto(SANTANDER_LINE).denyList(SANTANDER_LINE);
        assertFalse(denied.isValid());
        assertEquals(SANTANDER_BARCODE, denied.parse().orElseThrow().barcode());
        assertEquals(Optional.empty(), new Boleto("123").allowList("123").parse());
    }

    @Test
    void convertsBetweenTheBarcodeAndTheDigitableLine() {
        assertEquals(Optional.of(SANTANDER_BARCODE), Boleto.toBarcode(SANTANDER_LINE));
        assertEquals(Optional.of(SANTANDER_LINE), Boleto.toDigitableLine(SANTANDER_BARCODE));
        assertEquals(Optional.of(SANTANDER_LINE), new Boleto(SANTANDER_LINE).toDigitableLine());
        assertEquals(Optional.of(SANTANDER_BARCODE), new Boleto(SANTANDER_LINE).toBarcode());
        assertEquals(Optional.empty(), Boleto.toBarcode("1"));
        assertEquals(Optional.empty(), Boleto.toDigitableLine("1"));
        assertEquals(Optional.empty(), Boleto.parse("1"));
    }

    @Test
    void decodesABankBoleto() {
        BoletoInfo info = Boleto.parse(SANTANDER_LINE).orElseThrow();
        assertEquals(
                new BoletoInfo(
                        BoletoType.BANK,
                        SANTANDER_BARCODE,
                        SANTANDER_LINE,
                        "033",
                        "9",
                        2046,
                        LocalDate.of(2028, 1, 4),
                        27371L,
                        null,
                        null,
                        null,
                        "9028203356661245780020101"),
                info);
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("type", "bank");
        map.put("barcode", SANTANDER_BARCODE);
        map.put("digitableLine", SANTANDER_LINE);
        map.put("bankCode", "033");
        map.put("currencyCode", "9");
        map.put("dueFactor", 2046);
        map.put("dueDate", "2028-01-04");
        map.put("amountInCents", 27371L);
        map.put("segment", null);
        map.put("segmentName", null);
        map.put("valueIdentifier", null);
        map.put("freeField", "9028203356661245780020101");
        assertEquals(map, info.toMap());
        assertEquals(List.copyOf(map.keySet()), List.copyOf(info.toMap().keySet()));
        assertThrows(UnsupportedOperationException.class, () -> info.toMap().put("x", 1));
    }

    @Test
    void readsTheDueDateFromFactor1000On() {
        assertEquals(
                LocalDate.of(2025, 2, 22),
                Boleto.parse("00191100000000100000000000000000000000000006")
                        .orElseThrow()
                        .dueDate());
        BoletoInfo noDate =
                Boleto.parse("10494000000000000000000000000000000000000001").orElseThrow();
        assertEquals(0, noDate.dueFactor());
        assertEquals(null, noDate.dueDate());
        assertEquals(null, noDate.toMap().get("dueDate"));
        BoletoInfo below =
                Boleto.parse("23791099900000050002222222222222222222222222").orElseThrow();
        assertEquals(999, below.dueFactor());
        assertEquals(null, below.dueDate());
        assertEquals(
                LocalDate.of(2025, 2, 23).plusDays(8998),
                Boleto.parse("34194999900001234561090000000000000000000000")
                        .orElseThrow()
                        .dueDate());
    }

    @Test
    void decodesACollectionBoleto() {
        BoletoInfo info =
                Boleto.parse("82820000009999901231234567890123456789012345").orElseThrow();
        assertEquals(
                new BoletoInfo(
                        BoletoType.COLLECTION,
                        "82820000009999901231234567890123456789012345",
                        "828200000099999901231238456789012341567890123457",
                        null,
                        null,
                        null,
                        null,
                        99999L,
                        2,
                        "Saneamento",
                        8,
                        null),
                info);
        assertEquals("collection", info.toMap().get("type"));
        // Os identificadores de valor 7 e 9 não trazem valor em reais.
        assertEquals(
                null,
                Boleto.parse("85740000000000012345678901234567890123456789")
                        .orElseThrow()
                        .amountInCents());
        BoletoInfo nine =
                Boleto.parse("89980000000012303410000000000000000000000000").orElseThrow();
        assertEquals(null, nine.amountInCents());
        assertEquals(9, nine.valueIdentifier());
        assertEquals("Uso exclusivo do banco", nine.segmentName());
    }

    @Test
    void namesEverySegment() {
        String[] names = {
            "Prefeituras",
            "Saneamento",
            "Energia Elétrica e Gás",
            "Telecomunicações",
            "Órgãos Governamentais",
            "Carnes e Assemelhados ou demais",
            "Multas de trânsito",
            "",
            "Uso exclusivo do banco"
        };
        for (int segment = 1; segment <= 9; segment++) {
            if (segment == 8) {
                continue;
            }
            String head = "8" + segment + "6";
            String tail = "0".repeat(40);
            String barcode = withCollectionDigit(head, tail);
            BoletoInfo info = Boleto.parse(barcode).orElseThrow();
            assertEquals(segment, info.segment());
            assertEquals(names[segment - 1], info.segmentName());
        }
    }

    /** Um código de barras com o dígito verificador geral certo, achado testando os dez dígitos. */
    private static String withCollectionDigit(String head, String tail) {
        for (int digit = 0; digit <= 9; digit++) {
            String barcode = head + digit + tail;
            if (Boleto.isValid(barcode)) {
                return barcode;
            }
        }
        throw new AssertionError("no check digit for " + head + tail);
    }

    @Test
    void rejectsACollectionShapeThatIsNotOne() {
        // 47 dígitos começando com 8: uma linha do bancário não pode começar com 8.
        assertEquals(ReasonCode.INVALID_FORMAT, reason("8" + "0".repeat(46)));
        // 48 dígitos que não começam com 8.
        assertEquals(ReasonCode.INVALID_FORMAT, reason("7" + "6".repeat(47)));
        // Os segmentos 0 e 8 não são definidos.
        assertEquals(ReasonCode.INVALID_FORMAT, reason("806" + "0".repeat(41)));
        assertEquals(ReasonCode.INVALID_FORMAT, reason("886" + "0".repeat(41)));
        // Os identificadores de valor de 0 a 5 não são definidos.
        for (char identifier = '0'; identifier <= '5'; identifier++) {
            assertEquals(ReasonCode.INVALID_FORMAT, reason("81" + identifier + "0".repeat(41)));
        }
    }

    @Test
    void checksEveryFieldOfA48DigitLine() {
        String line = "828200000099999901231238456789012341567890123457";
        assertTrue(Boleto.isValid(line));
        for (int field = 0; field < 4; field++) {
            int position = field * 12 + 11;
            char wrong = line.charAt(position) == '9' ? '0' : (char) (line.charAt(position) + 1);
            String changed = line.substring(0, position) + wrong + line.substring(position + 1);
            assertEquals(ReasonCode.BAD_CHECK_DIGIT, reason(changed), "field " + field);
        }
        // Identificador 6: módulo 10.
        assertTrue(Boleto.isValid("866200001232456700010006000000000000000000000000"));
        assertEquals(
                ReasonCode.BAD_CHECK_DIGIT,
                reason("866200001233456700010006000000000000000000000000"));
    }

    @Test
    void checksEveryFieldOfA47DigitLine() {
        for (int position : new int[] {9, 20, 31, 32}) {
            char digit = SANTANDER_LINE.charAt(position);
            char wrong = digit == '9' ? '0' : (char) (digit + 1);
            String changed =
                    SANTANDER_LINE.substring(0, position)
                            + wrong
                            + SANTANDER_LINE.substring(position + 1);
            assertEquals(ReasonCode.BAD_CHECK_DIGIT, reason(changed), "position " + position);
        }
    }

    @Test
    void theGeneralDigitOfABankBarcodeIsOneForRemaindersZeroAndOne() {
        assertTrue(Boleto.isValid("00191100000000100000000000000000000000000000"));
        assertTrue(Boleto.isValid("00191100000000100000000000000000000000000001"));
        assertTrue(Boleto.isValid("00191100000000100000000000000000000000000006"));
        assertEquals(
                ReasonCode.BAD_CHECK_DIGIT, reason("00190100000000100000000000000000000000000000"));
    }

    @Test
    void masksDigitableLinesOf47And48DigitsAndNothingElse() {
        assertEquals(
                "11111.11111 11111.111111 11111.111111 1 11111111111111",
                Boleto.format("1".repeat(47)));
        assertEquals(
                "11111111111-1 11111111111-1 11111111111-1 11111111111-1",
                Boleto.format("1".repeat(48)));
        assertEquals("1".repeat(44), Boleto.format("1".repeat(44)));
        assertEquals("1".repeat(46), Boleto.format("1".repeat(46)));
        assertEquals(
                "12345.67890 12345.678901 23456.789012 3 45678901234567",
                Boleto.format("12345678901234567890123456789012345678901234567"));
        assertEquals(
                "12345678901-2 34567890123-4 56789012345-6 78901234567-8",
                Boleto.format("123456789012345678901234567890123456789012345678"));
    }

    @Test
    void reportsInvalidFormatForNull() {
        assertEquals(ReasonCode.INVALID_FORMAT, reason(null));
        assertEquals(Optional.empty(), Boleto.parse(null));
    }

    @Test
    void boletoTypeCodes() {
        assertEquals("bank", BoletoType.BANK.code());
        assertEquals("collection", BoletoType.COLLECTION.code());
        assertEquals("bank", BoletoType.BANK.toString());
        assertEquals("collection", BoletoType.COLLECTION.toString());
    }
}
