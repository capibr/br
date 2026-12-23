package io.github.capibr.pixcopiaecola;

import io.github.capibr.core.AbstractValidatableDocument;
import io.github.capibr.core.DocumentMeta;
import io.github.capibr.core.RandomSource;
import io.github.capibr.core.ReasonCode;
import io.github.capibr.core.ValidationResult;
import io.github.capibr.pix.Pix;
import io.github.capibr.pix.PixKeyType;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Reads, validates and builds the PIX copia e cola: the BR Code text (EMV QRCPS Merchant-Presented
 * Mode, as the Banco Central adopts it for PIX) that a payer pastes into the bank app.
 *
 * <p>Validation checks the structure (ID, length and value objects, 00 first and 63 last, no
 * repeated object), the mandatory objects, the PIX Merchant Account Information (GUI {@code
 * br.gov.bcb.pix} with a key or a URL), the length and the content of each known object, the PIX
 * key (through {@code capibr-pix}) and the CRC16. It works offline: it does not fetch the payload
 * of a dynamic code or look the key up in the DICT. Lengths count characters (Unicode code points),
 * as the other languages do.
 */
public final class PixCopiaECola extends AbstractValidatableDocument {
    /** The GUI of the PIX arrangement in a Merchant Account Information template. */
    private static final String GUI = "br.gov.bcb.pix";

    /**
     * The GUI in any case of the ASCII letters: without {@code UNICODE_CASE}, a Java pattern folds
     * A to Z only, as the other languages do (the dotted I does not read as an i).
     */
    private static final Pattern GUI_ANY_CASE =
            Pattern.compile(Pattern.quote(GUI), Pattern.CASE_INSENSITIVE);

    /** What PHP's trim() removes: space, tab, line feed, carriage return, NUL and vertical tab. */
    private static final String TRIMMED = " \t\n\r\0\u000B";

    /** Root objects every PIX BR Code carries besides 00 (first), 63 (last) and the PIX MAI. */
    private static final List<String> MANDATORY = List.of("52", "53", "58", "59", "60", "62");

    /** Maximum length of each root object (EMV QRCPS and Manual do BR Code tables). */
    private static final Map<String, Integer> ROOT_MAX = Map.of("54", 13, "59", 25, "60", 15);

    /** Fixed length of each root object that has one. */
    private static final Map<String, Integer> ROOT_FIXED =
            Map.of("00", 2, "01", 2, "52", 4, "53", 3, "58", 2, "63", 4);

    /** Fixed length of the fss (26-03) in the PIX template. */
    private static final Map<String, Integer> MAI_FIXED = Map.of("03", 8);

    /** Maximum length of the txid (62-05) in the additional data template. */
    private static final Map<String, Integer> ADDITIONAL_MAX = Map.of("05", 25);

    /** An ID and a length: four ASCII digits. */
    private static final Pattern HEAD = Pattern.compile("[0-9]{4}");

    /** A character that is not an ASCII digit. */
    private static final Pattern NON_DIGIT = Pattern.compile("[^0-9]");

    /** An amount as field 54 writes it: digits with an optional decimal point. */
    private static final Pattern AMOUNT = Pattern.compile("[0-9]+\\.?[0-9]*|\\.[0-9]+");

    /** A digit from 1 to 9: an amount above zero. */
    private static final Pattern NONZERO = Pattern.compile("[1-9]");

    /** A character that is not an ASCII hexadecimal digit. */
    private static final Pattern NON_HEX = Pattern.compile("[^0-9A-Fa-f]");

    /** The protocol a payload URL must not carry, in any case of the ASCII letters. */
    private static final Pattern URL_PROTOCOL =
            Pattern.compile("https?://", Pattern.CASE_INSENSITIVE);

    /** A transaction id: letters and digits, or {@code ***} (no id). */
    private static final Pattern TXID = Pattern.compile("\\*\\*\\*|[A-Za-z0-9]+");

    /**
     * Wraps a BR Code to validate.
     *
     * @param value the code as pasted; {@code null} is reported as {@code invalid_format}
     */
    public PixCopiaECola(String value) {
        super(value);
    }

    /**
     * True when {@code value} is a valid PIX copia e cola (BR Code).
     *
     * @param value the code as pasted
     * @return whether it is valid
     */
    public static boolean isValid(String value) {
        return new PixCopiaECola(value).isValid();
    }

    /**
     * Validates {@code value} and returns the rich result; {@code meta().type()} is {@code
     * "static"} or {@code "dynamic"} and {@code meta().keyType()} the type of the PIX key.
     *
     * @param value the code as pasted
     * @return the result
     */
    public static ValidationResult validate(String value) {
        return new PixCopiaECola(value).validate();
    }

