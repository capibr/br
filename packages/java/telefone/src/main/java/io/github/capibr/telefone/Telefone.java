package io.github.capibr.telefone;

import io.github.capibr.core.AbstractValidatableDocument;
import io.github.capibr.core.DocumentMeta;
import io.github.capibr.core.RandomSource;
import io.github.capibr.core.ReasonCode;
import io.github.capibr.core.ValidationException;
import io.github.capibr.core.ValidationResult;
import io.github.capibr.ddd.Ddd;
import io.github.capibr.ddd.DddInfo;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Validates Brazilian phone numbers by Anatel's numbering plan (Resolução Anatel 749/2022): numbers
 * with an area code (landline, mobile, satellite), non-geographic numbers (0300, 0303, 0500, 0800,
 * 0900) and designated short codes (190, 192 and others).
 *
 * <p>The input may carry the country code ({@code +55}), the national prefix {@code 0}, a carrier
 * selection code ({@code 0 21 11 ...}), ASCII whitespace, dots, hyphens and parentheses.
 */
public final class Telefone extends AbstractValidatableDocument {
    /**
     * Series of the non-geographic codes (Código Não Geográfico, 10 digits dialled after the
     * national prefix 0), Resolução Anatel 749/2022, art. 18.
     */
    private static final Map<String, TelefoneType> NON_GEOGRAPHIC = nonGeographic();

    /** What strip() drops: ASCII whitespace, dots, hyphens and parentheses. */
    private static final Pattern SEPARATORS = Pattern.compile("[\\t\\n\\x0B\\f\\r ().-]");

    /** The country code without its plus sign, before 10 or 11 digits. */
    private static final Pattern COUNTRY = Pattern.compile("55[0-9]{10,11}");

    /** The national prefix 0 and a carrier selection code, before 10 or 11 digits. */
    private static final Pattern CARRIER = Pattern.compile("0[1-9]{2}[0-9]{10,11}");

    /** The national prefix 0, before 10 or 11 digits. */
    private static final Pattern PREFIX = Pattern.compile("0[0-9]{10,11}");

    /** 0 and 10 digits: the shape of a non-geographic number. */
    private static final Pattern NON_GEOGRAPHIC_SHAPE = Pattern.compile("0[0-9]{10}");

    /** A character that is not an ASCII digit. */
    private static final Pattern NON_DIGIT = Pattern.compile("[^0-9]");

    /** A number with an area code, as E.164 takes it after +55. */
    private static final Pattern WITH_AREA_CODE = Pattern.compile("[1-9][0-9]{9,10}");

    /** National masks: (11) 2345-6789, (11) 98765-4321 and 0800 123 4567. */
    private static final Pattern LANDLINE_MASK =
            Pattern.compile("([1-9][0-9])([0-9]{4})([0-9]{4})");

    private static final Pattern MOBILE_MASK = Pattern.compile("([1-9][0-9])([0-9]{5})([0-9]{4})");

    private static final Pattern NON_GEOGRAPHIC_MASK =
            Pattern.compile("(0[0-9]{3})([0-9]{3})([0-9]{4})");

    /**
     * Wraps a number to validate.
     *
     * @param value the number as typed; {@code null} is reported as {@code invalid_format}
     */
    public Telefone(String value) {
        super(value);
    }

    /**
     * True when {@code value} is a valid Brazilian phone number.
     *
     * @param value the number as typed
     * @return whether it is valid
     */
    public static boolean isValid(String value) {
        return new Telefone(value).isValid();
    }

    /**
     * Validates {@code value} and returns the rich result; {@code meta().type()} holds the kind and
     * {@code meta().uf()} the state of the area code, when there is one.
     *
     * @param value the number as typed
     * @return the result
     */
    public static ValidationResult validate(String value) {
        return new Telefone(value).validate();
    }

    /**
     * Kind, area code and state of a valid number.
     *
     * @param value the number as typed
     * @return the information, or empty when the number is not valid
     */
    public static Optional<TelefoneInfo> info(String value) {
        return new Telefone(value).info();
    }

