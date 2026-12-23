package io.github.capibr.extenso;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Numbers, amounts in reais and ordinals written out in Brazilian Portuguese.
 *
 * <p>{@link #numero(long)} writes a whole number from zero to 999 quatrilhões (10^18 - 1), negative
 * ones with "menos"; {@link #moeda(long)} an amount of money in reais; {@link #ordinal(long)} an
 * ordinal from 1 (primeiro) to 1.999 (milésimo nonagésimo nono). Between the thousands and the
 * hundreds "e" is used only before a whole hundred or a number below one hundred ("mil e cem", "mil
 * duzentos e um"), as the grammars consulted write it.
 */
public final class Extenso {
    /** Up to 999 quatrilhões (18 digits). */
    private static final int MAX_DIGITS = 18;

    /** Up to 1.999 (milésimo nonagésimo nono): above it the sources consulted give no rule. */
    private static final int MAX_ORDINAL = 1999;

    /** Words of 1 to 19 (Brazilian spelling); zero is written by cardinal() alone. */
    private static final List<String> UNITS =
            List.of(
                    "",
                    "um",
                    "dois",
                    "três",
                    "quatro",
                    "cinco",
                    "seis",
                    "sete",
                    "oito",
                    "nove",
                    "dez",
                    "onze",
                    "doze",
                    "treze",
                    "catorze",
                    "quinze",
                    "dezesseis",
                    "dezessete",
                    "dezoito",
                    "dezenove");

    private static final List<String> TENS =
            List.of(
                    "",
                    "",
                    "vinte",
                    "trinta",
                    "quarenta",
                    "cinquenta",
                    "sessenta",
                    "setenta",
                    "oitenta",
                    "noventa");

    private static final List<String> HUNDREDS =
            List.of(
                    "",
                    "cento",
                    "duzentos",
                    "trezentos",
                    "quatrocentos",
                    "quinhentos",
                    "seiscentos",
                    "setecentos",
                    "oitocentos",
                    "novecentos");

    /** Singular and plural of each class above the thousands: 10^6, 10^9, 10^12 and 10^15. */
    private static final List<List<String>> CLASSES =
            List.of(
                    List.of("milhão", "milhões"),
                    List.of("bilhão", "bilhões"),
                    List.of("trilhão", "trilhões"),
                    List.of("quatrilhão", "quatrilhões"));

    private static final List<String> ORDINAL_UNITS =
            List.of(
                    "",
                    "primeiro",
                    "segundo",
                    "terceiro",
                    "quarto",
                    "quinto",
                    "sexto",
                    "sétimo",
                    "oitavo",
                    "nono");

    private static final List<String> ORDINAL_TENS =
            List.of(
                    "",
                    "décimo",
                    "vigésimo",
                    "trigésimo",
                    "quadragésimo",
                    "quinquagésimo",
                    "sexagésimo",
                    "septuagésimo",
                    "octogésimo",
                    "nonagésimo");

    private static final List<String> ORDINAL_HUNDREDS =
            List.of(
                    "",
                    "centésimo",
                    "ducentésimo",
                    "tricentésimo",
                    "quadringentésimo",
                    "quingentésimo",
                    "sexcentésimo",
                    "septingentésimo",
                    "octingentésimo",
                    "noningentésimo");

    /** A whole number: an optional minus sign and ASCII digits. */
    private static final Pattern WHOLE = Pattern.compile("(-?)([0-9]+)");

    /** An amount in reais: a whole number, then up to two decimals after a dot or a comma. */
    private static final Pattern MONEY = Pattern.compile("(-?)([0-9]+)(?:[.,]([0-9]{1,2}))?");

    /** Leading zeros, but not the last digit. */
    private static final Pattern LEADING_ZEROS = Pattern.compile("^0+(?=[0-9])");

    private Extenso() {}

    /** A whole number as its sign and its decimal digits, without leading zeros. */
    private record Whole(boolean negative, String digits) {}

    /**
     * {@code value} written out, from zero to 999 quatrilhões, negative ones with "menos".
     *
     * @param value the number
     * @return the words, e.g. "mil duzentos e trinta e quatro"
     * @throws IllegalArgumentException when {@code value} has more than 18 digits
     */
    public static String numero(long value) {
        return numero(value, NumeroOptions.defaults());
    }

    /**
     * {@code value} written out, with the feminine forms or "quatorze" when asked.
     *
     * @param value the number
     * @param options feminine forms and the spelling of 14
     * @return the words
     * @throws IllegalArgumentException when {@code value} has more than 18 digits
     */
    public static String numero(long value, NumeroOptions options) {
        return numero(Long.toString(value), options);
    }

    /**
     * {@code value} written out, from zero to 999 quatrilhões.
     *
     * @param value the number
     * @return the words
     * @throws IllegalArgumentException when {@code value} is {@code null} or has more than 18
     *     digits
     */
    public static String numero(BigInteger value) {
        return numero(value, NumeroOptions.defaults());
    }

    /**
     * {@code value} written out, with the feminine forms or "quatorze" when asked.
     *
     * @param value the number
     * @param options feminine forms and the spelling of 14
     * @return the words
     * @throws IllegalArgumentException when {@code value} is {@code null} or has more than 18
     *     digits
     */
    public static String numero(BigInteger value, NumeroOptions options) {
        return numero(text(value), options);
    }

    /**
     * {@code value}, a string of ASCII digits with an optional leading minus sign, written out.
     *
     * @param value the number, e.g. {@code "-15"}
     * @return the words
     * @throws IllegalArgumentException when {@code value} is not such a string or has more than 18
     *     digits
     */
    public static String numero(String value) {
        return numero(value, NumeroOptions.defaults());
    }

    /**
     * {@code value}, a string of ASCII digits with an optional leading minus sign, written out with
     * the feminine forms or "quatorze" when asked.
     *
     * @param value the number, e.g. {@code "-15"}
     * @param options feminine forms and the spelling of 14
     * @return the words
     * @throws IllegalArgumentException when {@code value} is not such a string or has more than 18
     *     digits
     */
    public static String numero(String value, NumeroOptions options) {
        Whole whole = readWhole(value);
        if (whole.digits().length() > MAX_DIGITS) {
            throw new IllegalArgumentException("Up to 999 quatrilhões (18 digits).");
        }
        String words = cardinal(whole.digits(), options.feminino(), options.quatorze());
        return whole.negative() ? "menos " + words : words;
    }

    /**
     * An amount of {@code value} centavos written out in reais: {@code moeda(150)} is "um real e
     * cinquenta centavos".
     *
     * @param value the amount in centavos
     * @return the words
     */
    public static String moeda(long value) {
        return moeda(value, MoedaOptions.defaults());
    }

    /**
     * An amount of {@code value} centavos written out in reais, with "quatorze" when asked.
     *
     * @param value the amount in centavos
     * @param options the spelling of 14
     * @return the words
     */
    public static String moeda(long value, MoedaOptions options) {
        return money(readWhole(Long.toString(value)), options);
    }

    /**
     * An amount of {@code value} centavos written out in reais, up to 999 quatrilhões de reais.
     *
     * @param value the amount in centavos
     * @return the words
     * @throws IllegalArgumentException when {@code value} is {@code null} or the reais have more
     *     than 18 digits
     */
    public static String moeda(BigInteger value) {
        return moeda(value, MoedaOptions.defaults());
    }

    /**
     * An amount of {@code value} centavos written out in reais, with "quatorze" when asked.
     *
     * @param value the amount in centavos
     * @param options the spelling of 14
     * @return the words
     * @throws IllegalArgumentException when {@code value} is {@code null} or the reais have more
     *     than 18 digits
     */
    public static String moeda(BigInteger value, MoedaOptions options) {
        return money(readWhole(text(value)), options);
    }

    /**
     * An amount in reais, a string with up to two decimal places after a dot or a comma ({@code
     * "1.50"}, {@code "1,5"}), written out.
     *
     * @param value the amount in reais
     * @return the words
     * @throws IllegalArgumentException when {@code value} is not such a string or the reais have
     *     more than 18 digits
     */
    public static String moeda(String value) {
        return moeda(value, MoedaOptions.defaults());
    }

    /**
     * An amount in reais, a string with up to two decimal places after a dot or a comma, written
     * out with "quatorze" when asked.
     *
     * @param value the amount in reais
     * @param options the spelling of 14
     * @return the words
     * @throws IllegalArgumentException when {@code value} is not such a string or the reais have
     *     more than 18 digits
     */
    public static String moeda(String value, MoedaOptions options) {
        Matcher match = value == null ? null : MONEY.matcher(value);
        if (match == null || !match.matches()) {
            throw new IllegalArgumentException(
                    "Expected an amount like 1234.56 or 1234,56, got \"" + value + "\".");
        }
        String cents = match.group(3) == null ? "" : match.group(3);
        return money(
                whole("-".equals(match.group(1)), match.group(2) + (cents + "00").substring(0, 2)),
                options);
    }

    /**
     * An ordinal number written out, from 1 (primeiro) to 1.999 (milésimo nonagésimo nono).
     *
     * @param value the number, 1 to 1999
     * @return the words
     * @throws IllegalArgumentException when {@code value} is out of 1 to 1999
     */
    public static String ordinal(long value) {
        return ordinal(value, OrdinalOptions.defaults());
    }

    /**
     * An ordinal number written out, with the feminine forms when asked.
     *
     * @param value the number, 1 to 1999
     * @param options feminine forms
     * @return the words
     * @throws IllegalArgumentException when {@code value} is out of 1 to 1999
     */
    public static String ordinal(long value, OrdinalOptions options) {
        return ordinal(Long.toString(value), options);
    }

    /**
     * An ordinal number, a string of ASCII digits, written out.
     *
     * @param value the number, 1 to 1999
     * @return the words
     * @throws IllegalArgumentException when {@code value} is not a string of digits from 1 to 1999
     */
    public static String ordinal(String value) {
        return ordinal(value, OrdinalOptions.defaults());
    }

    /**
     * An ordinal number, a string of ASCII digits, written out with the feminine forms when asked.
     *
     * @param value the number, 1 to 1999
     * @param options feminine forms
     * @return the words
     * @throws IllegalArgumentException when {@code value} is not a string of digits from 1 to 1999
     */
    public static String ordinal(String value, OrdinalOptions options) {
        Whole whole = readWhole(value);
        String digits = whole.digits();
        int n = digits.length() > 4 ? 0 : Integer.parseInt(digits);
        if (whole.negative() || n < 1 || n > MAX_ORDINAL) {
            throw new IllegalArgumentException("An ordinal goes from 1 to " + MAX_ORDINAL + ".");
        }
        List<String> words = new ArrayList<>();
        if (n >= 1000) {
            words.add("milésimo");
        }
        for (String word :
                List.of(
                        ORDINAL_HUNDREDS.get(n / 100 % 10),
                        ORDINAL_TENS.get(n / 10 % 10),
                        ORDINAL_UNITS.get(n % 10))) {
            if (!word.isEmpty()) {
                words.add(word);
            }
        }
        // Every ordinal word ends in "o"; the feminine ends in "a".
        if (options.feminino()) {
            words.replaceAll(word -> word.substring(0, word.length() - 1) + "a");
        }
        return String.join(" ", words);
    }

    private static String money(Whole amount, MoedaOptions options) {
        String padded = "00" + amount.digits();
        // digits has no leading zeros, so neither has reais once the padding is gone.
        String reais =
                LEADING_ZEROS.matcher(padded.substring(0, padded.length() - 2)).replaceFirst("");
        if (reais.length() > MAX_DIGITS) {
            throw new IllegalArgumentException("Up to 999 quatrilhões de reais (18 digits).");
        }
        int centavos = Integer.parseInt(padded.substring(padded.length() - 2));
        boolean quatorze = options.quatorze();
        List<String> parts = new ArrayList<>();
        if (!reais.equals("0")) {
            // A round million, billion... is a noun: "um milhão de reais". reais has no leading
            // zeros, so ending in six zeros means a whole number of millions.
            String unit =
                    reais.equals("1") ? "real" : reais.endsWith("000000") ? "de reais" : "reais";
            parts.add(cardinal(reais, false, quatorze) + " " + unit);
        }
        if (centavos != 0) {
            parts.add(
                    cardinal(Integer.toString(centavos), false, quatorze)
                            + (centavos == 1 ? " centavo" : " centavos"));
        }
        String words = parts.isEmpty() ? "zero reais" : String.join(" e ", parts);
        return amount.negative() ? "menos " + words : words;
    }

    private static String cardinal(String digits, boolean feminino, boolean quatorze) {
        if (digits.equals("0")) {
            return "zero";
        }
        // Six classes of three digits, from the quatrilhões down to the units.
        String padded = "0".repeat(MAX_DIGITS - digits.length()) + digits;
        StringBuilder words = new StringBuilder();
        for (int i = 0; i < MAX_DIGITS; i += 3) {
            String text = padded.substring(i, i + 3);
            int group = Integer.parseInt(text);
            if (group == 0) {
                continue;
            }
            // 0 for the units, 1 for the thousands, 2 for the millions...
            int scale = (MAX_DIGITS - 3 - i) / 3;
            String part;
            if (scale == 0) {
                part = upToThousand(group, feminino, quatorze);
            } else if (scale == 1) {
                part = group == 1 ? "mil" : upToThousand(group, feminino, quatorze) + " mil";
            } else {
                List<String> names = CLASSES.get(scale - 2);
                part = upToThousand(group, false, quatorze) + " " + names.get(group == 1 ? 0 : 1);
            }
            // "e" before a class that is below one hundred or a round hundred (its hundreds digit
            // or its last two digits are zero): "mil e cem", "mil e cinquenta", "um milhão e
            // duzentos mil"; none otherwise: "mil duzentos e um".
            if (words.length() > 0) {
                words.append(text.charAt(0) == '0' || text.endsWith("00") ? " e " : " ");
            }
            words.append(part);
        }
        return words.toString();
    }

    /** 1 to 999. */
    private static String upToThousand(int n, boolean feminino, boolean quatorze) {
        if (n == 100) {
            return "cem";
        }
        int hundreds = n / 100;
        int rest = n % 100;
        List<String> words = new ArrayList<>();
        if (hundreds > 0) {
            String word = HUNDREDS.get(hundreds);
            // duzentos -> duzentas; cento does not change.
            words.add(
                    feminino && hundreds > 1 ? word.substring(0, word.length() - 2) + "as" : word);
        }
        if (rest > 0) {
            words.add(belowHundred(rest, feminino, quatorze));
        }
        return String.join(" e ", words);
    }

    /** 1 to 99. */
    private static String belowHundred(int n, boolean feminino, boolean quatorze) {
        if (n < 20) {
            return unit(n, feminino, quatorze);
        }
        String tens = TENS.get(n / 10);
        int units = n % 10;
        return units == 0 ? tens : tens + " e " + unit(units, feminino, quatorze);
    }

    private static String unit(int n, boolean feminino, boolean quatorze) {
        if (feminino && n == 1) {
            return "uma";
        }
        if (feminino && n == 2) {
            return "duas";
        }
        if (quatorze && n == 14) {
            return "quatorze";
        }
        return UNITS.get(n);
    }

    private static String text(BigInteger value) {
        if (value == null) {
            throw new IllegalArgumentException("Expected a number or a string of digits.");
        }
        return value.toString();
    }

    private static Whole readWhole(String text) {
        Matcher match = text == null ? null : WHOLE.matcher(text);
        if (match == null || !match.matches()) {
            throw new IllegalArgumentException("Expected an integer, got \"" + text + "\".");
        }
        return whole("-".equals(match.group(1)), match.group(2));
    }

    private static Whole whole(boolean negative, String raw) {
        String digits = LEADING_ZEROS.matcher(raw).replaceFirst("");
        return new Whole(negative && !digits.equals("0"), digits);
    }
}
