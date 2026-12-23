package io.github.capibr.contabancaria;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Function;

/**
 * The check-digit rule of each supported bank (internal): {@link ContaBancaria} reads it.
 *
 * <p>Every rule below comes from a document published by the bank itself; see the README for the
 * documents and their dates. A bank goes in only when its rule is written down there.
 */
final class Rules {
    /** Santander's weights for agency (4) + {@code 00} + account (8), in order. */
    private static final int[] SANTANDER_WEIGHTS = {9, 7, 3, 1, 0, 0, 9, 7, 1, 3, 1, 9, 7, 3};

    /** The supported banks, by COMPE code, in ascending order. */
    static final Map<String, BankRule> RULES = rules();

    private Rules() {}

    /**
     * One bank's layout and check digits.
     *
     * @param accountLength digits of the account number, without its check digit (shorter numbers
     *     are zero-padded)
     * @param letter the letter the bank uses as a check digit besides 0 to 9, or {@code ""}
     * @param agencyDv the accepted check digits of a 4-digit agency, or {@code null} when the
     *     bank's agency has none
     * @param accountDv the accepted check digits of an account, given the agency and the
     *     zero-padded account
     */
    record BankRule(
            int accountLength,
            String letter,
            Function<String, List<String>> agencyDv,
            BiFunction<String, String, List<String>> accountDv) {}

    private static Map<String, BankRule> rules() {
        Map<String, BankRule> rules = new LinkedHashMap<>();
        rules.put(
                "001",
                new BankRule(
                        8,
                        "X",
                        agency -> List.of(mod11BancoDoBrasil(agency)),
                        (agency, account) -> List.of(mod11BancoDoBrasil(account))));
        rules.put(
                "033",
                new BankRule(
                        8, null, null, (agency, account) -> List.of(santander(agency, account))));
        rules.put(
                "237",
                new BankRule(
                        7,
                        "P",
                        agency -> mod11Bradesco(agency),
                        (agency, account) -> mod11Bradesco(account)));
        rules.put(
                "341",
                new BankRule(
                        5, null, null, (agency, account) -> List.of(mod10Itau(agency + account))));
        return rules;
    }

    /** The value of the ASCII digit at {@code index} of {@code digits}. */
    private static int digit(String digits, int index) {
        return digits.charAt(index) - '0';
    }

    /**
     * Banco do Brasil's módulo 11: weights 9 down to 2 from the rightmost digit (starting over at 9
     * after 2), the check digit is the remainder of the sum by 11, and a remainder of 10 is {@code
     * X}. Used for the agency prefix and the account ("código do cedente").
     */
    static String mod11BancoDoBrasil(String digits) {
        int sum = 0;
        int weight = 9;
        for (int i = digits.length() - 1; i >= 0; i--) {
            sum += digit(digits, i) * weight;
            weight = weight == 2 ? 9 : weight - 1;
        }
        int rest = sum % 11;
        return rest == 10 ? "X" : Integer.toString(rest);
    }

    /**
     * Bradesco's módulo 11: weights 2 to 7 from the rightmost digit (starting over at 2 after 7),
     * the check digit is 11 minus the remainder of the sum by 11; a remainder of 0 gives {@code 0},
     * and a remainder of 1 gives {@code 0} or {@code P} (the manual allows both).
     */
    static List<String> mod11Bradesco(String digits) {
        int sum = 0;
        int weight = 2;
        for (int i = digits.length() - 1; i >= 0; i--) {
            sum += digit(digits, i) * weight;
            weight = weight == 7 ? 2 : weight + 1;
        }
        int rest = sum % 11;
        if (rest == 1) {
            return List.of("0", "P");
        }
        return List.of(Integer.toString((11 - rest) % 11));
    }

    /**
     * Itaú's módulo 10: weights 2 and 1 alternating from the rightmost digit, the digits of each
     * product are summed, and the check digit is 10 minus the remainder of the sum by 10 (0 when
     * the remainder is 0).
     */
    static String mod10Itau(String digits) {
        int sum = 0;
        int weight = 2;
        for (int i = digits.length() - 1; i >= 0; i--) {
            int product = digit(digits, i) * weight;
            sum += product / 10 + product % 10;
            weight = 3 - weight;
        }
        return Integer.toString((10 - sum % 10) % 10);
    }

    /**
     * Santander's account check digit: agency, {@code 00} and the 8-digit account multiplied by
     * 9,7,3,1,0,0,9,7,1,3,1,9,7,3, keeping the units of each product; the check digit is 10 minus
     * the units of the total (0 when they are 0).
     */
    static String santander(String agency, String account) {
        String digits = agency + "00" + account;
        int sum = 0;
        for (int i = 0; i < SANTANDER_WEIGHTS.length; i++) {
            sum += (digit(digits, i) * SANTANDER_WEIGHTS[i]) % 10;
        }
        return Integer.toString((10 - sum % 10) % 10);
    }
}
