package io.github.capibr.ie;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiPredicate;

/**
 * The IE rule of each state (internal).
 *
 * <p>{@link Ie} checks the length, the prefix and that the digits are not all the same before it
 * calls a rule's check, so the check receives only digits of an accepted length. It also receives
 * the raw input, which São Paulo needs to tell a rural producer ({@code P} in front) from a
 * commercial IE.
 */
final class Rules {
    /** MG, first check digit: weights 1 and 2 alternating after a 0 is inserted after the third. */
    private static final int[] MG_WEIGHTS = {1, 2, 1, 1, 2, 1, 2, 1, 2, 1, 2};

    /** PE, 14-digit format (old CACEPE): weights 1 to 9 from the right, starting at 2. */
    private static final int[] PE_OLD_WEIGHTS = {5, 4, 3, 2, 1, 9, 8, 7, 6, 5, 4, 3, 2};

    /** RR: weights 1 to 8. */
    private static final int[] RR_WEIGHTS = {1, 2, 3, 4, 5, 6, 7, 8};

    /** SP, first check digit: weights over the first 8 digits. */
    private static final int[] SP_WEIGHTS = {1, 3, 4, 5, 6, 7, 8, 10};

    /** The rule of every state. */
    static final Map<StateEnum, Rule> RULES = rules();

    private Rules() {}

    /**
     * How one state writes its IE: the accepted lengths, the fixed leading digits and the check,
     * which takes the digits and the raw input.
     */
    record Rule(List<Integer> lengths, String prefix, BiPredicate<String, String> check) {}

    private static Map<StateEnum, Rule> rules() {
        Map<StateEnum, Rule> map = new EnumMap<>(StateEnum.class);
        map.put(StateEnum.RO, new Rule(List.of(9, 14), "", Rules::ro));
        map.put(StateEnum.AC, new Rule(List.of(13), "01", Rules::acDf));
        map.put(StateEnum.AM, new Rule(List.of(9), "04", Rules::singleMod11));
        map.put(StateEnum.RR, new Rule(List.of(9), "", Rules::rr));
        map.put(StateEnum.PA, new Rule(List.of(9), "15", Rules::singleMod11));
        map.put(StateEnum.AP, new Rule(List.of(9), "03", Rules::ap));
        map.put(StateEnum.TO, new Rule(List.of(9, 11), "", Rules::to));
        map.put(StateEnum.MA, new Rule(List.of(9), "12", Rules::singleMod11));
        map.put(StateEnum.PI, new Rule(List.of(9), "", Rules::singleMod11));
        map.put(StateEnum.CE, new Rule(List.of(9), "", Rules::singleMod11));
        map.put(StateEnum.RN, new Rule(List.of(9, 10), "20", Rules::singleMod11));
        map.put(StateEnum.PB, new Rule(List.of(9), "", Rules::singleMod11));
        map.put(StateEnum.PE, new Rule(List.of(9, 14), "", Rules::pe));
        map.put(StateEnum.AL, new Rule(List.of(9), "24", Rules::al));
        map.put(StateEnum.SE, new Rule(List.of(9), "", Rules::singleMod11));
        map.put(StateEnum.BA, new Rule(List.of(8, 9), "", Rules::ba));
        map.put(StateEnum.MG, new Rule(List.of(13), "", Rules::mg));
        map.put(StateEnum.ES, new Rule(List.of(9), "", Rules::singleMod11));
        map.put(StateEnum.RJ, new Rule(List.of(8), "", Rules::rj));
        map.put(StateEnum.SP, new Rule(List.of(12), "", Rules::sp));
        map.put(StateEnum.PR, new Rule(List.of(10), "", Rules::pr));
        map.put(StateEnum.SC, new Rule(List.of(9), "", Rules::singleMod11));
        map.put(StateEnum.RS, new Rule(List.of(10), "", Rules::rs));
        map.put(StateEnum.MS, new Rule(List.of(9), "28", Rules::singleMod11));
        map.put(StateEnum.MT, new Rule(List.of(11), "", Rules::mt));
        map.put(StateEnum.GO, new Rule(List.of(9), "", Rules::go));
        map.put(StateEnum.DF, new Rule(List.of(13), "07", Rules::acDf));
        return map;
    }

    /** Sum of each leading digit of {@code digits} times its weight (one weight per digit). */
    static int weightedSum(String digits, int[] weights) {
        int sum = 0;
        for (int i = 0; i < weights.length; i++) {
            sum += (digits.charAt(i) - '0') * weights[i];
        }
        return sum;
    }