    /**
     * The BR Code has no mask: returns the code without the surrounding whitespace.
     *
     * @param value the code as pasted
     * @return the trimmed code
     */
    public static String format(String value) {
        return new PixCopiaECola(value).format();
    }

    /**
     * Removes the surrounding whitespace; the code itself is kept as typed.
     *
     * @param value the code as pasted
     * @return the trimmed code
     */
    public static String strip(String value) {
        return new PixCopiaECola(value).strip();
    }

    /**
     * The fields of a valid BR Code (key, amount, payee, txid and the others).
     *
     * @param value the code as pasted
     * @return the fields, or empty when the value is not a valid BR Code
     */
    public static Optional<PixCopiaEColaInfo> parse(String value) {
        return new PixCopiaECola(value).parse();
    }

    /**
     * Builds a static BR Code (PIX copia e cola) from its fields.
     *
     * @param options the fields of the code
     * @return a code that passes {@link #validate(String)}
     * @throws IllegalArgumentException when a field does not fit the BR Code: an amount that is not
     *     a positive integer of cents, a value longer than 99 characters, or a code that would not
     *     validate (an invalid key, a name over 25 characters, a city over 15, a txid with other
     *     characters than letters and digits, and so on)
     */
    public static String build(PixCopiaEColaOptions options) {
        Long amount = options.amountInCents();
        if (amount != null && amount < 1) {
            throw new IllegalArgumentException("amountInCents must be a positive integer");
        }
        String mai =
                tlv("00", GUI)
                        + tlv("01", options.key())
                        + (options.infoAdicional() == null
                                ? ""
                                : tlv("02", options.infoAdicional()));
        String txid = options.txid();
        String category = options.merchantCategoryCode();
        String payload =
                tlv("00", "01")
                        + (options.unique() ? tlv("01", "12") : "")
                        + tlv("26", mai)
                        + tlv("52", category == null ? "0000" : category)
                        + tlv("53", "986")
                        + (amount == null
                                ? ""
                                : tlv("54", amount / 100 + "." + twoDigits(amount % 100)))
                        + tlv("58", "BR")
                        + tlv("59", options.merchantName())
                        + tlv("60", options.merchantCity())
                        + (options.postalCode() == null ? "" : tlv("61", options.postalCode()))
                        + tlv("62", tlv("05", txid == null ? "***" : txid))
                        + "6304";
        String code = payload + crc16(payload);

        ValidationResult result = validate(code);
        if (!result.valid()) {
            throw new IllegalArgumentException("Invalid BR Code: " + result.reason().code());
        }
        return code;
    }

    /**
     * Generates a valid static BR Code for test data, with a random key (EVP).
     *
     * @return a code that passes {@link #validate(String)}
     */
    public static String generate() {
        return generate(PixKeyType.EVP);
    }

    /**
     * Generates a valid static BR Code for test data: a generated key of the given type, a
     * fictitious payee, a random amount and a random txid, drawn as the other languages do.
     *
     * @param keyType the type of the key
     * @return a code that passes {@link #validate(String)}
     * @throws IllegalArgumentException when {@code keyType} is {@code null}
     */
    public static String generate(PixKeyType keyType) {
        return build(
                PixCopiaEColaOptions.of(Pix.generate(keyType), "FULANO DE TAL", "BRASILIA")
                        .withAmountInCents((long) RandomSource.randomInt(1, 1_000_000))
                        .withTxid("CAPIBR" + RandomSource.randomDigits(10)));
    }

    /**
     * The parsed fields of a valid code. The allow and deny lists are not consulted.
     *
     * @return the fields, or empty when the value is not a valid BR Code
     */
    public Optional<PixCopiaEColaInfo> parse() {
        if (doValidate().isPresent()) {
            return Optional.empty();
        }
        Parsed parsed = structure(strip());
        Map<String, String> root = parsed.root();
        Map<String, String> mai = parsed.mai();
        String key = mai.get("01");
        String txid = parsed.additional().get("05");

        return Optional.of(
                new PixCopiaEColaInfo(
                        mai.containsKey("25") ? BrCodeType.DYNAMIC : BrCodeType.STATIC,
                        root.get("01"),
                        key,
                        key == null ? null : keyType(key),
                        mai.get("25"),
                        mai.get("02"),
                        mai.get("03"),
                        root.get("52"),
                        root.get("53"),
                        root.get("54"),
                        root.get("58"),
                        root.get("59"),
                        root.get("60"),
                        root.get("61"),
                        "***".equals(txid) ? null : txid,
                        root.get("63")));
    }

