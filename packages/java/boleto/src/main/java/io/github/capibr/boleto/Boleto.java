package io.github.capibr.boleto;

import io.github.capibr.core.AbstractValidatableDocument;
import io.github.capibr.core.DocumentMeta;
import io.github.capibr.core.RandomSource;
import io.github.capibr.core.ReasonCode;
import io.github.capibr.core.ValidationResult;
import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Validates, converts and decodes Brazilian boletos.
 *
 * <p>Bancário (bank collection, Banco Central Carta-Circular 2.926): a 44-digit barcode or a
 * 47-digit typeable line (linha digitável), with three module 10 field check digits and a module 11
 * general check digit. Arrecadação (FEBRABAN collection layout): a 44-digit barcode starting with 8
 * or a 48-digit typeable line, with module 10 or 11 check digits chosen by the value identifier.
 */
public final class Boleto extends AbstractValidatableDocument {
    /** FEBRABAN segment codes of arrecadação (position 2) and their names. */
    private static final Map<Character, String> SEGMENTS =
            Map.of(
                    '1', "Prefeituras",
                    '2', "Saneamento",
                    '3', "Energia Elétrica e Gás",
                    '4', "Telecomunicações",
                    '5', "Órgãos Governamentais",
                    '6', "Carnes e Assemelhados ou demais",
                    '7', "Multas de trânsito",
                    '9', "Uso exclusivo do banco");

    /** The segment codes FEBRABAN defines (0 and 8 are not defined). */
    private static final String SEGMENT_CODES = "12345679";

    /** Value identifiers (position 3): 6 and 7 use module 10, 8 and 9 use module 11. */
    private static final String VALUE_IDENTIFIERS = "6789";

    /**
     * First digits the generator draws for a bank code: anything but 8, which marks arrecadação.
     */
    private static final String BANK_FIRST_DIGITS = "012345679";

    /** Day 1000 of the due-date factor cycle that started on 2025-02-22. */
    private static final LocalDate FACTOR_BASE = LocalDate.of(2025, 2, 22);

    /** The bancário typeable line, split into the groups of its mask. */
    private static final Pattern LINE_47 =
            Pattern.compile(
                    "([0-9]{5})([0-9]{5})([0-9]{5})([0-9]{6})([0-9]{5})([0-9]{6})([0-9])([0-9]{14})");

    /** The arrecadação typeable line, split into its four fields and their check digits. */
    private static final Pattern LINE_48 =
            Pattern.compile(
                    "([0-9]{11})([0-9])([0-9]{11})([0-9])([0-9]{11})([0-9])([0-9]{11})([0-9])");

    /**
     * Wraps a boleto to validate: a barcode (44 digits) or a typeable line (47 or 48), with or
     * without separators.
     *
     * @param value the boleto as typed; {@code null} is reported as {@code invalid_format}
     */
    public Boleto(String value) {
        super(value);
    }

    /**
     * True when {@code value} is a valid boleto: a barcode (44 digits) or a typeable line (47 or
     * 48).
     *
     * @param value the boleto as typed
     * @return whether it is valid
     */
    public static boolean isValid(String value) {
        return new Boleto(value).isValid();
    }

    /**
     * Validates {@code value} and returns the rich result; {@code meta().type()} holds the boleto
     * family ({@code "bancario"} or {@code "arrecadacao"}).
     *
     * @param value the boleto as typed
     * @return the result
     */
    public static ValidationResult validate(String value) {
        return new Boleto(value).validate();
    }

    /**
     * Applies the mask of the typeable line (47 or 48 digits); a barcode, or anything else, is
     * returned stripped.
     *
     * @param value the boleto as typed
     * @return the formatted value
     */
    public static String format(String value) {
        return new Boleto(value).format();
    }

    /**
     * Removes every character that is not an ASCII digit.
     *
     * @param value the boleto as typed
     * @return the digits
     */
    public static String strip(String value) {
        return new Boleto(value).strip();
    }

