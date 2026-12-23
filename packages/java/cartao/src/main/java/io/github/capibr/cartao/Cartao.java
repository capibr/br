package io.github.capibr.cartao;

import io.github.capibr.core.AbstractValidatableDocument;
import io.github.capibr.core.DocumentMeta;
import io.github.capibr.core.RandomSource;
import io.github.capibr.core.ReasonCode;
import io.github.capibr.core.ValidationResult;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Validates payment card numbers (PAN) with the Luhn algorithm (Mod-10, ISO/IEC 7812).
 *
 * <p>Validation is integrity-only: it proves the number is well-formed and passes the check digit,
 * not that the card exists, is active or was issued. {@code meta().brand()} is a best-effort BIN
 * heuristic that can drift as issuers change ranges; do not rely on it for authorization.
 */
public final class Cartao extends AbstractValidatableDocument {
    /**
     * Brand detection by BIN, evaluated in order, each pattern matched at the start.
     *
     * <p>Elo and Hipercard come before Visa, Mastercard and Amex because their ranges start with 4,
     * 5 or 6 and would otherwise be shadowed. The patterns only see a validated number (8 digits or
     * more), so a range is written with as few digits as tell it apart: '509' stands for
     * 509000-509999 and '2[3-6]' for 2300-2699.
     */
    private static final List<BrandRule> BRAND_RULES =
            List.of(
                    new BrandRule(
                            CardBrand.ELO,
                            "401178|401179|431274|438935|451416|457393|457631|457632|504175",
                            "627780|636297|636368",
                            "506699|5067[0-6][0-9]|50677[0-8]",
                            "509",
                            "65003[1-3]|65003[5-9]|6500[45][0-9]",
                            "65040[5-9]|6504[1-3][0-9]|65048[5-9]|65049[0-9]|6505[0-2][0-9]|65053[0-8]",
                            "65054[1-9]|6505[5-8][0-9]|65059[0-8]|6507[0-6][0-9]|65077[0-8]|65081[0-9]"
                                    + "|6508[2-8][0-9]",
                            "65165[2-9]|6516[6-7][0-9]|65500[0-9]|6550[1-4][0-9]|65505[0-8]"),
                    new BrandRule(
                            CardBrand.HIPERCARD,
                            "384100|384140|384160|606282|637095|637568|637599|637609|637612"),
                    new BrandRule(CardBrand.AMEX, "3[47]"),
                    new BrandRule(CardBrand.VISA, "4"),
                    new BrandRule(
                            CardBrand.MASTERCARD,
                            "5[1-5]|222[1-9]|22[3-9][0-9]|2[3-6]|27[01][0-9]|2720"));

    /** Luhn's doubled value of each digit: 2 x d, minus 9 when that is above 9. */
    private static final int[] DOUBLED = {0, 2, 4, 6, 8, 1, 3, 5, 7, 9};

    /**
     * Generator layout per brand: the BIN prefixes and the total length. The prefixes are picked so
     * the BIN rules always detect the intended brand (no Visa prefix overlaps an Elo range, and no
     * prefix is a single repeated digit).
     */
    private static final Map<CardBrand, Layout> LAYOUTS = layouts();

    /** American Express (34, 37, 15 digits) and Diners Club (30, 36, 38, 14 digits): 4-6-rest. */
    private static final Pattern FOUR_SIX = Pattern.compile("3[47][0-9]{13}|3[068][0-9]{12}");

    /** Anything else from 12 to 19 digits: groups of four. */
    private static final Pattern GROUPS_OF_FOUR = Pattern.compile("[0-9]{12,19}");

    /**
     * Wraps a value to validate, with or without separators.
     *
     * @param value the card number as typed; {@code null} is reported as {@code invalid_format}
     */
    public Cartao(String value) {
        super(value);
    }

    /**
     * True when {@code value} has 8 to 19 digits and passes Luhn, with or without separators.
     *
     * @param value the card number as typed
     * @return whether it is valid
     */
    public static boolean isValid(String value) {
        return new Cartao(value).isValid();
    }

    /**
     * Validates {@code value} and returns the rich result; {@code meta().brand()} holds the brand,
     * if known.
     *
     * @param value the card number as typed
     * @return the result
     */
    public static ValidationResult validate(String value) {
        return new Cartao(value).validate();
    }

    /**
     * Groups the digits as printed on the card (a value under 12 or over 19 digits is returned
     * stripped).
     *
     * @param value the card number as typed
     * @return the formatted value
     */
    public static String format(String value) {
        return new Cartao(value).format();
    }

    /**
     * Removes every character that is not an ASCII digit.
     *
     * @param value the card number as typed
     * @return the digits
     */
    public static String strip(String value) {
        return new Cartao(value).strip();
    }

    /**
     * Generates a Visa test card number, without the grouping.
     *
     * @return a number that passes {@link #validate(String)} with the brand {@code "visa"}
     */
    public static String generate() {
        return generate(CardBrand.VISA, false);
    }

    /**
     * Generates a test card number of {@code brand}, without the grouping.
     *
     * @param brand the brand the BIN rules must detect
     * @return a number that passes {@link #validate(String)} with that brand
     */
    public static String generate(CardBrand brand) {
        return generate(brand, false);
    }

