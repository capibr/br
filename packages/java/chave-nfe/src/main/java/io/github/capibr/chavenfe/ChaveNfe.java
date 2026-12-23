package io.github.capibr.chavenfe;

import io.github.capibr.cnpj.Cnpj;
import io.github.capibr.core.AbstractValidatableDocument;
import io.github.capibr.core.DocumentMeta;
import io.github.capibr.core.RandomSource;
import io.github.capibr.core.ReasonCode;
import io.github.capibr.core.ValidationResult;
import io.github.capibr.cpf.Cpf;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Validates, formats, decodes and generates the 44-character access key (chave de acesso) of NF-e,
 * NFC-e, CT-e, CT-e OS, MDF-e, BP-e, GTV-e, NF3e, NFCom, NFAg, NFGas and DC-e.
 *
 * <p>Checks the length, the characters (letters only in the 12 first positions of the issuer's
 * CNPJ, as the alphanumeric CNPJ allows), the state, the month, the model, the check digit (module
 * 11) and the issuer's CNPJ (through {@code capibr-cnpj}) or CPF (through {@code capibr-cpf}).
 */
public final class ChaveNfe extends AbstractValidatableDocument {
    /** IBGE codes of the 27 federative units, in ascending order (the order of a random draw). */
    private static final Map<String, String> UFS = ufs();

    /** The codes of {@link #UFS}, in order. */
    private static final List<String> UF_CODES = List.copyOf(UFS.keySet());

    /**
     * The document models whose access key has this layout, with their name, short identifier and
     * the size of the numeric code: 8 (cNF after tpEmis), 7 (nSiteAutoriz, then the code) or 6
     * (DC-e: tpEmit, nSiteAutoriz, then the code).
     */
    private static final Map<String, Model> MODELS =
            Map.ofEntries(
                    Map.entry("55", new Model("NF-e", "nfe", 8)),
                    Map.entry("57", new Model("CT-e", "cte", 8)),
                    Map.entry("58", new Model("MDF-e", "mdfe", 8)),
                    Map.entry("62", new Model("NFCom", "nfcom", 7)),
                    Map.entry("63", new Model("BP-e", "bpe", 8)),
                    Map.entry("64", new Model("GTV-e", "gtve", 8)),
                    Map.entry("65", new Model("NFC-e", "nfce", 8)),
                    Map.entry("66", new Model("NF3e", "nf3e", 7)),
                    Map.entry("67", new Model("CT-e OS", "cteos", 8)),
                    Map.entry("75", new Model("NFAg", "nfag", 7)),
                    Map.entry("76", new Model("NFGas", "nfgas", 7)),
                    Map.entry("99", new Model("DC-e", "dce", 6)));

    /**
     * Positions 7 to 18 (the CNPJ body) may hold letters; every other position is a digit. The key
     * has 44 bytes, so a match of these 44 ASCII characters covers all of it.
     */
    private static final Pattern SHAPE = Pattern.compile("[0-9]{6}[0-9A-Z]{12}[0-9]{26}");

    /** The separators the key drops: ASCII whitespace, '.', '/' and '-'. */
    private static final Pattern SEPARATORS = Pattern.compile("[\\t\\n\\x0B\\f\\r ./-]");

    /** A key of 44 letters and digits, which the mask splits into groups of 4. */
    private static final Pattern MASKABLE = Pattern.compile("[0-9A-Z]{44}");

    /** Four characters, a group of the mask. */
    private static final Pattern GROUP = Pattern.compile("(.{4})(?!$)");

    /** An upper-case ASCII letter: the issuer's CNPJ is alphanumeric. */
    private static final Pattern LETTER = Pattern.compile("[A-Z]");

    /** A model of the access key: its name, its short identifier and the size of its code. */
    private record Model(String name, String type, int codeSize) {}

    /**
     * Wraps a key to validate, with or without separators.
     *
     * @param value the key as typed; {@code null} is reported as {@code invalid_format}
     */
    public ChaveNfe(String value) {
        super(value);
    }

    /**
     * True when {@code value} is a valid access key, with or without separators.
     *
     * @param value the key as typed
     * @return whether it is valid
     */
    public static boolean isValid(String value) {
        return new ChaveNfe(value).isValid();
    }

    /**
     * Validates {@code value} and returns the rich result; {@code meta()} holds the state ({@code
     * uf}), the model ({@code type}) and whether the issuer's CNPJ has letters ({@code
     * isAlphanumeric}).
     *
     * @param value the key as typed
     * @return the result
     */
    public static ValidationResult validate(String value) {
        return new ChaveNfe(value).validate();
    }

    /**
     * Groups the 44 characters in blocks of 4, as the DANFE prints the key; anything else is
     * returned as {@link #strip(String)} gives it.
     *
     * @param value the key as typed
     * @return the formatted value
     */
    public static String format(String value) {
        return new ChaveNfe(value).format();
    }