    /**
     * Decodes a valid boleto: type, barcode, typeable line, bank, due date, amount and segment.
     *
     * @param value the boleto as typed
     * @return the decoded fields, or empty when the value is not a valid boleto
     */
    public static Optional<BoletoInfo> parse(String value) {
        return new Boleto(value).parse();
    }

    /**
     * The 44-digit barcode of a valid boleto.
     *
     * @param value the boleto as typed
     * @return the barcode, or empty when the value is not a valid boleto
     */
    public static Optional<String> toBarcode(String value) {
        return new Boleto(value).toBarcode();
    }

    /**
     * The typeable line (digits only) of a valid boleto.
     *
     * @param value the boleto as typed
     * @return the typeable line, or empty when the value is not a valid boleto
     */
    public static Optional<String> toLinhaDigitavel(String value) {
        return new Boleto(value).toLinhaDigitavel();
    }

    /**
     * Generates a valid bancário boleto and returns its typeable line (47 digits), unmasked.
     *
     * @return a typeable line that passes {@link #validate(String)}
     */
    public static String generate() {
        return generate(BoletoType.BANCARIO, false);
    }

    /**
     * Generates a valid boleto of {@code type} and returns its typeable line, unmasked.
     *
     * @param type the family
     * @return a typeable line that passes {@link #validate(String)}
     * @throws IllegalArgumentException when {@code type} is {@code null}
     */
    public static String generate(BoletoType type) {
        return generate(type, false);
    }

    /**
     * Generates a valid boleto and returns its typeable line: 47 digits for {@code BANCARIO}, 48
     * for {@code ARRECADACAO}. Draws as the other languages do, so a seeded source gives the same
     * boleto.
     *
     * @param type the family
     * @param formatted whether to apply the mask of the typeable line
     * @return a typeable line that passes {@link #validate(String)}
     * @throws IllegalArgumentException when {@code type} is {@code null}
     */
    public static String generate(BoletoType type, boolean formatted) {
        String barcode;
        if (type == BoletoType.BANCARIO) {
            String bank = String.valueOf(BANK_FIRST_DIGITS.charAt(randomIndex(BANK_FIRST_DIGITS)));
            String rest = RandomSource.randomDigits(3, bank) + "9";
            String tail = RandomSource.randomInt(1000, 9999) + RandomSource.randomDigits(35);
            barcode = rest + mod11Bancario(rest + tail) + tail;
        } else if (type == BoletoType.ARRECADACAO) {
            String head =
                    "8"
                            + SEGMENT_CODES.charAt(randomIndex(SEGMENT_CODES))
                            + VALUE_IDENTIFIERS.charAt(randomIndex(VALUE_IDENTIFIERS));
            String tail = RandomSource.randomDigits(40);
            barcode = head + arrecadacaoCheckDigit(head + tail) + tail;
        } else {
            throw new IllegalArgumentException("Unknown boleto type: null");
        }
        String line = lineOf(barcode);
        return formatted ? format(line) : line;
    }

    /**
     * Decodes the boleto: type, barcode, typeable line, bank, due date, amount and segment. The
     * allow and deny lists are not consulted: this reads the number itself.
     *
     * @return the decoded fields, or empty when the value is not a valid boleto
     */
    public Optional<BoletoInfo> parse() {
        if (doValidate().isPresent()) {
            return Optional.empty();
        }
        String barcode = barcodeOf(strip());
        String line = lineOf(barcode);

        if (barcode.charAt(0) == '8') {
            int identifier = barcode.charAt(2) - '0';
            return Optional.of(
                    new BoletoInfo(
                            BoletoType.ARRECADACAO,
                            barcode,
                            line,
                            null,
                            null,
                            null,
                            null,
                            identifier % 2 == 0 ? Long.valueOf(barcode.substring(4, 15)) : null,
                            barcode.charAt(1) - '0',
                            SEGMENTS.get(barcode.charAt(1)),
                            identifier,
                            null));
        }

        int dueFactor = Integer.parseInt(barcode.substring(5, 9));
        return Optional.of(
                new BoletoInfo(
                        BoletoType.BANCARIO,
                        barcode,
                        line,
                        barcode.substring(0, 3),
                        barcode.substring(3, 4),
                        dueFactor,
                        dueFactor < 1000 ? null : FACTOR_BASE.plusDays(dueFactor - 1000L),
                        Long.valueOf(barcode.substring(9, 19)),
                        null,
                        null,
                        null,
                        barcode.substring(19)));
    }

