package io.github.capibr.pix;

import io.github.capibr.cnpj.Cnpj;
import io.github.capibr.core.AbstractValidatableDocument;
import io.github.capibr.core.DocumentMeta;
import io.github.capibr.core.RandomSource;
import io.github.capibr.core.ReasonCode;
import io.github.capibr.core.ValidationResult;
import io.github.capibr.cpf.Cpf;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Validates PIX keys (Banco Central DICT), a composite of the five key types.
 *
 * <p>CPF, CNPJ, e-mail, phone (E.164) and the random key (EVP, a UUID). Validation is format and
 * checksum only (CPF and CNPJ keys go through their own validators); it does not check whether the
 * key is registered in the DICT, which is an online lookup. The detected type is exposed as {@code
 * meta().keyType()}.
 */
public final class Pix extends AbstractValidatableDocument {
    /** Random key (EVP): a UUID in 8-4-4-4-12 hexadecimal groups, any version, any case. */
    private static final Pattern EVP =
            Pattern.compile(
                    "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");

    /** Phone key in E.164: '+', a non-zero leading digit, 3 to 15 digits in all. */
    private static final Pattern PHONE = Pattern.compile("\\+[1-9][0-9]{2,14}");

    /**
     * Pragmatic e-mail shape: something, '@', something, '.', something, with no '@' or ASCII
     * whitespace in the parts. The class is spelled out ({@code \s} matches Unicode spaces in some
     * languages and only ASCII ones in others), and the vertical tab is written {@code \x0B}: in a
     * Java pattern {@code \v} is the whole class of vertical whitespace.
     */
    private static final Pattern EMAIL =
            Pattern.compile(
                    "[^@\\t\\n\\x0B\\f\\r ]+@[^@\\t\\n\\x0B\\f\\r ]+\\.[^@\\t\\n\\x0B\\f\\r ]+");

    private static final Pattern CPF_DIGITS = Pattern.compile("[0-9]{11}");

    private static final Pattern CNPJ_DIGITS = Pattern.compile("[0-9]{14}");

    /** The DICT caps an e-mail key at 77 characters (counted in UTF-8 bytes). */
    private static final int EMAIL_MAX_LENGTH = 77;

    /** What PHP's trim() removes: space, tab, line feed, carriage return, NUL and vertical tab. */
    private static final String TRIMMED = " \t\n\r\0\u000B";

    /** The 67 area codes (DDD) Anatel assigns in Brazil, used by the phone generator. */
    private static final List<String> DDDS =
            List.of(
                    "11", "12", "13", "14", "15", "16", "17", "18", "19", "21", "22", "24", "27",
                    "28", "31", "32", "33", "34", "35", "37", "38", "41", "42", "43", "44", "45",
                    "46", "47", "48", "49", "51", "53", "54", "55", "61", "62", "63", "64", "65",
                    "66", "67", "68", "69", "71", "73", "74", "75", "77", "79", "81", "82", "83",
                    "84", "85", "86", "87", "88", "89", "91", "92", "93", "94", "95", "96", "97",
                    "98", "99");

    private static final String HEX = "0123456789abcdef";

    /**
     * Wraps a key to validate.
     *
     * @param value the key as typed; {@code null} is reported as {@code invalid_format}
     */
    public Pix(String value) {
        super(value);
    }

    /**
     * True when {@code value} is a valid PIX key of any of the five types.
     *
     * @param value the key as typed
     * @return whether it is valid
     */
    public static boolean isValid(String value) {
        return new Pix(value).isValid();
    }

    /**
     * Validates {@code value} and returns the rich result; {@code meta().keyType()} holds the key
     * type.
     *
     * @param value the key as typed
     * @return the result
     */
    public static ValidationResult validate(String value) {
        return new Pix(value).validate();
    }

    /**
     * PIX keys have no mask: returns the key without the surrounding whitespace.
     *
     * @param value the key as typed
     * @return the trimmed key
     */
    public static String format(String value) {
        return new Pix(value).format();
    }

    /**
     * Removes the surrounding whitespace; the key itself is kept as typed.
     *
     * @param value the key as typed
     * @return the trimmed key
     */
    public static String strip(String value) {
        return new Pix(value).strip();
    }

    /**
     * Generates a valid random key (EVP), in lower case.
     *
     * @return a version-4 UUID that passes {@link #validate(String)}
     */
    public static String generate() {
        return generate(PixKeyType.EVP);
    }

