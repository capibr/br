package io.github.capibr.paymentcard;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.capibr.core.DocumentMeta;
import io.github.capibr.core.ReasonCode;
import io.github.capibr.core.ValidationException;
import io.github.capibr.core.ValidationResult;
import java.util.List;
import org.junit.jupiter.api.Test;

class PaymentCardTest {
    private static ReasonCode reason(String value) {
        return new PaymentCard(value).validate().reason();
    }

    private static DocumentMeta meta() {
        return DocumentMeta.builder().brand("visa").build();
    }

    @Test
    void richResultOnSuccess() {
        assertEquals(
                new ValidationResult(true, null, "4111111111111111", meta()),
                new PaymentCard(" 4111-1111-1111-1111 ").validate());
        assertNull(reason(" 4111-1111-1111-1111 "));
    }

    @Test
    void allowListedValuesCarryNoMeta() {
        assertEquals(
                new ValidationResult(true, null, "4111111111111112", null),
                new PaymentCard("4111 1111 1111 1112").allowList("4111 1111 1111 1112").validate());
    }

    @Test
    void listMethodsReturnThePaymentCardForChaining() {
        PaymentCard doc = new PaymentCard(" 4111-1111-1111-1111 ");
        assertSame(
                doc,
                doc.denyList("1").denyList(List.of("2")).allowList("3").allowList(List.of("4")));
        assertNull(doc.validate().reason());
        assertSame(doc, doc.denyList(List.of(" 4111-1111-1111-1111 ")));
        assertSame(ReasonCode.DENIED, doc.validate().reason());
        assertSame(doc, doc.allowList("4111111111111111"));
        assertEquals(new ValidationResult(true, null, "4111111111111111", null), doc.validate());
    }

    @Test
    void validateOrFail() {
        assertDoesNotThrow(() -> new PaymentCard(" 4111-1111-1111-1111 ").validateOrFail());
        ValidationException e =
                assertThrows(
                        ValidationException.class,
                        () -> new PaymentCard("4111 1111 1111 1112").validateOrFail());
        assertEquals("payment-card", e.document());
        assertSame(ReasonCode.BAD_CHECK_DIGIT, e.reason());
        assertEquals("4111111111111112", e.normalized());
        assertEquals("payment-card: bad_check_digit", e.getMessage());
    }

    @Test
    void rawStripAndFormat() {
        PaymentCard doc = new PaymentCard(" 4111-1111-1111-1111 ");
        assertEquals(" 4111-1111-1111-1111 ", doc.raw());
        assertEquals("4111111111111111", doc.strip());
        assertEquals("4111 1111 1111 1111", doc.format());
    }

    @Test
    void aNullValueIsInvalidFormat() {
        assertEquals(
                new ValidationResult(false, ReasonCode.INVALID_FORMAT, "", null),
                PaymentCard.validate(null));
        assertFalse(PaymentCard.isValid(null));
        assertFalse(new PaymentCard(null).allowList("").isValid());
        assertEquals("", PaymentCard.strip(null));
        assertEquals("", PaymentCard.format(null));
        assertEquals("", new PaymentCard(null).raw());
    }

    @Test
    void staticHelpers() {
        assertEquals(
                new PaymentCard(" 4111-1111-1111-1111 ").validate(),
                PaymentCard.validate(" 4111-1111-1111-1111 "));
        assertTrue(PaymentCard.isValid(" 4111-1111-1111-1111 "));
        assertFalse(PaymentCard.isValid("4111 1111 1111 1112"));
        assertSame(
                ReasonCode.BAD_CHECK_DIGIT, PaymentCard.validate("4111 1111 1111 1112").reason());
        assertEquals("4111 1111 1111 1111", PaymentCard.format(" 4111-1111-1111-1111 "));
        assertEquals("4111111111111111", PaymentCard.strip(" 4111-1111-1111-1111 "));
    }

    /** {@code body} seguido do dígito que o faz passar em Luhn. */
    private static String luhn(String body) {
        for (int d = 0; d <= 9; d++) {
            if (PaymentCard.isValid(body + d)) {
                return body + d;
            }
        }
        throw new AssertionError(body);
    }

    private static String brand(String value) {
        return new PaymentCard(value).validate().meta().brand();
    }

    @Test
    void acceptsNumbersThatPassLuhn() {
        for (String value :
                List.of("79927398713", "12345674", "4111111111111111110", "30569309025904")) {
            assertTrue(new PaymentCard(value).isValid(), value);
        }
    }

    @Test
    void rejectsNumbersThatFailLuhn() {
        for (String value :
                List.of(
                        "4111111111111112",
                        "4111111111111111111",
                        "123456740",
                        "378282246310006")) {
            assertSame(ReasonCode.BAD_CHECK_DIGIT, reason(value), value);
        }
    }

    @Test
    void accepts8To19Digits() {
        assertSame(ReasonCode.WRONG_LENGTH, reason("1234567"));
        assertNull(reason("12345674"));
        assertNull(reason("4444444444444444442"));
        assertSame(ReasonCode.WRONG_LENGTH, reason("44444444444444444420"));
        assertSame(ReasonCode.WRONG_LENGTH, reason(""));
    }

