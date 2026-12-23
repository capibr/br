package io.github.capibr.cnpj;

import io.github.capibr.core.AbstractValidatableDocument;
import io.github.capibr.core.DocumentMeta;
import io.github.capibr.core.RandomSource;
import io.github.capibr.core.ReasonCode;
import io.github.capibr.core.ValidationResult;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Valida números de CNPJ (Cadastro Nacional da Pessoa Jurídica).
 *
 * <p>Aceita o CNPJ numérico e o CNPJ alfanumérico que a Receita Federal emite a partir de julho de
 * 2026: as 12 primeiras posições podem ser dígitos ou letras de A a Z, e as duas últimas (os
 * dígitos verificadores) são sempre dígitos. Os dois usam o mesmo algoritmo de módulo 11, com cada
 * caractere valendo o seu código ASCII menos 48 ('0' a '9' valem 0 a 9, 'A' a 'Z' valem 17 a 42).
 * Use como objeto ({@code new Cnpj(value).validate()}, com listas de permissão e de bloqueio) ou
 * pelos métodos estáticos, que espelham os auxiliares de TypeScript.
 */
public final class Cnpj extends AbstractValidatableDocument {
    /** Caracteres do corpo do CNPJ alfanumérico, na ordem em que o gerador os sorteia. */
    static final String ALPHABET = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ";

    /** O valor inteiro: doze caracteres de corpo e depois os dois dígitos verificadores. */
    private static final Pattern SHAPE = Pattern.compile("[0-9A-Z]{12}[0-9]{2}");

    private static final Pattern MASK =
            Pattern.compile("([0-9A-Z]{2})([0-9A-Z]{3})([0-9A-Z]{3})([0-9A-Z]{4})([0-9]{2})");

    /**
     * Recebe um valor a validar, com ou sem máscara, em maiúsculas ou minúsculas.
     *
     * @param value o CNPJ como digitado; {@code null} é informado como {@code invalid_format}
     */
    public Cnpj(String value) {
        super(value);
    }

    /**
     * Verdadeiro quando {@code value} é um CNPJ válido (numérico ou alfanumérico), com ou sem
     * máscara.
     *
     * @param value o CNPJ como digitado
     * @return se é válido
     */
    public static boolean isValid(String value) {
        return new Cnpj(value).isValid();
    }

    /**
     * Valida {@code value} e devolve o resultado completo (valid, reason, normalized, meta).
     *
     * @param value o CNPJ como digitado
     * @return o resultado
     */
    public static ValidationResult validate(String value) {
        return new Cnpj(value).validate();
    }

    /**
     * Aplica a máscara 00.000.000/0000-00 (um valor que não cabe nela é devolvido limpo).
     *
     * @param value o CNPJ como digitado
     * @return o valor com máscara
     */
    public static String format(String value) {
        return new Cnpj(value).format();
    }

    /**
     * Remove os separadores (espaços em branco ASCII, '.', '/', '-') e passa as letras ASCII para
     * maiúscula.
     *
     * @param value o CNPJ como digitado
     * @return o valor limpo
     */
    public static String strip(String value) {
        return new Cnpj(value).strip();
    }

    /**
     * Gera um CNPJ numérico válido, sem máscara.
     *
     * @return catorze dígitos que passam em {@link #validate(String)}
     */
    public static String generate() {
        return generate(false);
    }

    /**
     * Gera um CNPJ numérico válido, para dados de teste: doze dígitos sorteados com {@link
     * RandomSource#randomInt(int, int)} (de novo enquanto forem um só dígito repetido) e depois os
     * dígitos verificadores.
     *
     * @param formatted se devolve a forma com máscara (00.000.000/0000-00)
     * @return um CNPJ que passa em {@link #validate(String)}
     */
    public static String generate(boolean formatted) {
        String base = RandomSource.randomDigits(12);
        while (isRepeated(base)) {
            base = RandomSource.randomDigits(12);
        }
        return complete(base, formatted);
    }

    /**
     * Gera um CNPJ alfanumérico válido, sem máscara.
     *
     * @return catorze caracteres que passam em {@link #validate(String)}
     */
    public static String generateAlphanumeric() {
        return generateAlphanumeric(false);
    }

    /**
     * Gera um CNPJ alfanumérico válido, para dados de teste: doze caracteres sorteados entre 0-9 e
     * A-Z (de novo até que ao menos um seja letra) e depois os dígitos verificadores. É o {@code
     * generate(formatted, alphanumeric: true)} das outras linguagens, com os mesmos sorteios.
     *
     * @param formatted se devolve a forma com máscara (XX.XXX.XXX/XXXX-00)
     * @return um CNPJ que passa em {@link #validate(String)} e tem ao menos uma letra
     */
    public static String generateAlphanumeric(boolean formatted) {
        String base = randomBody();
        while (!hasLetter(base)) {
            base = randomBody();
        }
        return complete(base, formatted);
    }

    @Override
    public Cnpj denyList(Iterable<String> values) {
        super.denyList(values);
        return this;
    }

    @Override
    public Cnpj denyList(String... values) {
        super.denyList(values);
        return this;
    }

    @Override
    public Cnpj allowList(Iterable<String> values) {
        super.allowList(values);
        return this;
    }

    @Override
    public Cnpj allowList(String... values) {
        super.allowList(values);
        return this;
    }

    @Override
    protected String documentName() {
        return "cnpj";
    }