    /**
     * The national form: {@code (11) 2345-6789}, {@code (11) 98765-4321}, {@code 0800 123 4567}.
     * Best-effort: a short code or a value that fits no mask is returned stripped.
     *
     * @param value the number as typed
     * @return the formatted value
     */
    public static String format(String value) {
        return new Telefone(value).format();
    }

    /**
     * The E.164 form ({@code +5511987654321}) of a number with an area code; any other value is
     * returned stripped (best-effort, does not validate).
     *
     * @param value the number as typed
     * @return the E.164 form
     */
    public static String formatE164(String value) {
        return new Telefone(value).formatE164();
    }

    /**
     * The national form without separators: drops whitespace, dots, hyphens, parentheses, the
     * country code, the national prefix and a carrier selection code.
     *
     * @param value the number as typed
     * @return the stripped value
     */
    public static String strip(String value) {
        return new Telefone(value).strip();
    }

    /**
     * Generates a valid mobile number with a random area code in force, unformatted.
     *
     * @return a number that passes {@link #validate(String)}
     */
    public static String generate() {
        return generate(TelefoneType.MOBILE, (String) null, false);
    }

    /**
     * Generates a valid number of {@code type}, with a random area code when it takes one,
     * unformatted.
     *
     * @param type the kind of number
     * @return a number that passes {@link #validate(String)} as that kind
     * @throws IllegalArgumentException when {@code type} is {@code null}
     */
    public static String generate(TelefoneType type) {
        return generate(type, (String) null, false);
    }

    /**
     * Generates a valid number of {@code type}, with a random area code when it takes one.
     *
     * @param type the kind of number
     * @param formatted whether to return the national form
     * @return a number that passes {@link #validate(String)} as that kind
     * @throws IllegalArgumentException when {@code type} is {@code null}
     */
    public static String generate(TelefoneType type, boolean formatted) {
        return generate(type, (String) null, formatted);
    }

    /**
     * Generates a valid number of {@code type} with the area code {@code ddd} (as a number).
     *
     * @param type the kind of number
     * @param ddd the area code; ignored by the kinds without one
     * @param formatted whether to return the national form
     * @return a number that passes {@link #validate(String)} as that kind
     * @throws IllegalArgumentException when {@code type} is {@code null}
     * @throws ValidationException with reason {@code unknown_uf} when {@code ddd} is not a Código
     *     Nacional in force (for the kinds with an area code)
     */
    public static String generate(TelefoneType type, int ddd, boolean formatted) {
        return generate(type, Integer.toString(ddd), formatted);
    }

    /**
     * Generates a valid number of the given kind, for test data. Mobile numbers start with 9 and
     * landlines with 2 to 5, the ranges in use; the plan also reserves 7 and 8 (mobile) and 6
     * (landline) for later use. Draws as the other languages do.
     *
     * @param type the kind of number
     * @param ddd the area code ({@code "11"}, {@code "(011)"}), or {@code null} for a random one in
     *     force; ignored by the kinds without one
     * @param formatted whether to return the national form
     * @return a number that passes {@link #validate(String)} as that kind
     * @throws IllegalArgumentException when {@code type} is {@code null}
     * @throws ValidationException with reason {@code unknown_uf} when {@code ddd} is not a Código
     *     Nacional in force (for the kinds with an area code)
     */
    public static String generate(TelefoneType type, String ddd, boolean formatted) {
        String value = draw(type, ddd);
        return formatted ? format(value) : value;
    }

    /**
     * Kind, area code and state of the number; empty when it is not valid or was accepted by the
     * allow list only (which proves nothing about its shape).
     *
     * @return the information, or empty
     */
    public Optional<TelefoneInfo> info() {
        ValidationResult result = validate();
        DocumentMeta meta = result.meta();
        if (meta == null) {
            return Optional.empty();
        }
        TelefoneType type = typeOf(result.normalized());
        return Optional.of(
                new TelefoneInfo(
                        type,
                        hasAreaCode(type) ? result.normalized().substring(0, 2) : null,
                        meta.uf()));
    }