    @Test
    void rejectsOneDigitRepeated() {
        for (String value :
                List.of(
                        "00000000",
                        "0000000000000000",
                        "9999999999999999999",
                        "1111 1111 1111 1111")) {
            assertSame(ReasonCode.KNOWN_INVALID, reason(value), value);
        }
    }

    @Test
    void doublesEverySecondDigitFromTheRight() {
        // Um só dígito d diferente de zero antes do dígito verificador: ele é dobrado, 2 x d menos
        // 9 acima de 9.
        for (int d = 1; d <= 9; d++) {
            int doubled = 2 * d > 9 ? 2 * d - 9 : 2 * d;
            String value = "0000000" + d + (10 - doubled) % 10;
            assertNull(reason(value), value);
        }
    }

    @Test
    void detectsTheBrandFromTheBin() {
        List<String> cases =
                List.of(
                        "401178", "elo",
                        "401179", "elo",
                        "431274", "elo",
                        "438935", "elo",
                        "451416", "elo",
                        "457393", "elo",
                        "457631", "elo",
                        "457632", "elo",
                        "504175", "elo",
                        "627780", "elo",
                        "636297", "elo",
                        "636368", "elo",
                        "506699", "elo",
                        "506700", "elo",
                        "506769", "elo",
                        "506770", "elo",
                        "506778", "elo",
                        "509000", "elo",
                        "509999", "elo",
                        "650031", "elo",
                        "650033", "elo",
                        "650035", "elo",
                        "650039", "elo",
                        "650040", "elo",
                        "650049", "elo",
                        "650050", "elo",
                        "650059", "elo",
                        "650405", "elo",
                        "650409", "elo",
                        "650410", "elo",
                        "650439", "elo",
                        "650485", "elo",
                        "650489", "elo",
                        "650490", "elo",
                        "650499", "elo",
                        "650500", "elo",
                        "650529", "elo",
                        "650530", "elo",
                        "650538", "elo",
                        "650541", "elo",
                        "650549", "elo",
                        "650550", "elo",
                        "650589", "elo",
                        "650590", "elo",
                        "650598", "elo",
                        "650700", "elo",
                        "650769", "elo",
                        "650770", "elo",
                        "650778", "elo",
                        "650810", "elo",
                        "650819", "elo",
                        "650820", "elo",
                        "650889", "elo",
                        "651652", "elo",
                        "651659", "elo",
                        "651660", "elo",
                        "651679", "elo",
                        "655000", "elo",
                        "655009", "elo",
                        "655010", "elo",
                        "655049", "elo",
                        "655050", "elo",
                        "655058", "elo",
                        "384100", "hipercard",
                        "384140", "hipercard",
                        "384160", "hipercard",
                        "606282", "hipercard",
                        "637095", "hipercard",
                        "637568", "hipercard",
                        "637599", "hipercard",
                        "637609", "hipercard",
                        "637612", "hipercard",
                        "340000", "amex",
                        "370000", "amex",
                        "400000", "visa",
                        "499999", "visa",
                        "510000", "mastercard",
                        "550000", "mastercard",
                        "222100", "mastercard",
                        "222900", "mastercard",
                        "223000", "mastercard",
                        "229900", "mastercard",
                        "230000", "mastercard",
                        "269900", "mastercard",
                        "270000", "mastercard",
                        "271900", "mastercard",
                        "272000", "mastercard",
                        "601111", "",
                        "305693", "");
        for (int i = 0; i < cases.size(); i += 2) {
            String expected = cases.get(i + 1).isEmpty() ? null : cases.get(i + 1);
            assertEquals(expected, brand(luhn(cases.get(i) + "000000000")), cases.get(i));
        }
    }

    @Test
    void aPatternOnlyMatchesAtTheStart() {
        assertNull(brand(luhn("140117800000000")));
        assertNull(brand(luhn("140000000000000")));
        assertEquals(
                DocumentMeta.builder().build(),
                PaymentCard.validate(luhn("140000000000000")).meta());
    }

    @Test
    void formatGroupsTheDigitsAsPrinted() {
        assertEquals("3782 822463 10005", new PaymentCard("378282246310005").format());
        assertEquals("3056 930902 5904", new PaymentCard("30569309025904").format());
        assertEquals("3600 000000 0008", new PaymentCard("36000000000008").format());
        assertEquals("3800 000000 0006", new PaymentCard("38000000000006").format());
        assertEquals("4111 1111 1111 1111", new PaymentCard("4111111111111111").format());
        assertEquals("1234 5678 9012", new PaymentCard("123456789012").format());
        assertEquals("4111 1111 1111 1111 110", new PaymentCard("4111111111111111110").format());
        assertEquals("3500 0000 0000 00", new PaymentCard("35000000000000").format());
        assertEquals("3400 000000 00000", new PaymentCard("340000000000000").format());
        assertEquals("3400 0000 0000 0000", new PaymentCard("3400000000000000").format());
    }

    @Test
    void formatIsBestEffort() {
        for (String value : List.of("12345678901", "12345678901234567890", "", "79927398713")) {
            assertEquals(value, new PaymentCard(value).format());
        }
    }

    @Test
    void theBrandCodes() {
        assertEquals(
                List.of("visa", "mastercard", "amex", "elo", "hipercard"),
                java.util.Arrays.stream(CardBrand.values()).map(CardBrand::code).toList());
        assertEquals("elo", CardBrand.ELO.toString());
    }
}