    /**
     * Remove os separadores e passa as letras ASCII para maiúscula.
     *
     * <p>O CNPJ mantém letras, então não pode ser reduzido só a dígitos: remove os espaços em
     * branco ASCII (tabulação, quebra de linha, tabulação vertical, avanço de página, retorno de
     * carro, espaço), '.', '/' e '-' e passa a-z para maiúscula ({@link String#toUpperCase()}
     * também mudaria letras como 'é' e 'ß', que as outras linguagens mantêm). Qualquer outro
     * caractere é mantido, para que a validação o informe como {@code invalid_format}.
     */
    @Override
    protected String sanitize(String value) {
        StringBuilder out = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c >= 'a' && c <= 'z') {
                out.append((char) (c - 32));
            } else if (!isSeparator(c)) {
                out.append(c);
            }
        }
        return out.toString();
    }

    @Override
    protected Optional<ReasonCode> doValidate() {
        String value = strip();

        // Um CNPJ tem exatamente 14 caracteres, contados em bytes UTF-8 como fazem o strlen() de
        // PHP e o TextEncoder de TypeScript (um surrogate sozinho conta 3, como o U+FFFD do
        // TextEncoder).
        if (utf8Length(value) != 14) {
            return Optional.of(ReasonCode.WRONG_LENGTH);
        }

        // As 12 primeiras posições são [0-9A-Z]; os dígitos verificadores (13 e 14) são dígitos.
        if (!SHAPE.matcher(value).matches()) {
            return Optional.of(ReasonCode.INVALID_FORMAT);
        }

        // A Receita Federal reserva as sequências de 14 dígitos iguais (00.000.000/0000-00 e assim
        // por diante). Os dígitos verificadores são dígitos, então só um valor todo de dígitos pode
        // repetir um único caractere.
        if (isRepeated(value)) {
            return Optional.of(ReasonCode.KNOWN_INVALID);
        }

        String body = value.substring(0, 12);
        int dv1 = checkDigit(body);
        String expected = body + dv1 + checkDigit(body + dv1);

        return value.equals(expected) ? Optional.empty() : Optional.of(ReasonCode.BAD_CHECK_DIGIT);
    }

    /** Matriz (número de ordem 0001 nas posições 9 a 12) e o indicador de alfanumérico. */
    @Override
    protected DocumentMeta extractMeta(String normalized) {
        return DocumentMeta.builder()
                .isHeadOffice(normalized.startsWith("0001", 8))
                .isAlphanumeric(hasLetter(normalized))
                .build();
    }

    /** Máscara canônica XX.XXX.XXX/XXXX-00, com letras permitidas nas 12 primeiras posições. */
    @Override
    protected String mask(String stripped) {
        Matcher m = MASK.matcher(stripped);
        return m.matches()
                ? m.group(1)
                        + "."
                        + m.group(2)
                        + "."
                        + m.group(3)
                        + "/"
                        + m.group(4)
                        + "-"
                        + m.group(5)
                : stripped;
    }

    /** Acrescenta os dois dígitos verificadores a {@code base} e aplica a máscara quando pedido. */
    private static String complete(String base, boolean formatted) {
        int dv1 = checkDigit(base);
        String value = base + dv1 + checkDigit(base + dv1);
        return formatted ? format(value) : value;
    }

    /** Doze caracteres sorteados entre 0-9 e A-Z, um {@code randomInt(0, 35)} cada. */
    private static String randomBody() {
        StringBuilder body = new StringBuilder(12);
        for (int i = 0; i < 12; i++) {
            body.append(ALPHABET.charAt(RandomSource.randomInt(0, ALPHABET.length() - 1)));
        }
        return body.toString();
    }

    /**
     * Dígito verificador de módulo 11 sobre {@code chars}. Os pesos vão de 2 a 9 a partir do
     * caractere mais à direita e recomeçam em 2 (no DV1, sobre 12 caracteres: 5 4 3 2 9 8 7 6 5 4 3
     * 2). Resto menor que 2 dá 0; senão, 11 - resto.
     */
    private static int checkDigit(String chars) {
        int sum = 0;
        for (int i = 0; i < chars.length(); i++) {
            sum += (chars.charAt(chars.length() - 1 - i) - 48) * (2 + i % 8);
        }
        int rest = sum % 11;
        return rest < 2 ? 0 : 11 - rest;
    }

    /** Os separadores que o sanitize remove: espaços em branco ASCII, '.', '/' e '-'. */
    private static boolean isSeparator(char c) {
        return c == '\t'
                || c == '\n'
                || c == '\u000B'
                || c == '\f'
                || c == '\r'
                || c == ' '
                || c == '.'
                || c == '/'
                || c == '-';
    }

    /**
     * Verdadeiro quando {@code value}, feito de 0-9 e A-Z (um corpo sorteado ou um CNPJ validado),
     * tem uma letra: nesse alfabeto as letras são os caracteres depois de '9'.
     */
    private static boolean hasLetter(String value) {
        return value.chars().anyMatch(c -> c > '9');
    }

    /**
     * Verdadeiro quando todo caractere de {@code value} é o mesmo (000..., 111... e assim por
     * diante).
     */
    private static boolean isRepeated(String value) {
        return value.chars().distinct().count() == 1;
    }

    /**
     * Tamanho de {@code value} em bytes UTF-8, com um surrogate sozinho contado como 3 (o
     * TextEncoder escreve U+FFFD no lugar dele; {@link String#getBytes} escreveria um '?' de 1
     * byte).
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