    /**
     * Generates a test card number that passes Luhn and whose BIN is detected as {@code brand}. For
     * fixtures only: it is not a real card. Draws the BIN prefix of the brand, then the digits up
     * to the check digit, as the other languages do.
     *
     * @param brand the brand the BIN rules must detect
     * @param formatted whether to group the digits as printed on the card
     * @return a number that passes {@link #validate(String)} with that brand
     * @throws IllegalArgumentException when {@code brand} is {@code null}
     */
    public static String generate(CardBrand brand, boolean formatted) {
        if (brand == null) {
            throw new IllegalArgumentException("Unknown card brand: null");
        }
        Layout layout = LAYOUTS.get(brand);
        String body =
                RandomSource.randomDigits(
                        layout.length() - 1,
                        layout.prefixes()
                                .get(RandomSource.randomInt(0, layout.prefixes().size() - 1)));
        String value = body + luhnDigit(body);
        return formatted ? format(value) : value;
    }

    @Override
    public Cartao denyList(Iterable<String> values) {
        super.denyList(values);
        return this;
    }

    @Override
    public Cartao denyList(String... values) {
        super.denyList(values);
        return this;
    }

    @Override
    public Cartao allowList(Iterable<String> values) {
        super.allowList(values);
        return this;
    }

    @Override
    public Cartao allowList(String... values) {
        super.allowList(values);
        return this;
    }

    @Override
    protected String documentName() {
        return "cartao";
    }

    @Override
    protected Optional<ReasonCode> doValidate() {
        String digits = strip();

        // ISO/IEC 7812 allows 8 to 19 digits.
        if (digits.length() < 8 || digits.length() > 19) {
            return Optional.of(ReasonCode.WRONG_LENGTH);
        }

        // One digit repeated (all zeros, for instance) can pass Luhn but is never a real PAN,
        // consistent with the other document validators.
        if (digits.chars().distinct().count() == 1) {
            return Optional.of(ReasonCode.KNOWN_INVALID);
        }

        return luhnSum(digits) % 10 == 0
                ? Optional.empty()
                : Optional.of(ReasonCode.BAD_CHECK_DIGIT);
    }

    /**
     * Groups the digits the way they are printed on the card: 4-6-5 for a 15-digit American Express
     * (34, 37), 4-6-4 for a 14-digit Diners Club (30, 36, 38), and groups of four for anything else
     * from 12 to 19 digits. Shorter or longer values are returned unchanged.
     */
    @Override
    protected String mask(String stripped) {
        if (FOUR_SIX.matcher(stripped).matches()) {
            return stripped.substring(0, 4)
                    + " "
                    + stripped.substring(4, 10)
                    + " "
                    + stripped.substring(10);
        }
        if (GROUPS_OF_FOUR.matcher(stripped).matches()) {
            StringBuilder out = new StringBuilder(stripped.substring(0, 4));
            for (int i = 4; i < stripped.length(); i += 4) {
                out.append(' ').append(stripped, i, Math.min(i + 4, stripped.length()));
            }
            return out.toString();
        }
        return stripped;
    }

    /** Best-effort card brand inferred from the BIN; {@code brand} is null when no rule matches. */
    @Override
    protected DocumentMeta extractMeta(String normalized) {
        for (BrandRule rule : BRAND_RULES) {
            if (rule.matches(normalized)) {
                return DocumentMeta.builder().brand(rule.brand().code()).build();
            }
        }
        return DocumentMeta.builder().build();
    }

    /**
     * The check digit that makes {@code body} followed by it pass Luhn. A trailing 0 stands in for
     * the check digit: it adds nothing to the sum and shifts the doubling onto the digits of {@code
     * body} as the check digit will.
     */
    private static int luhnDigit(String body) {
        return (10 - luhnSum(body + "0") % 10) % 10;
    }

    /**
     * Luhn weighted sum from the rightmost digit, doubling every second digit: the rightmost digit
     * (the check digit) is kept as is, the one before it is doubled, and so on; a doubled digit
     * above 9 loses 9 (see {@link #DOUBLED}).
     */
    private static int luhnSum(String digits) {
        int sum = 0;
        for (int i = 0; i < digits.length(); i++) {
            int digit = digits.charAt(digits.length() - 1 - i) - '0';
            sum += i % 2 == 1 ? DOUBLED[digit] : digit;
        }
        return sum;
    }

    private static Map<CardBrand, Layout> layouts() {
        Map<CardBrand, Layout> map = new EnumMap<>(CardBrand.class);
        map.put(CardBrand.VISA, new Layout(List.of("47", "48", "49"), 16));
        map.put(CardBrand.MASTERCARD, new Layout(List.of("51", "52", "53", "54"), 16));
        map.put(CardBrand.AMEX, new Layout(List.of("34", "37"), 15));
        map.put(CardBrand.ELO, new Layout(List.of("636368", "504175", "627780"), 16));
        map.put(CardBrand.HIPERCARD, new Layout(List.of("606282", "637095"), 16));
        return map;
    }

    /** The BIN prefixes a brand is generated with and the total length. */
    private record Layout(List<String> prefixes, int length) {}

    /** The BIN ranges of one brand, each pattern matched at the start of the number. */
    private record BrandRule(CardBrand brand, List<Pattern> patterns) {
        BrandRule(CardBrand brand, String... patterns) {
            this(brand, java.util.Arrays.stream(patterns).map(Pattern::compile).toList());
        }

        boolean matches(String number) {
            for (Pattern pattern : patterns) {
                Matcher m = pattern.matcher(number);
                if (m.lookingAt()) {
                    return true;
                }
            }
            return false;
        }
    }
}