    /**
     * The E.164 form ({@code +5511987654321}) when the number has an area code; any other value is
     * returned as {@link #strip()} gives it (best-effort, does not validate).
     *
     * @return the E.164 form
     */
    public String formatE164() {
        String n = strip();
        return WITH_AREA_CODE.matcher(n).matches() ? "+55" + n : n;
    }

    @Override
    public Telefone denyList(Iterable<String> values) {
        super.denyList(values);
        return this;
    }

    @Override
    public Telefone denyList(String... values) {
        super.denyList(values);
        return this;
    }

    @Override
    public Telefone allowList(Iterable<String> values) {
        super.allowList(values);
        return this;
    }

    @Override
    public Telefone allowList(String... values) {
        super.allowList(values);
        return this;
    }

    @Override
    protected String documentName() {
        return "telefone";
    }

    /**
     * Brings the number to its national form: drops ASCII whitespace, dots, hyphens and
     * parentheses, then the country code ({@code +55}, or {@code 55} before 10 or 11 digits), the
     * national prefix {@code 0} with a carrier selection code ({@code 0} + 2 digits before 10 or 11
     * digits) or alone (before 10 or 11 digits). A non-geographic number keeps its {@code 0}. Any
     * other character is kept, so that validation reports it as invalid_format.
     */
    @Override
    protected String sanitize(String value) {
        String s = SEPARATORS.matcher(value).replaceAll("");
        if (s.startsWith("+55")) {
            return s.substring(3);
        }
        if (COUNTRY.matcher(s).matches()) {
            return s.substring(2);
        }
        if (CARRIER.matcher(s).matches()) {
            return s.substring(3);
        }
        if (PREFIX.matcher(s).matches() && !isNonGeographic(s)) {
            return s.substring(1);
        }
        return s;
    }

    @Override
    protected Optional<ReasonCode> doValidate() {
        String n = strip();

        if (NON_DIGIT.matcher(n).find()) {
            return Optional.of(ReasonCode.INVALID_FORMAT);
        }

        // Short codes: 3 digits (art. 13), some with extension digits (art. 14, § 3).
        int length = n.length();
        if (length >= 3 && length <= 5) {
            return ShortCodes.SHORT_CODES.containsKey(n)
                    ? Optional.empty()
                    : Optional.of(ReasonCode.INVALID_FORMAT);
        }

        // A number that still starts with 0 can only be a non-geographic one (art. 18).
        if (n.startsWith("0")) {
            return isNonGeographic(n) ? Optional.empty() : Optional.of(ReasonCode.WRONG_LENGTH);
        }

        // Area code + 8-digit user code starting with 2 to 6 (art. 11), or + 9-digit user code
        // starting with 7, 8 or 9 (art. 12).
        String first;
        if (length == 10) {
            first = "23456";
        } else if (length == 11) {
            first = "789";
        } else {
            return Optional.of(ReasonCode.WRONG_LENGTH);
        }
        if (first.indexOf(n.charAt(2)) < 0) {
            return Optional.of(ReasonCode.INVALID_FORMAT);
        }

        return Ddd.isValid(n.substring(0, 2))
                ? Optional.empty()
                : Optional.of(ReasonCode.UNKNOWN_UF);
    }

    /** Kind of a valid number, and the state of its area code when it has one. */
    @Override
    protected DocumentMeta extractMeta(String normalized) {
        TelefoneType type = typeOf(normalized);
        // A valid number with an area code has one in force, so info() is present here.
        String uf =
                hasAreaCode(type) ? Ddd.info(normalized.substring(0, 2)).orElseThrow().uf() : null;
        return DocumentMeta.builder().type(type.code()).uf(uf).build();
    }

