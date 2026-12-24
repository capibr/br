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
 * Valida, converte e decodifica boletos brasileiros.
 *
 * <p>Bancário (cobrança bancária, Carta-Circular 2.926 do Banco Central): código de barras de 44
 * dígitos ou linha digitável de 47 dígitos, com o código da moeda 9 (real) ou 0 (outra moeda) na
 * posição 4, três dígitos verificadores de campo de módulo 10 e um dígito verificador geral de
 * módulo 11. Arrecadação (layout de arrecadação da FEBRABAN): código de barras de 44 dígitos
 * começando com 8 ou linha digitável de 48 dígitos, com dígitos verificadores de módulo 10 ou 11
 * escolhidos pelo identificador de valor.
 */
public final class Boleto extends AbstractValidatableDocument {
    /** Códigos de segmento da arrecadação na FEBRABAN (posição 2) e os seus nomes. */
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

    /** Os códigos de segmento que a FEBRABAN define (0 e 8 não são definidos). */
    private static final String SEGMENT_CODES = "12345679";

    /** Identificadores de valor (posição 3): 6 e 7 usam módulo 10; 8 e 9 usam módulo 11. */
    private static final String VALUE_IDENTIFIERS = "6789";

    /**
     * Primeiros dígitos que o gerador sorteia para um código de banco: qualquer um menos 8, que
     * marca a arrecadação.
     */
    private static final String BANK_FIRST_DIGITS = "012345679";

    /**
     * Os códigos de moeda (posição 4) do bancário na FEBRABAN: 9 é o real e 0 é outra moeda (com o
     * valor em outra moeda, ou sem valor). Os demais dígitos não são definidos.
     */
    private static final String BANK_CURRENCIES = "90";

    /** Dia 1000 do ciclo do fator de vencimento que começou em 2025-02-22. */
    private static final LocalDate FACTOR_BASE = LocalDate.of(2025, 2, 22);

    /** A linha digitável do bancário, dividida nos grupos da sua máscara. */
    private static final Pattern LINE_47 =
            Pattern.compile(
                    "([0-9]{5})([0-9]{5})([0-9]{5})([0-9]{6})([0-9]{5})([0-9]{6})([0-9])([0-9]{14})");

    /**
     * A linha digitável da arrecadação, dividida nos seus quatro campos e nos dígitos verificadores
     * deles.
     */
    private static final Pattern LINE_48 =
            Pattern.compile(
                    "([0-9]{11})([0-9])([0-9]{11})([0-9])([0-9]{11})([0-9])([0-9]{11})([0-9])");

    /**
     * Recebe um boleto a validar: código de barras (44 dígitos) ou linha digitável (47 ou 48), com
     * ou sem separadores.
     *
     * @param value o boleto como digitado; {@code null} é informado como {@code invalid_format}
     */
    public Boleto(String value) {
        super(value);
    }

    /**
     * Verdadeiro quando {@code value} é um boleto válido: código de barras (44 dígitos) ou linha
     * digitável (47 ou 48).
     *
     * @param value o boleto como digitado
     * @return se é válido
     */
    public static boolean isValid(String value) {
        return new Boleto(value).isValid();
    }

    /**
     * Valida {@code value} e devolve o resultado completo; {@code meta().type()} traz a família do
     * boleto ({@code "bank"} ou {@code "collection"}).
     *
     * @param value o boleto como digitado
     * @return o resultado
     */
    public static ValidationResult validate(String value) {
        return new Boleto(value).validate();
    }

    /**
     * Aplica a máscara da linha digitável (47 ou 48 dígitos); um código de barras, ou qualquer
     * outra coisa, é devolvido limpo.
     *
     * @param value o boleto como digitado
     * @return o valor formatado
     */
    public static String format(String value) {
        return new Boleto(value).format();
    }

    /**
     * Remove todo caractere que não seja dígito ASCII.
     *
     * @param value o boleto como digitado
     * @return os dígitos
     */
    public static String strip(String value) {
        return new Boleto(value).strip();
    }

    /**
     * Decodifica um boleto válido: tipo, código de barras, linha digitável, banco, vencimento,
     * valor e segmento.
     *
     * @param value o boleto como digitado
     * @return os campos decodificados, ou vazio quando o valor não é um boleto válido
     */
    public static Optional<BoletoInfo> parse(String value) {
        return new Boleto(value).parse();
    }