    /**
     * Generates a valid PIX key of the given type, for test data: none of them is registered in the
     * DICT. CPF and CNPJ keys are unmasked; the e-mail uses the reserved {@code example.com}
     * domain; the phone is a Brazilian mobile in E.164 ({@code +55}, a real area code and 9 digits
     * starting with 9).
     *
     * @param type the key type
     * @return a key that passes {@link #validate(String)} as that type
     * @throws IllegalArgumentException when {@code type} is {@code null}
     */
    public static String generate(PixKeyType type) {
        if (type == PixKeyType.CPF) {
            return Cpf.generate();
        }
        if (type == PixKeyType.CNPJ) {
            return Cnpj.generate();
        }
        if (type == PixKeyType.EMAIL) {
            return "pix" + RandomSource.randomDigits(8) + "@example.com";
        }
        if (type == PixKeyType.PHONE) {
            return "+55"
                    + DDDS.get(RandomSource.randomInt(0, DDDS.size() - 1))
                    + "9"
                    + RandomSource.randomDigits(8);
        }
        if (type == PixKeyType.EVP) {
            return randomUuid();
        }
        throw new IllegalArgumentException("Unknown PIX key type: null");
    }

    @Override
    public Pix denyList(Iterable<String> values) {
        super.denyList(values);
        return this;
    }

    @Override
    public Pix denyList(String... values) {
        super.denyList(values);
        return this;
    }

    @Override
    public Pix allowList(Iterable<String> values) {
        super.allowList(values);
        return this;
    }

    @Override
    public Pix allowList(String... values) {
        super.allowList(values);
        return this;
    }

    @Override
    protected String documentName() {
        return "pix";
    }

    /**
     * Removes the surrounding characters that PHP's trim() removes, nothing else. PIX keys are not
     * digit-only: the value is kept as typed, so that every language trims the same way.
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
        PixKeyType type = detectType(value);
        if (type == null) {
            return Optional.of(ReasonCode.INVALID_FORMAT);
        }
        boolean checksum =
                type == PixKeyType.CPF
                        ? Cpf.isValid(value)
                        : type != PixKeyType.CNPJ || Cnpj.isValid(value);
        return checksum ? Optional.empty() : Optional.of(ReasonCode.BAD_CHECK_DIGIT);
    }

    /** The detected key type. */
    @Override
    protected DocumentMeta extractMeta(String normalized) {
        return DocumentMeta.builder().keyType(detectType(normalized).code()).build();
    }

    /**
     * Classifies the key by its shape, or {@code null} when it fits none. Order matters: '+' and
     * '@' are unambiguous; a UUID is checked before the digit-only lengths of CPF (11) and CNPJ
     * (14).
     */
    private static PixKeyType detectType(String value) {
        if (value.startsWith("+")) {
            return PHONE.matcher(value).matches() ? PixKeyType.PHONE : null;
        }
        if (value.contains("@")) {
            // Counted in UTF-8 bytes, as PHP's strlen() and the TypeScript TextEncoder do (a lone
            // surrogate counts 3, as TextEncoder's U+FFFD).
            return utf8Length(value) <= EMAIL_MAX_LENGTH && EMAIL.matcher(value).matches()
                    ? PixKeyType.EMAIL
                    : null;
        }
        if (EVP.matcher(value).matches()) {
            return PixKeyType.EVP;
        }
        if (CPF_DIGITS.matcher(value).matches()) {
            return PixKeyType.CPF;
        }
        return CNPJ_DIGITS.matcher(value).matches() ? PixKeyType.CNPJ : null;
    }

    /** A random version-4 UUID in lower case (the variant is drawn first, as in TypeScript). */
    private static String randomUuid() {
        char variant = "89ab".charAt(RandomSource.randomInt(0, 3));
        return hex(8) + "-" + hex(4) + "-4" + hex(3) + "-" + variant + hex(3) + "-" + hex(12);
    }

    /** {@code count} random lower-case hexadecimal digits. */
    private static String hex(int count) {
        StringBuilder out = new StringBuilder(count);
        for (int i = 0; i < count; i++) {
            out.append(HEX.charAt(RandomSource.randomInt(0, 15)));
        }
        return out.toString();
    }

    /**
     * Length of {@code value} in UTF-8 bytes, with a lone surrogate counted as 3 (TextEncoder
     * writes U+FFFD for it; {@link String#getBytes} would write a 1-byte '?').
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
}