    /**
     * National form: {@code (11) 2345-6789}, {@code (11) 98765-4321}, {@code 0800 123 4567}; a
     * short code or a value that fits no mask is returned as {@link #strip()} gives it.
     */
    @Override
    protected String mask(String stripped) {
        Matcher landline = LANDLINE_MASK.matcher(stripped);
        if (landline.matches()) {
            return landline.replaceFirst("($1) $2-$3");
        }
        Matcher mobile = MOBILE_MASK.matcher(stripped);
        if (mobile.matches()) {
            return mobile.replaceFirst("($1) $2-$3");
        }
        Matcher nonGeographic = NON_GEOGRAPHIC_MASK.matcher(stripped);
        return nonGeographic.matches() ? nonGeographic.replaceFirst("$1 $2 $3") : stripped;
    }

    private static String draw(TelefoneType type, String ddd) {
        if (type == null) {
            throw new IllegalArgumentException("telefone: unknown type null");
        }
        List<String> shortCodes = keysOf(ShortCodes.SHORT_CODES, type);
        if (!shortCodes.isEmpty()) {
            return shortCodes.get(RandomSource.randomInt(0, shortCodes.size() - 1));
        }
        List<String> series = keysOf(NON_GEOGRAPHIC, type);
        if (!series.isEmpty()) {
            return "0"
                    + series.get(RandomSource.randomInt(0, series.size() - 1))
                    + RandomSource.randomDigits(7);
        }
        String area = areaCode(ddd);
        if (type == TelefoneType.MOBILE) {
            return area + "9" + RandomSource.randomDigits(8);
        }
        return type == TelefoneType.LANDLINE
                ? area + RandomSource.randomInt(2, 5) + RandomSource.randomDigits(7)
                : area + "700" + RandomSource.randomDigits(6);
    }

    /** The given area code, checked, or a random one in force. */
    private static String areaCode(String ddd) {
        if (ddd == null) {
            List<DddInfo> codes = Ddd.all();
            return codes.get(RandomSource.randomInt(0, codes.size() - 1)).ddd();
        }
        return Ddd.info(ddd)
                .map(DddInfo::ddd)
                .orElseThrow(() -> new ValidationException("telefone", ReasonCode.UNKNOWN_UF, ddd));
    }

    /** The keys of {@code map} whose value is {@code type}, in order. */
    private static List<String> keysOf(Map<String, TelefoneType> map, TelefoneType type) {
        List<String> keys = new ArrayList<>();
        map.forEach((key, value) -> {
            if (value == type) {
                keys.add(key);
            }
        });
        return keys;
    }

    /** True for 0 + one of the non-geographic series + 7 digits. */
    private static boolean isNonGeographic(String value) {
        return NON_GEOGRAPHIC_SHAPE.matcher(value).matches()
                && NON_GEOGRAPHIC.containsKey(value.substring(1, 4));
    }

    private static boolean hasAreaCode(TelefoneType type) {
        return type == TelefoneType.LANDLINE
                || type == TelefoneType.MOBILE
                || type == TelefoneType.SATELLITE;
    }

    /**
     * Kind of a valid number. A number with an area code never matches a non-geographic series at
     * positions 2 to 4: its user code starts with 2 to 9, and every series has a 0 in the middle.
     */
    private static TelefoneType typeOf(String n) {
        TelefoneType shortCode = ShortCodes.SHORT_CODES.get(n);
        if (shortCode != null) {
            return shortCode;
        }
        if (n.startsWith("0")) {
            return NON_GEOGRAPHIC.get(n.substring(1, 4));
        }
        if (n.length() == 10) {
            return TelefoneType.LANDLINE;
        }
        return n.startsWith("700", 2) ? TelefoneType.SATELLITE : TelefoneType.MOBILE;
    }

    private static Map<String, TelefoneType> nonGeographic() {
        Map<String, TelefoneType> series = new LinkedHashMap<>();
        series.put("300", TelefoneType.SHARED_COST);
        series.put("303", TelefoneType.SHARED_COST);
        series.put("500", TelefoneType.DONATION);
        series.put("800", TelefoneType.TOLL_FREE);
        series.put("900", TelefoneType.PREMIUM_RATE);
        return series;
    }
}