    /**
     * Removes the separators (ASCII whitespace, '.', '/' and '-') and uppercases the ASCII letters;
     * any other character is kept, so that validation reports it as {@code invalid_format}.
     *
     * @param value the key as typed
     * @return the key without separators
     */
    public static String strip(String value) {
        return new ChaveNfe(value).strip();
    }

    /**
     * The decoded fields of a valid key: state, date, issuer, model, series, number and codes.
     *
     * @param value the key as typed
     * @return the fields, or empty when the value is not a valid key
     */
    public static Optional<ChaveNfeInfo> parse(String value) {
        return new ChaveNfe(value).parse();
    }

    /**
     * Generates a valid NF-e (model 55) key with a numeric CNPJ, unformatted.
     *
     * @return a key that passes {@link #validate(String)}
     */
    public static String generate() {
        return generate("55", false);
    }

    /**
     * Generates a valid key of {@code model} with a numeric CNPJ, unformatted.
     *
     * @param model the model code, e.g. {@code "65"} (NFC-e)
     * @return a key that passes {@link #validate(String)}
     * @throws IllegalArgumentException when {@code model} is not one of the known models
     */
    public static String generate(String model) {
        return generate(model, false);
    }

    /**
     * Generates a valid key of {@code model} whose issuer is a numeric CNPJ. Draws as the other
     * languages do: the state, the year, the month, the CNPJ, then the 21 digits after the model.
     *
     * @param model the model code, e.g. {@code "55"} (NF-e)
     * @param formatted whether to group the key in blocks of 4
     * @return a key that passes {@link #validate(String)}
     * @throws IllegalArgumentException when {@code model} is not one of the known models
     */
    public static String generate(String model, boolean formatted) {
        return generate(model, formatted, false);
    }

    /**
     * Generates a valid NF-e (model 55) key whose issuer is an alphanumeric CNPJ, unformatted.
     *
     * @return a key that passes {@link #validate(String)}
     */
    public static String generateAlphanumeric() {
        return generate("55", false, true);
    }

    /**
     * Generates a valid key of {@code model} whose issuer is an alphanumeric CNPJ: the {@code
     * generate(model, formatted, true)} of the other languages.
     *
     * @param model the model code, e.g. {@code "55"} (NF-e)
     * @param formatted whether to group the key in blocks of 4
     * @return a key that passes {@link #validate(String)}
     * @throws IllegalArgumentException when {@code model} is not one of the known models
     */
    public static String generateAlphanumeric(String model, boolean formatted) {
        return generate(model, formatted, true);
    }

    private static String generate(String model, boolean formatted, boolean alphanumeric) {
        if (model == null || !MODELS.containsKey(model)) {
            throw new IllegalArgumentException("Unknown model: " + model);
        }
        String body =
                UF_CODES.get(RandomSource.randomInt(0, UF_CODES.size() - 1))
                        + RandomSource.randomDigits(2)
                        + twoDigits(RandomSource.randomInt(1, 12))
                        + (alphanumeric ? Cnpj.generateAlphanumeric() : Cnpj.generate())
                        + model
                        + RandomSource.randomDigits(21);
        String key = body + checkDigit(body);
        return formatted ? format(key) : key;
    }

    /**
     * The decoded fields of the key. The allow and deny lists are not consulted: this reads the key
     * itself.
     *
     * @return the fields, or empty when the value is not a valid key
     */
    public Optional<ChaveNfeInfo> parse() {
        if (doValidate().isPresent()) {
            return Optional.empty();
        }
        String value = strip();
        IssuerType issuerType = issuerType(value);
        String code = value.substring(20, 22);
        Model model = MODELS.get(code);
        int size = model.codeSize();

        return Optional.of(
                new ChaveNfeInfo(
                        UFS.get(value.substring(0, 2)),
                        value.substring(0, 2),
                        2000 + Integer.parseInt(value.substring(2, 4)),
                        Integer.parseInt(value.substring(4, 6)),
                        value.substring(issuerType == IssuerType.CNPJ ? 6 : 9, 20),
                        issuerType,
                        code,
                        model.name(),
                        model.type(),
                        value.substring(22, 25),
                        value.substring(25, 34),
                        value.substring(34, 35),
                        size < 8 ? value.substring(43 - size - 1, 43 - size) : null,
                        size == 6 ? value.substring(35, 36) : null,
                        value.substring(43 - size, 43),
                        value.substring(43)));
    }

    @Override
    public ChaveNfe denyList(Iterable<String> values) {
        super.denyList(values);
        return this;
    }

    @Override
    public ChaveNfe denyList(String... values) {
        super.denyList(values);
        return this;
    }

    @Override
    public ChaveNfe allowList(Iterable<String> values) {
        super.allowList(values);
        return this;
    }

    @Override
    public ChaveNfe allowList(String... values) {
        super.allowList(values);
        return this;
    }

    @Override
    protected String documentName() {
        return "chave-nfe";
    }