    /**
     * The 44-digit barcode.
     *
     * @return the barcode, or empty when the value is not a valid boleto
     */
    public Optional<String> toBarcode() {
        return parse().map(BoletoInfo::barcode);
    }

    /**
     * The typeable line, digits only.
     *
     * @return the typeable line, or empty when the value is not a valid boleto
     */
    public Optional<String> toLinhaDigitavel() {
        return parse().map(BoletoInfo::linhaDigitavel);
    }

    @Override
    public Boleto denyList(Iterable<String> values) {
        super.denyList(values);
        return this;
    }

    @Override
    public Boleto denyList(String... values) {
        super.denyList(values);
        return this;
    }

    @Override
    public Boleto allowList(Iterable<String> values) {
        super.allowList(values);
        return this;
    }

    @Override
    public Boleto allowList(String... values) {
        super.allowList(values);
        return this;
    }

    @Override
    protected String documentName() {
        return "boleto";
    }

    @Override
    protected Optional<ReasonCode> doValidate() {
        String value = strip();
        int length = value.length();

        if (length != 44 && length != 47 && length != 48) {
            return Optional.of(ReasonCode.WRONG_LENGTH);
        }
        if (typeOf(value) == BoletoType.ARRECADACAO) {
            // A typeable line of 47 digits is bancário only, and a bank code never takes the 8
            // that identifies arrecadação, so such a line cannot convert to a barcode.
            if (length == 47
                    || value.charAt(0) != '8'
                    || SEGMENT_CODES.indexOf(value.charAt(1)) < 0
                    || VALUE_IDENTIFIERS.indexOf(value.charAt(2)) < 0) {
                return Optional.of(ReasonCode.INVALID_FORMAT);
            }
            if (length == 48) {
                for (int i = 0; i < 48; i += 12) {
                    String field = value.substring(i, i + 11);
                    if (fieldCheckDigit(value, field) != value.charAt(i + 11) - '0') {
                        return Optional.of(ReasonCode.BAD_CHECK_DIGIT);
                    }
                }
            }
        } else if (length == 47) {
            if (fieldFails(value, 0, 9) || fieldFails(value, 10, 20) || fieldFails(value, 21, 31)) {
                return Optional.of(ReasonCode.BAD_CHECK_DIGIT);
            }
        }

        return generalCheckDigitOk(barcodeOf(value))
                ? Optional.empty()
                : Optional.of(ReasonCode.BAD_CHECK_DIGIT);
    }

    /** The boleto family. */
    @Override
    protected DocumentMeta extractMeta(String normalized) {
        return DocumentMeta.builder().type(typeOf(normalized).code()).build();
    }

    /**
     * Masks of the typeable line: {@code 00000.00000 00000.000000 00000.000000 0 00000000000000}
     * (bancário, 47 digits) and {@code 00000000000-0 00000000000-0 00000000000-0 00000000000-0}
     * (arrecadação, 48 digits). A barcode (44 digits) has no mask.
     */
    @Override
    protected String mask(String stripped) {
        Matcher line47 = LINE_47.matcher(stripped);
        if (line47.matches()) {
            return line47.replaceFirst("$1.$2 $3.$4 $5.$6 $7 $8");
        }
        Matcher line48 = LINE_48.matcher(stripped);
        return line48.matches() ? line48.replaceFirst("$1-$2 $3-$4 $5-$6 $7-$8") : stripped;
    }

    /** A random position of {@code chars}. */
    private static int randomIndex(String chars) {
        return RandomSource.randomInt(0, chars.length() - 1);
    }

    /** Whether the module 10 check digit at {@code end} of a bancário field fails. */
    private static boolean fieldFails(String value, int start, int end) {
        return mod10(value.substring(start, end)) != value.charAt(end) - '0';
    }