    @Override
    public PixCopiaECola denyList(Iterable<String> values) {
        super.denyList(values);
        return this;
    }

    @Override
    public PixCopiaECola denyList(String... values) {
        super.denyList(values);
        return this;
    }

    @Override
    public PixCopiaECola allowList(Iterable<String> values) {
        super.allowList(values);
        return this;
    }

    @Override
    public PixCopiaECola allowList(String... values) {
        super.allowList(values);
        return this;
    }

    @Override
    protected String documentName() {
        return "pix-copia-e-cola";
    }

    /**
     * Removes the surrounding characters that PHP's trim() removes, nothing else. The BR Code is
     * text: the value is kept as typed, so that every language trims the same way.
     */
    @Override
    protected String sanitize(String value) {
        int start = 0;
        int end = value.length();
        while (start < end && TRIMMED.indexOf(value.charAt(start)) >= 0) {
            start++;
        }
        while (end > start && TRIMMED.indexOf(value.charAt(end - 1)) >= 0) {
            end--;
        }
        return value.substring(start, end);
    }

    @Override
    protected Optional<ReasonCode> doValidate() {
        String value = strip();
        Parsed parsed = structure(value);
        if (parsed == null) {
            return Optional.of(ReasonCode.INVALID_FORMAT);
        }
        Map<String, String> root = parsed.root();
        Map<String, String> mai = parsed.mai();
        Map<String, String> additional = parsed.additional();

        // The key (77), infoAdicional (72) and URL (77) limits of the manual need no check of
        // their own: they are what the 99-character template leaves next to the 14-character GUI.
        if (badLength(root, ROOT_FIXED, ROOT_MAX)
                || badLength(mai, MAI_FIXED, Map.of())
                || badLength(additional, Map.of(), ADDITIONAL_MAX)) {
            return Optional.of(ReasonCode.WRONG_LENGTH);
        }

        // An absent URL reads as "" (a present one has at least 1 character), an absent fss as ""
        // and an absent txid as "***" (no id), so that each check below reads one value.
        String key = mai.get("01");
        String url = mai.getOrDefault("25", "");
        String amount = root.get("54");
        String initiation = root.getOrDefault("01", "11");
        if (!"01".equals(root.get("00"))
                || !("11".equals(initiation) || "12".equals(initiation))
                || NON_DIGIT.matcher(root.get("52")).find()
                || !"986".equals(root.get("53"))
                || (amount != null
                        && !(AMOUNT.matcher(amount).matches() && NONZERO.matcher(amount).find()))
                || !"BR".equals(root.get("58"))
                || NON_HEX.matcher(root.get("63")).find()
                || (key == null && url.isEmpty())
                || URL_PROTOCOL.matcher(url).lookingAt()
                || NON_DIGIT.matcher(mai.getOrDefault("03", "")).find()
                || !TXID.matcher(additional.getOrDefault("05", "***")).matches()) {
            return Optional.of(ReasonCode.INVALID_FORMAT);
        }
        if (key != null) {
            ValidationResult result = Pix.validate(key);
            if (!result.valid()) {
                return Optional.of(result.reason());
            }
            if (!result.normalized().equals(key)) {
                return Optional.of(ReasonCode.INVALID_FORMAT);
            }
        }

        String crc = root.get("63");
        return crc16(value.substring(0, value.length() - 4)).equals(crc.toUpperCase(Locale.ROOT))
                ? Optional.empty()
                : Optional.of(ReasonCode.BAD_CHECK_DIGIT);
    }

    /** Whether the code is static or dynamic, and the type of its PIX key. */
    @Override
    protected DocumentMeta extractMeta(String normalized) {
        PixCopiaEColaInfo info = parse().orElseThrow();
        return DocumentMeta.builder()
                .type(info.type().code())
                .keyType(info.keyType() == null ? null : info.keyType().code())
                .build();
    }

    /** The parsed objects of a well-formed BR Code. */
    private record Parsed(
            Map<String, String> root, Map<String, String> mai, Map<String, String> additional) {}

    /** One data object: its two-digit ID and its value. */
    private record DataObject(String id, String value) {}