    /**
     * O código de barras de 44 dígitos de um boleto válido.
     *
     * @param value o boleto como digitado
     * @return o código de barras, ou vazio quando o valor não é um boleto válido
     */
    public static Optional<String> toBarcode(String value) {
        return new Boleto(value).toBarcode();
    }

    /**
     * A linha digitável (só dígitos) de um boleto válido.
     *
     * @param value o boleto como digitado
     * @return a linha digitável, ou vazio quando o valor não é um boleto válido
     */
    public static Optional<String> toDigitableLine(String value) {
        return new Boleto(value).toDigitableLine();
    }

    /**
     * Gera um boleto bancário válido e devolve a sua linha digitável (47 dígitos), sem máscara.
     *
     * @return uma linha digitável que passa em {@link #validate(String)}
     */
    public static String generate() {
        return generate(BoletoType.BANK, false);
    }

    /**
     * Gera um boleto válido do tipo {@code type} e devolve a sua linha digitável, sem máscara.
     *
     * @param type a família
     * @return uma linha digitável que passa em {@link #validate(String)}
     * @throws IllegalArgumentException quando {@code type} é {@code null}
     */
    public static String generate(BoletoType type) {
        return generate(type, false);
    }

    /**
     * Gera um boleto válido e devolve a sua linha digitável: 47 dígitos para {@code BANK}, 48 para
     * {@code COLLECTION}. Sorteia como as outras linguagens, então uma fonte com semente dá o mesmo
     * boleto.
     *
     * @param type a família
     * @param formatted se aplica a máscara da linha digitável
     * @return uma linha digitável que passa em {@link #validate(String)}
     * @throws IllegalArgumentException quando {@code type} é {@code null}
     */
    public static String generate(BoletoType type, boolean formatted) {
        String barcode;
        if (type == BoletoType.BANK) {
            String bank = String.valueOf(BANK_FIRST_DIGITS.charAt(randomIndex(BANK_FIRST_DIGITS)));
            String rest = RandomSource.randomDigits(3, bank) + "9";
            String tail = RandomSource.randomInt(1000, 9999) + RandomSource.randomDigits(35);
            barcode = rest + mod11Bank(rest + tail) + tail;
        } else if (type == BoletoType.COLLECTION) {
            String head =
                    "8"
                            + SEGMENT_CODES.charAt(randomIndex(SEGMENT_CODES))
                            + VALUE_IDENTIFIERS.charAt(randomIndex(VALUE_IDENTIFIERS));
            String tail = RandomSource.randomDigits(40);
            barcode = head + collectionCheckDigit(head + tail) + tail;
        } else {
            throw new IllegalArgumentException("Unknown boleto type: null");
        }
        String line = lineOf(barcode);
        return formatted ? format(line) : line;
    }

    /**
     * Decodifica o boleto: tipo, código de barras, linha digitável, banco, vencimento, valor e
     * segmento. As listas de permissão e de bloqueio não são consultadas: isto lê o próprio número.
     *
     * @return os campos decodificados, ou vazio quando o valor não é um boleto válido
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
                            BoletoType.COLLECTION,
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
                        BoletoType.BANK,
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
     * O código de barras de 44 dígitos.
     *
     * @return o código de barras, ou vazio quando o valor não é um boleto válido
     */
    public Optional<String> toBarcode() {
        return parse().map(BoletoInfo::barcode);
    }

    /**
     * A linha digitável, só dígitos.
     *
     * @return a linha digitável, ou vazio quando o valor não é um boleto válido
     */
    public Optional<String> toDigitableLine() {
        return parse().map(BoletoInfo::digitableLine);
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
        if (typeOf(value) == BoletoType.COLLECTION) {
            // Uma linha digitável de 47 dígitos é só do bancário, e um código de banco nunca usa o
            // 8 que identifica a arrecadação, então essa linha não pode virar código de barras.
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
        } else if (BANK_CURRENCIES.indexOf(value.charAt(3)) < 0) {
            // A posição 4 do código de barras (e da linha digitável) é o código da moeda.
            return Optional.of(ReasonCode.INVALID_FORMAT);
        } else if (length == 47) {
            if (fieldFails(value, 0, 9) || fieldFails(value, 10, 20) || fieldFails(value, 21, 31)) {
                return Optional.of(ReasonCode.BAD_CHECK_DIGIT);
            }
        }

        return generalCheckDigitOk(barcodeOf(value))
                ? Optional.empty()
                : Optional.of(ReasonCode.BAD_CHECK_DIGIT);
    }