    /**
     * Module 10 check digit: weights 2, 1, 2, 1, ... from the rightmost digit, the digits of each
     * product added up, and 10 minus the remainder of the sum by 10 (0 when it is 0).
     */
    private static int mod10(String digits) {
        int sum = 0;
        int weight = 2;
        for (int i = digits.length() - 1; i >= 0; i--) {
            int product = (digits.charAt(i) - '0') * weight;
            sum += product > 9 ? product - 9 : product;
            weight = 3 - weight;
        }
        return (10 - sum % 10) % 10;
    }

    /** Weighted sum of module 11: weights 2, 3, ..., 9 from the rightmost digit, then 2 again. */
    private static int sum11(String digits) {
        int sum = 0;
        int weight = 2;
        for (int i = digits.length() - 1; i >= 0; i--) {
            sum += (digits.charAt(i) - '0') * weight;
            weight = weight == 9 ? 2 : weight + 1;
        }
        return sum % 11;
    }

    /** Arrecadação module 11: 11 minus the remainder, 0 when the remainder is 0 or 1. */
    private static int mod11Arrecadacao(String digits) {
        int rest = sum11(digits);
        return rest < 2 ? 0 : 11 - rest;
    }

    /** Bancário module 11 (general check digit): 11 minus the remainder, 1 for 0, 10 or 11. */
    private static int mod11Bancario(String digits) {
        int rest = sum11(digits);
        return rest < 2 ? 1 : 11 - rest;
    }

    /**
     * The boleto family: a value that starts with 8 (the FEBRABAN product identifier of
     * arrecadação) or has 48 digits is arrecadação, anything else is bancário.
     */
    private static BoletoType typeOf(String value) {
        return value.charAt(0) == '8' || value.length() == 48
                ? BoletoType.ARRECADACAO
                : BoletoType.BANCARIO;
    }

    /** Module 10 for value identifiers 6 and 7, module 11 for 8 and 9. */
    private static int fieldCheckDigit(String value, String field) {
        return value.charAt(2) < '8' ? mod10(field) : mod11Arrecadacao(field);
    }

    /** The general check digit of an arrecadação barcode, over its 43 other digits. */
    private static int arrecadacaoCheckDigit(String digits) {
        return fieldCheckDigit(digits, digits);
    }

    /** Whether the general check digit of a 44-digit barcode verifies. */
    private static boolean generalCheckDigitOk(String barcode) {
        if (barcode.charAt(0) == '8') {
            String rest = barcode.substring(0, 3) + barcode.substring(4);
            return arrecadacaoCheckDigit(rest) == barcode.charAt(3) - '0';
        }
        return mod11Bancario(barcode.substring(0, 4) + barcode.substring(5))
                == barcode.charAt(4) - '0';
    }

    /** The 44-digit barcode of a barcode or typeable line (47 or 48 digits). */
    private static String barcodeOf(String value) {
        if (value.length() == 47) {
            return value.substring(0, 4)
                    + value.substring(32)
                    + value.substring(4, 9)
                    + value.substring(10, 20)
                    + value.substring(21, 31);
        }
        if (value.length() == 48) {
            return value.substring(0, 11)
                    + value.substring(12, 23)
                    + value.substring(24, 35)
                    + value.substring(36, 47);
        }
        return value;
    }

    /** The typeable line (digits only) of a valid 44-digit barcode. */
    private static String lineOf(String barcode) {
        if (barcode.charAt(0) == '8') {
            StringBuilder line = new StringBuilder(48);
            for (int i = 0; i < 44; i += 11) {
                String field = barcode.substring(i, i + 11);
                line.append(field).append(fieldCheckDigit(barcode, field));
            }
            return line.toString();
        }
        String field1 = barcode.substring(0, 4) + barcode.substring(19, 24);
        String field2 = barcode.substring(24, 34);
        String field3 = barcode.substring(34);
        return field1
                + mod10(field1)
                + field2
                + mod10(field2)
                + field3
                + mod10(field3)
                + barcode.substring(4, 19);
    }
}