    /**
     * The key keeps letters (alphanumeric CNPJ), so it cannot strip to digits only: removes the
     * separators (ASCII whitespace, '.', '/' and '-') and uppercases ASCII letters. Any other
     * character is kept so that validation reports it as invalid_format.
     */
    @Override
    protected String sanitize(String value) {
        String kept = SEPARATORS.matcher(value).replaceAll("");
        StringBuilder out = new StringBuilder(kept.length());
        for (int i = 0; i < kept.length(); i++) {
            char c = kept.charAt(i);
            out.append(c >= 'a' && c <= 'z' ? (char) (c - 32) : c);
        }
        return out.toString();
    }

    @Override
    protected Optional<ReasonCode> doValidate() {
        String value = strip();

        // 44 characters, counted in UTF-8 bytes as PHP does.
        if (utf8Length(value) != 44) {
            return Optional.of(ReasonCode.WRONG_LENGTH);
        }
        if (!SHAPE.matcher(value).matches()) {
            return Optional.of(ReasonCode.INVALID_FORMAT);
        }
        if (!UFS.containsKey(value.substring(0, 2))) {
            return Optional.of(ReasonCode.UNKNOWN_UF);
        }
        int month = Integer.parseInt(value.substring(4, 6));
        if (month < 1 || month > 12 || !MODELS.containsKey(value.substring(20, 22))) {
            return Optional.of(ReasonCode.INVALID_FORMAT);
        }
        if (checkDigit(value.substring(0, 43)) != value.charAt(43) - '0') {
            return Optional.of(ReasonCode.BAD_CHECK_DIGIT);
        }
        return issuerType(value) == null
                ? Optional.of(ReasonCode.BAD_CHECK_DIGIT)
                : Optional.empty();
    }

    /**
     * The state, the model ({@code nfe}, {@code cte} and so on) and whether the CNPJ has letters.
     */
    @Override
    protected DocumentMeta extractMeta(String normalized) {
        return DocumentMeta.builder()
                .uf(UFS.get(normalized.substring(0, 2)))
                .type(MODELS.get(normalized.substring(20, 22)).type())
                .isAlphanumeric(LETTER.matcher(normalized).find())
                .build();
    }

    /** Groups of 4 characters separated by spaces, as the DANFE prints the key. */
    @Override
    protected String mask(String stripped) {
        return MASKABLE.matcher(stripped).matches()
                ? GROUP.matcher(stripped).replaceAll("$1 ")
                : stripped;
    }

    /**
     * {@code CNPJ} when positions 7 to 20 are a valid CNPJ, {@code CPF} when they are 000 followed
     * by a valid CPF (the MOC fills a CPF with zeros on the left), else {@code null}.
     */
    private static IssuerType issuerType(String value) {
        String issuer = value.substring(6, 20);
        if (Cnpj.isValid(issuer)) {
            return IssuerType.CNPJ;
        }
        return issuer.startsWith("000") && Cpf.isValid(issuer.substring(3)) ? IssuerType.CPF : null;
    }

    /**
     * Module 11 check digit over the first 43 characters, each valued at its ASCII code minus 48
     * (digits are 0 to 9, letters A to Z 17 to 42): weights 2 to 9 from the rightmost character,
     * starting again at 2; 0 when the remainder is 0 or 1, else 11 minus it.
     */
    private static int checkDigit(String chars) {
        int sum = 0;
        int weight = 2;
        for (int i = chars.length() - 1; i >= 0; i--) {
            sum += (chars.charAt(i) - 48) * weight;
            weight = weight == 9 ? 2 : weight + 1;
        }
        int rest = sum % 11;
        return rest < 2 ? 0 : 11 - rest;
    }

    /** {@code value} (1 to 12) with two digits. */
    private static String twoDigits(int value) {
        return value < 10 ? "0" + value : String.valueOf(value);
    }

    /**
     * Length of {@code value} in UTF-8 bytes, as PHP's strlen() and the TypeScript TextEncoder
     * count it, with a lone surrogate counted as 3 (TextEncoder writes U+FFFD for it).
     */
    static int utf8Length(String value) {
        int bytes = 0;
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c < 0x80) {
                bytes += 1;
            } else if (c < 0x800) {
                bytes += 2;
            } else if (Character.isHighSurrogate(c)
                    && i + 1 < value.length()
                    && Character.isLowSurrogate(value.charAt(i + 1))) {
                bytes += 4;
                i++;
            } else {
                bytes += 3;
            }
        }
        return bytes;
    }

    private static Map<String, String> ufs() {
        Map<String, String> ufs = new LinkedHashMap<>();
        String[] pairs = {
            "11", "RO", "12", "AC", "13", "AM", "14", "RR", "15", "PA", "16", "AP", "17", "TO",
            "21", "MA", "22", "PI", "23", "CE", "24", "RN", "25", "PB", "26", "PE", "27", "AL",
            "28", "SE", "29", "BA", "31", "MG", "32", "ES", "33", "RJ", "35", "SP", "41", "PR",
            "42", "SC", "43", "RS", "50", "MS", "51", "MT", "52", "GO", "53", "DF"
        };
        for (int i = 0; i < pairs.length; i += 2) {
            ufs.put(pairs[i], pairs[i + 1]);
        }
        return ufs;
    }
}