    /** Like {@link #weightedSum}, but adds the digits of each product (12 counts 1 + 2): MG. */
    static int weightedDigitSum(String digits, int[] weights) {
        int sum = 0;
        for (int i = 0; i < weights.length; i++) {
            int product = (digits.charAt(i) - '0') * weights[i];
            sum += product / 10 + product % 10;
        }
        return sum;
    }

    /** Weights {@code count + 1} down to 2, one per digit (8 digits: 9, 8, 7, 6, 5, 4, 3, 2). */
    static int[] descending(int count) {
        int[] weights = new int[count];
        for (int i = 0; i < count; i++) {
            weights[i] = count + 1 - i;
        }
        return weights;
    }

    /**
     * Weights 2 up to {@code maximum} read from the right, starting over at 2, one per digit (11
     * digits up to 9: 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2).
     */
    static int[] cyclic(int count, int maximum) {
        int[] weights = new int[count];
        for (int i = 0; i < count; i++) {
            weights[i] = 2 + (count - 1 - i) % (maximum - 1);
        }
        return weights;
    }

    /** Module 11: a remainder of 0 or 1 gives 0, any other gives 11 minus the remainder. */
    static int mod11(int total) {
        int rest = total % 11;
        return rest < 2 ? 0 : 11 - rest;
    }

    /** 11 minus the remainder by 11, dropping the ten (10 gives 0, 11 gives 1). */
    static int mod11DropTen(int total) {
        return (11 - total % 11) % 10;
    }

    /** Module 10: 10 minus the remainder, and 0 when the remainder is 0. */
    static int mod10(int total) {
        return (10 - total % 10) % 10;
    }

    /** True when {@code digits} ends with the given check digits, in order. */
    static boolean endsWith(String digits, int... checkDigits) {
        StringBuilder suffix = new StringBuilder();
        for (int digit : checkDigits) {
            suffix.append(digit);
        }
        return digits.endsWith(suffix.toString());
    }

    /** One module 11 check digit at the end, over the digits before it with {@code weights}. */
    static boolean lastMod11(String digits, int[] weights) {
        return endsWith(digits, mod11(weightedSum(digits, weights)));
    }

    /** One module 11 check digit at the end, weights descending to 2. */
    static boolean singleMod11(String digits, String raw) {
        return lastMod11(digits, descending(digits.length() - 1));
    }

    /** AC and DF: two module 11 check digits, weights 2 to 9 from the right. */
    static boolean acDf(String digits, String raw) {
        return endsWith(
                digits,
                mod11(weightedSum(digits, cyclic(11, 9))),
                mod11(weightedSum(digits, cyclic(12, 9))));
    }

    /** AL: the weighted sum times 10, module 11, where 10 gives 0. */
    static boolean al(String digits, String raw) {
        return endsWith(digits, weightedSum(digits, descending(8)) * 10 % 11 % 10);
    }

    /**
     * AP: module 11 with two constants that depend on the range of the first 8 digits. 03000001 to
     * 03017000 adds 5 to the sum; 03017001 to 03019022 adds 9 and turns a result of 11 into 1.
     * Elsewhere nothing is added and 11 gives 0.
     */
    static boolean ap(String digits, String raw) {
        String base = digits.substring(0, 8);
        boolean first = between(base, "03000001", "03017000");
        boolean second = between(base, "03017001", "03019022");
        int extra = first ? 5 : second ? 9 : 0;
        int dv = 11 - (weightedSum(digits, descending(8)) + extra) % 11;
        return endsWith(digits, dv == 11 ? (second ? 1 : 0) : dv % 10);
    }

    /**
     * BA: 8 or 9 digits, two check digits; the second one is computed first. The first check digit
     * is computed over the body plus the second. The first digit (8-digit IE) or the second
     * (9-digit IE) picks the module: 6, 7 or 9 is module 11, anything else module 10. Source:
     * SINTEGRA, roteiro de crítica da IE da Bahia.
     */
    static boolean ba(String digits, String raw) {
        int length = digits.length();
        boolean eleven = "679".indexOf(digits.charAt(length - 8)) >= 0;
        int dv2 = module(eleven, weightedSum(digits, descending(length - 2)));
        int dv1 =
                module(
                        eleven,
                        weightedSum(digits.substring(0, length - 2) + dv2, descending(length - 1)));
        return endsWith(digits, dv1, dv2);
    }

    /** GO: module 11, except that a remainder of 1 gives 1 for 10103105 to 10119997. */
    static boolean go(String digits, String raw) {
        int total = weightedSum(digits, descending(8));
        boolean special =
                total % 11 == 1 && between(digits.substring(0, 8), "10103105", "10119997");
        return endsWith(digits, special ? 1 : mod11(total));
    }