    /** A família do boleto. */
    @Override
    protected DocumentMeta extractMeta(String normalized) {
        return DocumentMeta.builder().type(typeOf(normalized).code()).build();
    }

    /**
     * Máscaras da linha digitável: {@code 00000.00000 00000.000000 00000.000000 0 00000000000000}
     * (bancário, 47 dígitos) e {@code 00000000000-0 00000000000-0 00000000000-0 00000000000-0}
     * (arrecadação, 48 dígitos). O código de barras (44 dígitos) não tem máscara.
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

    /** Uma posição sorteada de {@code chars}. */
    private static int randomIndex(String chars) {
        return RandomSource.randomInt(0, chars.length() - 1);
    }

    /** Se o dígito verificador de módulo 10 em {@code end} de um campo do bancário falha. */
    private static boolean fieldFails(String value, int start, int end) {
        return mod10(value.substring(start, end)) != value.charAt(end) - '0';
    }

    /**
     * Dígito verificador de módulo 10: pesos 2, 1, 2, 1, ... a partir do dígito mais à direita, os
     * algarismos de cada produto somados, e 10 menos o resto da soma por 10 (0 quando o resto é 0).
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

    /**
     * Soma ponderada do módulo 11: pesos 2, 3, ..., 9 a partir do dígito mais à direita, depois 2
     * de novo.
     */
    private static int sum11(String digits) {
        int sum = 0;
        int weight = 2;
        for (int i = digits.length() - 1; i >= 0; i--) {
            sum += (digits.charAt(i) - '0') * weight;
            weight = weight == 9 ? 2 : weight + 1;
        }
        return sum % 11;
    }

    /** Módulo 11 da arrecadação: 11 menos o resto, 0 quando o resto é 0 ou 1. */
    private static int mod11Collection(String digits) {
        int rest = sum11(digits);
        return rest < 2 ? 0 : 11 - rest;
    }

    /** Módulo 11 do bancário (dígito verificador geral): 11 menos o resto, 1 para 0, 10 ou 11. */
    private static int mod11Bank(String digits) {
        int rest = sum11(digits);
        return rest < 2 ? 1 : 11 - rest;
    }

    /**
     * A família do boleto: um valor que começa com 8 (o identificador de produto da arrecadação na
     * FEBRABAN) ou tem 48 dígitos é arrecadação; qualquer outro é bancário.
     */
    private static BoletoType typeOf(String value) {
        return value.charAt(0) == '8' || value.length() == 48
                ? BoletoType.COLLECTION
                : BoletoType.BANK;
    }

    /** Módulo 10 para os identificadores de valor 6 e 7, módulo 11 para 8 e 9. */
    private static int fieldCheckDigit(String value, String field) {
        return value.charAt(2) < '8' ? mod10(field) : mod11Collection(field);
    }

    /**
     * O dígito verificador geral de um código de barras de arrecadação, sobre os seus outros 43
     * dígitos.
     */
    private static int collectionCheckDigit(String digits) {
        return fieldCheckDigit(digits, digits);
    }

    /** Se o dígito verificador geral de um código de barras de 44 dígitos confere. */
    private static boolean generalCheckDigitOk(String barcode) {
        if (barcode.charAt(0) == '8') {
            String rest = barcode.substring(0, 3) + barcode.substring(4);
            return collectionCheckDigit(rest) == barcode.charAt(3) - '0';
        }
        return mod11Bank(barcode.substring(0, 4) + barcode.substring(5)) == barcode.charAt(4) - '0';
    }

    /**
     * O código de barras de 44 dígitos de um código de barras ou de uma linha digitável (47 ou 48
     * dígitos).
     */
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

    /** A linha digitável (só dígitos) de um código de barras válido de 44 dígitos. */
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