    /**
     * Splits the code into its objects and finds the PIX template. {@code null} when the text is
     * not Unicode, does not split into objects, repeats a root object, does not start with 00 or
     * end with 63, lacks a mandatory object, has a template that does not split, or has no PIX
     * template.
     */
    private static Parsed structure(String value) {
        // A lone surrogate is a Java string that is not Unicode text (invalid UTF-8 in PHP).
        if (hasLoneSurrogate(value)) {
            return null;
        }
        List<DataObject> objects = parseTlv(value);
        if (objects == null || objects.isEmpty()) {
            return null;
        }
        Map<String, String> root = toMap(objects);
        if (root.size() != objects.size()
                || !"00".equals(objects.get(0).id())
                || !"63".equals(objects.get(objects.size() - 1).id())
                || !root.keySet().containsAll(MANDATORY)) {
            return null;
        }
        List<DataObject> additional = parseTlv(root.get("62"));
        Map<String, String> mai = null;
        for (DataObject object : objects) {
            int id = Integer.parseInt(object.id());
            if (id >= 26 && id <= 51) {
                List<DataObject> template = parseTlv(object.value());
                if (template == null) {
                    return null;
                }
                Map<String, String> sub = toMap(template);
                if (mai == null && GUI_ANY_CASE.matcher(sub.getOrDefault("00", "")).matches()) {
                    mai = sub;
                }
            }
        }
        if (additional == null || mai == null) {
            return null;
        }
        return new Parsed(root, mai, toMap(additional));
    }

    /**
     * Splits {@code value} into ID, length and value objects (EMV TLV): a two-digit ID, a two-digit
     * length from 01 to 99 counted in characters, then the value. {@code null} when it does not
     * split.
     */
    private static List<DataObject> parseTlv(String value) {
        int[] chars = value.codePoints().toArray();
        List<DataObject> objects = new ArrayList<>();
        int i = 0;
        while (i < chars.length) {
            // The ID and the length (4 digits), then at least 1 character of value.
            if (i + 5 > chars.length) {
                return null;
            }
            String head = new String(chars, i, 4);
            if (!HEAD.matcher(head).matches()) {
                return null;
            }
            int length = Integer.parseInt(head.substring(2));
            if (length == 0 || i + 4 + length > chars.length) {
                return null;
            }
            objects.add(new DataObject(head.substring(0, 2), new String(chars, i + 4, length)));
            i += 4 + length;
        }
        return objects;
    }

    /** The objects by ID; a repeated ID keeps its last value, as a JavaScript Map does. */
    private static Map<String, String> toMap(List<DataObject> objects) {
        Map<String, String> map = new LinkedHashMap<>();
        for (DataObject object : objects) {
            map.put(object.id(), object.value());
        }
        return map;
    }

    /**
     * True when an object present in {@code objects} breaks its length in {@code fixed} or {@code
     * max}.
     */
    private static boolean badLength(
            Map<String, String> objects, Map<String, Integer> fixed, Map<String, Integer> max) {
        for (Map.Entry<String, String> entry : objects.entrySet()) {
            int length = charLength(entry.getValue());
            Integer exact = fixed.get(entry.getKey());
            Integer most = max.get(entry.getKey());
            if ((exact != null && length != exact) || (most != null && length > most)) {
                return true;
            }
        }
        return false;
    }

    /** Number of characters (Unicode code points) of {@code value}. */
    private static int charLength(String value) {
        return value.codePointCount(0, value.length());
    }

    /** True when {@code value} holds a surrogate that is not part of a pair. */
    private static boolean hasLoneSurrogate(String value) {
        return value.codePoints()
                .anyMatch(c -> c >= Character.MIN_SURROGATE && c <= Character.MAX_SURROGATE);
    }

    /** One data object written as ID, two-digit length and value. */
    private static String tlv(String id, String value) {
        int length = charLength(value);
        if (length < 1 || length > 99) {
            throw new IllegalArgumentException("Field " + id + " must have 1 to 99 characters");
        }
        return id + twoDigits(length) + value;
    }

    /** {@code value} (0 to 99) with two digits. */
    private static String twoDigits(long value) {
        return value < 10 ? "0" + value : String.valueOf(value);
    }

    /**
     * CRC16-CCITT-FALSE (polynomial 0x1021, initial value 0xFFFF) over the UTF-8 bytes of {@code
     * text}, as 4 upper-case hexadecimal digits.
     */
    private static String crc16(String text) {
        int crc = 0xFFFF;
        for (byte b : text.getBytes(StandardCharsets.UTF_8)) {
            crc ^= (b & 0xFF) << 8;
            for (int bit = 0; bit < 8; bit++) {
                crc = (crc & 0x8000) != 0 ? ((crc << 1) ^ 0x1021) & 0xFFFF : (crc << 1) & 0xFFFF;
            }
        }
        return String.format(Locale.ROOT, "%04X", crc);
    }

    /** The type of a valid PIX key. */
    private static PixKeyType keyType(String key) {
        return PixKeyType.valueOf(Pix.validate(key).meta().keyType().toUpperCase(Locale.ROOT));
    }
}