    /**
     * MG: module 10 over the digits of the products, then module 11. The first check digit is
     * module 10 over the digits of the products, with weights 1 and 2 alternating over the first 11
     * digits after a 0 is inserted after the third (so the weights fall 1, 2, 1, then 1, 2, 1, 2,
     * ...). The second is module 11 over the first 12 digits, weights 2 to 11 from the right.
     */
    static boolean mg(String digits, String raw) {
        return endsWith(
                digits,
                mod10(weightedDigitSum(digits, MG_WEIGHTS)),
                mod11(weightedSum(digits, cyclic(12, 11))));
    }

    /**
     * PE: 9 digits (eFisco) with two module 11 check digits, or the old 14 digits with one, where a
     * result above 9 drops the ten. Source: SINTEGRA, roteiro de crítica da IE de Pernambuco.
     */
    static boolean pe(String digits, String raw) {
        if (digits.length() == 14) {
            return endsWith(digits, mod11DropTen(weightedSum(digits, PE_OLD_WEIGHTS)));
        }
        return endsWith(
                digits,
                mod11(weightedSum(digits, descending(7))),
                mod11(weightedSum(digits, descending(8))));
    }

    /** PR: two module 11 check digits, weights 2 to 7 from the right. */
    static boolean pr(String digits, String raw) {
        return endsWith(
                digits,
                mod11(weightedSum(digits, cyclic(8, 7))),
                mod11(weightedSum(digits, cyclic(9, 7))));
    }

    /**
     * RO: 14 digits with one module 11 check digit, or the old 9 digits, where the check digit
     * covers only digits 4 to 8 and a result of 10 or 11 drops the ten.
     */
    static boolean ro(String digits, String raw) {
        if (digits.length() == 14) {
            return lastMod11(digits, cyclic(13, 9));
        }
        return endsWith(digits, mod11DropTen(weightedSum(digits.substring(3), descending(5))));
    }

    /** RR: the weighted sum (weights 1 to 8) module 9. */
    static boolean rr(String digits, String raw) {
        return endsWith(digits, weightedSum(digits, RR_WEIGHTS) % 9);
    }

    /** SP: the remainder of the sum by 11 is the check digit, and 10 gives 0. */
    static int spDigit(int total) {
        return total % 11 % 10;
    }

    /**
     * SP: 12 digits, with one or two check digits. The ninth is a check digit over the first 8; a
     * commercial IE has a second one at the end, over the first 11. A rural producer's IE starts
     * with {@code P} (any case, after the characters PHP's trim() removes) and has only the first.
     */
    static boolean sp(String digits, String raw) {
        boolean first = digits.charAt(8) - '0' == spDigit(weightedSum(digits, SP_WEIGHTS));
        String trimmed = StateEnum.trim(raw);
        if (trimmed.startsWith("P") || trimmed.startsWith("p")) {
            return first;
        }
        return first && endsWith(digits, spDigit(weightedSum(digits, cyclic(11, 10))));
    }

    /**
     * TO: 9 digits with one module 11 check digit, or 11 digits with a type code: the third and
     * fourth digits are a type code (01, 02, 03 or 99) left out of the calculation.
     */
    static boolean to(String digits, String raw) {
        if (digits.length() == 9) {
            return singleMod11(digits, raw);
        }
        return List.of("01", "02", "03", "99").contains(digits.substring(2, 4))
                && lastMod11(digits.substring(0, 2) + digits.substring(4), descending(8));
    }

    /** RJ: one module 11 check digit, weights 2 to 7 from the right. */
    static boolean rj(String digits, String raw) {
        return lastMod11(digits, cyclic(7, 7));
    }

    /** RS: module 11 over the first 9 digits, weights 2, 9, 8, 7, 6, 5, 4, 3, 2. */
    static boolean rs(String digits, String raw) {
        return lastMod11(digits, cyclic(9, 9));
    }

    /** MT: one module 11 check digit, weights 2 to 9 from the right. */
    static boolean mt(String digits, String raw) {
        return lastMod11(digits, cyclic(10, 9));
    }

    /** Module 11 when {@code eleven}, module 10 otherwise (BA). */
    private static int module(boolean eleven, int total) {
        return eleven ? mod11(total) : mod10(total);
    }

    /** True when {@code value} is from {@code low} to {@code high}, both included. */
    private static boolean between(String value, String low, String high) {
        return value.compareTo(low) >= 0 && value.compareTo(high) <= 0;
    }
}
