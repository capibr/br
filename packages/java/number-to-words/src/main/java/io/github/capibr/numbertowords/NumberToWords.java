package io.github.capibr.numbertowords;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Números, valores em reais e ordinais escritos por extenso em português do Brasil.
 *
 * <p>{@link #cardinal(long)} escreve um número inteiro de zero a 999 quatrilhões (10^18 - 1), os
 * negativos com "menos"; {@link #currency(long)}, um valor em reais; {@link #ordinal(long)}, um
 * ordinal de 1 (primeiro) a 1.999 (milésimo nonagésimo nono). Entre o milhar e as centenas, o "e"
 * só é usado antes de uma centena redonda ou de um número abaixo de cem ("mil e cem", "mil duzentos
 * e um"), como as gramáticas consultadas escrevem.
 */
public final class NumberToWords {
    /** Até 999 quatrilhões (18 dígitos). */
    private static final int MAX_DIGITS = 18;

    /** Até 1.999 (milésimo nonagésimo nono): acima disso as fontes consultadas não dão regra. */
    private static final int MAX_ORDINAL = 1999;

    /** Palavras de 1 a 19 (grafia brasileira); o zero é escrito só por spellCardinal(). */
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

    /** Singular e plural de cada classe acima do milhar: 10^6, 10^9, 10^12 e 10^15. */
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

    /** Um número inteiro: um sinal de menos opcional e dígitos ASCII. */
    private static final Pattern WHOLE = Pattern.compile("(-?)([0-9]+)");

    /**
     * Um valor em reais: um número inteiro e depois até duas casas decimais após um ponto ou uma
     * vírgula.
     */
    private static final Pattern MONEY = Pattern.compile("(-?)([0-9]+)(?:[.,]([0-9]{1,2}))?");

    /** Zeros à esquerda, menos o último dígito. */
    private static final Pattern LEADING_ZEROS = Pattern.compile("^0+(?=[0-9])");

    private NumberToWords() {}

    /** Um número inteiro como o seu sinal e os seus dígitos decimais, sem zeros à esquerda. */
    private record Whole(boolean negative, String digits) {}

    /**
     * {@code value} por extenso, de zero a 999 quatrilhões, os negativos com "menos".
     *
     * @param value o número
     * @return as palavras, por exemplo "mil duzentos e trinta e quatro"
     * @throws IllegalArgumentException quando {@code value} tem mais de 18 dígitos
     */
    public static String cardinal(long value) {
        return cardinal(value, CardinalOptions.defaults());
    }

    /**
     * {@code value} por extenso, com as formas femininas ou "quatorze" quando pedido.
     *
     * @param value o número
     * @param options formas femininas e a grafia de 14
     * @return as palavras
     * @throws IllegalArgumentException quando {@code value} tem mais de 18 dígitos
     */
    public static String cardinal(long value, CardinalOptions options) {
        return cardinal(Long.toString(value), options);
    }

    /**
     * {@code value} por extenso, de zero a 999 quatrilhões.
     *
     * @param value o número
     * @return as palavras
     * @throws IllegalArgumentException quando {@code value} é {@code null} ou tem mais de 18
     *     dígitos
     */
    public static String cardinal(BigInteger value) {
        return cardinal(value, CardinalOptions.defaults());
    }

    /**
     * {@code value} por extenso, com as formas femininas ou "quatorze" quando pedido.
     *
     * @param value o número
     * @param options formas femininas e a grafia de 14
     * @return as palavras
     * @throws IllegalArgumentException quando {@code value} é {@code null} ou tem mais de 18
     *     dígitos
     */
    public static String cardinal(BigInteger value, CardinalOptions options) {
        return cardinal(text(value), options);
    }

    /**
     * {@code value}, uma string de dígitos ASCII com um sinal de menos opcional na frente, por
     * extenso.
     *
     * @param value o número, por exemplo {@code "-15"}
     * @return as palavras
     * @throws IllegalArgumentException quando {@code value} não é uma string assim ou tem mais de
     *     18 dígitos
     */
    public static String cardinal(String value) {
        return cardinal(value, CardinalOptions.defaults());
    }

    /**
     * {@code value}, uma string de dígitos ASCII com um sinal de menos opcional na frente, por
     * extenso, com as formas femininas ou "quatorze" quando pedido.
     *
     * @param value o número, por exemplo {@code "-15"}
     * @param options formas femininas e a grafia de 14
     * @return as palavras
     * @throws IllegalArgumentException quando {@code value} não é uma string assim ou tem mais de
     *     18 dígitos
     */
    public static String cardinal(String value, CardinalOptions options) {
        Whole whole = readWhole(value);
        if (whole.digits().length() > MAX_DIGITS) {
            throw new IllegalArgumentException("Up to 999 quatrilhões (18 digits).");
        }
        String words =
                spellCardinal(whole.digits(), options.feminine(), options.alternateFourteen());
        return whole.negative() ? "menos " + words : words;
    }

    /**
     * Um valor de {@code value} centavos por extenso em reais: {@code currency(150)} é "um real e
     * cinquenta centavos".
     *
     * @param value o valor em centavos
     * @return as palavras
     */
    public static String currency(long value) {
        return currency(value, CurrencyOptions.defaults());
    }

    /**
     * Um valor de {@code value} centavos por extenso em reais, com "quatorze" quando pedido.
     *
     * @param value o valor em centavos
     * @param options a grafia de 14
     * @return as palavras
     */
    public static String currency(long value, CurrencyOptions options) {
        return money(readWhole(Long.toString(value)), options);
    }

    /**
     * Um valor de {@code value} centavos por extenso em reais, até 999 quatrilhões de reais.
     *
     * @param value o valor em centavos
     * @return as palavras
     * @throws IllegalArgumentException quando {@code value} é {@code null} ou os reais têm mais de
     *     18 dígitos
     */
    public static String currency(BigInteger value) {
        return currency(value, CurrencyOptions.defaults());
    }

    /**
     * Um valor de {@code value} centavos por extenso em reais, com "quatorze" quando pedido.
     *
     * @param value o valor em centavos
     * @param options a grafia de 14
     * @return as palavras
     * @throws IllegalArgumentException quando {@code value} é {@code null} ou os reais têm mais de
     *     18 dígitos
     */
    public static String currency(BigInteger value, CurrencyOptions options) {
        return money(readWhole(text(value)), options);
    }

    /**
     * Um valor em reais, uma string com até duas casas decimais após um ponto ou uma vírgula
     * ({@code "1.50"}, {@code "1,5"}), por extenso.
     *
     * @param value o valor em reais
     * @return as palavras
     * @throws IllegalArgumentException quando {@code value} não é uma string assim ou os reais têm
     *     mais de 18 dígitos
     */
    public static String currency(String value) {
        return currency(value, CurrencyOptions.defaults());
    }

    /**
     * Um valor em reais, uma string com até duas casas decimais após um ponto ou uma vírgula, por
     * extenso, com "quatorze" quando pedido.
     *
     * @param value o valor em reais
     * @param options a grafia de 14
     * @return as palavras
     * @throws IllegalArgumentException quando {@code value} não é uma string assim ou os reais têm
     *     mais de 18 dígitos
     */
    public static String currency(String value, CurrencyOptions options) {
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
     * Um número ordinal por extenso, de 1 (primeiro) a 1.999 (milésimo nonagésimo nono).
     *
     * @param value o número, de 1 a 1999
     * @return as palavras
     * @throws IllegalArgumentException quando {@code value} está fora de 1 a 1999
     */
    public static String ordinal(long value) {
        return ordinal(value, OrdinalOptions.defaults());
    }

    /**
     * Um número ordinal por extenso, com as formas femininas quando pedido.
     *
     * @param value o número, de 1 a 1999
     * @param options formas femininas
     * @return as palavras
     * @throws IllegalArgumentException quando {@code value} está fora de 1 a 1999
     */
    public static String ordinal(long value, OrdinalOptions options) {
        return ordinal(Long.toString(value), options);
    }

    /**
     * Um número ordinal, uma string de dígitos ASCII, por extenso.
     *
     * @param value o número, de 1 a 1999
     * @return as palavras
     * @throws IllegalArgumentException quando {@code value} não é uma string de dígitos de 1 a 1999
     */
    public static String ordinal(String value) {
        return ordinal(value, OrdinalOptions.defaults());
    }

    /**
     * Um número ordinal, uma string de dígitos ASCII, por extenso, com as formas femininas quando
     * pedido.
     *
     * @param value o número, de 1 a 1999
     * @param options formas femininas
     * @return as palavras
     * @throws IllegalArgumentException quando {@code value} não é uma string de dígitos de 1 a 1999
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
        // Toda palavra ordinal termina em "o"; o feminino termina em "a".
        if (options.feminine()) {
            words.replaceAll(word -> word.substring(0, word.length() - 1) + "a");
        }
        return String.join(" ", words);
    }

    private static String money(Whole amount, CurrencyOptions options) {
        String padded = "00" + amount.digits();
        // digits não tem zeros à esquerda, então reais também não tem depois que o preenchimento
        // sai.
        String reais =
                LEADING_ZEROS.matcher(padded.substring(0, padded.length() - 2)).replaceFirst("");
        if (reais.length() > MAX_DIGITS) {
            throw new IllegalArgumentException("Up to 999 quatrilhões de reais (18 digits).");
        }
        int cents = Integer.parseInt(padded.substring(padded.length() - 2));
        boolean alternateFourteen = options.alternateFourteen();
        List<String> parts = new ArrayList<>();
        if (!reais.equals("0")) {
            // Um milhão, bilhão... redondo é substantivo: "um milhão de reais". reais não tem zeros
            // à esquerda, então terminar em seis zeros quer dizer um número inteiro de milhões.
            String unit =
                    reais.equals("1") ? "real" : reais.endsWith("000000") ? "de reais" : "reais";
            parts.add(spellCardinal(reais, false, alternateFourteen) + " " + unit);
        }
        if (cents != 0) {
            parts.add(
                    spellCardinal(Integer.toString(cents), false, alternateFourteen)
                            + (cents == 1 ? " centavo" : " centavos"));
        }
        String words = parts.isEmpty() ? "zero reais" : String.join(" e ", parts);
        return amount.negative() ? "menos " + words : words;
    }

    private static String spellCardinal(
            String digits, boolean feminine, boolean alternateFourteen) {
        if (digits.equals("0")) {
            return "zero";
        }
        // Seis classes de três dígitos, dos quatrilhões até as unidades.
        String padded = "0".repeat(MAX_DIGITS - digits.length()) + digits;
        StringBuilder words = new StringBuilder();
        for (int i = 0; i < MAX_DIGITS; i += 3) {
            String text = padded.substring(i, i + 3);
            int group = Integer.parseInt(text);
            if (group == 0) {
                continue;
            }
            // 0 para as unidades, 1 para o milhar, 2 para os milhões...
            int scale = (MAX_DIGITS - 3 - i) / 3;
            String part;
            if (scale == 0) {
                part = upToThousand(group, feminine, alternateFourteen);
            } else if (scale == 1) {
                part =
                        group == 1
                                ? "mil"
                                : upToThousand(group, feminine, alternateFourteen) + " mil";
            } else {
                List<String> names = CLASSES.get(scale - 2);
                part =
                        upToThousand(group, false, alternateFourteen)
                                + " "
                                + names.get(group == 1 ? 0 : 1);
            }
            // "e" antes de uma classe abaixo de cem ou de uma centena redonda (o dígito da centena
            // ou os dois últimos dígitos são zero): "mil e cem", "mil e cinquenta", "um milhão e
            // duzentos mil"; nos outros casos, nenhum: "mil duzentos e um".
            if (words.length() > 0) {
                words.append(text.charAt(0) == '0' || text.endsWith("00") ? " e " : " ");
            }
            words.append(part);
        }
        return words.toString();
    }

    /** De 1 a 999. */
    private static String upToThousand(int n, boolean feminine, boolean alternateFourteen) {
        if (n == 100) {
            return "cem";
        }
        int hundreds = n / 100;
        int rest = n % 100;
        List<String> words = new ArrayList<>();
        if (hundreds > 0) {
            String word = HUNDREDS.get(hundreds);
            // duzentos vira duzentas; cento não muda.
            words.add(
                    feminine && hundreds > 1 ? word.substring(0, word.length() - 2) + "as" : word);
        }
        if (rest > 0) {
            words.add(belowHundred(rest, feminine, alternateFourteen));
        }
        return String.join(" e ", words);
    }

    /** De 1 a 99. */
    private static String belowHundred(int n, boolean feminine, boolean alternateFourteen) {
        if (n < 20) {
            return unit(n, feminine, alternateFourteen);
        }
        String tens = TENS.get(n / 10);
        int units = n % 10;
        return units == 0 ? tens : tens + " e " + unit(units, feminine, alternateFourteen);
    }

    private static String unit(int n, boolean feminine, boolean alternateFourteen) {
        if (feminine && n == 1) {
            return "uma";
        }
        if (feminine && n == 2) {
            return "duas";
        }
        if (alternateFourteen && n == 14) {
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
