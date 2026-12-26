package io.github.capibr.cpf;

import io.github.capibr.core.AbstractValidatableDocument;
import io.github.capibr.core.DocumentMeta;
import io.github.capibr.core.RandomSource;
import io.github.capibr.core.ReasonCode;
import io.github.capibr.core.ValidationResult;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Valida números de CPF (Cadastro de Pessoas Físicas).
 *
 * <p>Aplica o algoritmo de módulo 11 com dois dígitos verificadores. Use como objeto ({@code new
 * Cpf(value).validate()}, com listas de permissão e de bloqueio) ou pelos métodos estáticos {@link
 * #validate(String)}, {@link #isValid(String)}, {@link #format(String)}, {@link #strip(String)} e
 * {@link #generate(boolean)}, que espelham os auxiliares de TypeScript.
 */
public final class Cpf extends AbstractValidatableDocument {
    /** Região fiscal pelo 9º dígito (índice 8): um grupo de estados, não uma única UF. */
    private static final List<String> FISCAL_REGIONS =
            List.of(
                    "RS",
                    "DF-GO-MS-MT-TO",
                    "AC-AM-AP-PA-RO-RR",
                    "CE-MA-PI",
                    "AL-PB-PE-RN",
                    "BA-SE",
                    "MG",
                    "ES-RJ",
                    "SP",
                    "PR-SC");

    private static final Pattern MASK = Pattern.compile("([0-9]{3})([0-9]{3})([0-9]{3})([0-9]{2})");

    /**
     * Recebe um valor a validar, com ou sem máscara.
     *
     * @param value o CPF como digitado; {@code null} é informado como {@code invalid_format}
     */
    public Cpf(String value) {
        super(value);
    }

    /**
     * Verdadeiro quando {@code value} é um CPF válido, com ou sem máscara.
     *
     * @param value o CPF como digitado
     * @return se é válido
     */
    public static boolean isValid(String value) {
        return new Cpf(value).isValid();
    }

    /**
     * Valida {@code value} e devolve o resultado completo (valid, reason, normalized, meta).
     *
     * @param value o CPF como digitado
     * @return o resultado
     */
    public static ValidationResult validate(String value) {
        return new Cpf(value).validate();
    }

    /**
     * Aplica a máscara 000.000.000-00 (um valor que não cabe nela é devolvido limpo).
     *
     * @param value o CPF como digitado
     * @return o valor com máscara
     */
    public static String format(String value) {
        return new Cpf(value).format();
    }

    /**
     * Remove todo caractere que não seja dígito ASCII.
     *
     * @param value o CPF como digitado
     * @return os dígitos
     */
    public static String strip(String value) {
        return new Cpf(value).strip();
    }

    /**
     * Gera um CPF válido, sem máscara.
     *
     * @return onze dígitos que passam em {@link #validate(String)}
     */
    public static String generate() {
        return generate(false);
    }

    /**
     * Gera um CPF válido, para dados de teste: os números passam na validação, mas são sorteados e
     * podem pertencer a uma pessoa real. Sorteia nove dígitos com {@link
     * RandomSource#randomInt(int, int)} (de novo enquanto forem um só dígito repetido), como as
     * outras linguagens fazem.
     *
     * @param formatted se devolve a forma com máscara (000.000.000-00)
     * @return um CPF que passa em {@link #validate(String)}
     */
    public static String generate(boolean formatted) {
        // 9 dígitos base sorteados, evitando a sequência de dígitos iguais (reservada como
        // inválida).
        String base = RandomSource.randomDigits(9);
        while (isRepeated(base)) {
            base = RandomSource.randomDigits(9);
        }

        int dv1 = checkDigit(base, 10);
        String value = base + dv1 + checkDigit(base + dv1, 11);

        return formatted ? format(value) : value;
    }

    @Override
    public Cpf denyList(Iterable<String> values) {
        super.denyList(values);
        return this;
    }

    @Override
    public Cpf denyList(String... values) {
        super.denyList(values);
        return this;
    }

    @Override
    public Cpf allowList(Iterable<String> values) {
        super.allowList(values);
        return this;
    }

    @Override
    public Cpf allowList(String... values) {
        super.allowList(values);
        return this;
    }

    @Override
    protected String documentName() {
        return "cpf";
    }

    @Override
    protected Optional<ReasonCode> doValidate() {
        String digits = strip();

        if (digits.length() != 11) {
            return Optional.of(ReasonCode.WRONG_LENGTH);
        }

        // A Receita Federal reserva toda sequência de 11 dígitos iguais (000...000, 111...111) como
        // inválida: nenhum CPF válido tem todos os dígitos iguais.
        if (isRepeated(digits)) {
            return Optional.of(ReasonCode.KNOWN_INVALID);
        }

        // DV1: soma ponderada dos 9 primeiros dígitos (pesos de 10 a 2), módulo 11.
        // DV2: soma ponderada dos 10 primeiros dígitos, DV1 incluído (pesos de 11 a 2).
        // Nos dois, resto menor que 2 dá 0; senão, 11 - resto.
        String expected =
                ""
                        + checkDigit(digits.substring(0, 9), 10)
                        + checkDigit(digits.substring(0, 10), 11);

        return digits.endsWith(expected)
                ? Optional.empty()
                : Optional.of(ReasonCode.BAD_CHECK_DIGIT);
    }

    /** Região fiscal (grupo de estados) inferida pelo 9º dígito. */
    @Override
    protected DocumentMeta extractMeta(String normalized) {
        return DocumentMeta.builder().uf(FISCAL_REGIONS.get(normalized.charAt(8) - '0')).build();
    }

    /** Máscara canônica do CPF: 000.000.000-00. */
    @Override
    protected String mask(String stripped) {
        Matcher m = MASK.matcher(stripped);
        return m.matches()
                ? m.group(1) + "." + m.group(2) + "." + m.group(3) + "-" + m.group(4)
                : stripped;
    }

    /**
     * Dígito verificador de módulo 11 com pesos decrescentes a partir de {@code startWeight}; resto
     * menor que 2 dá 0.
     */
    private static int checkDigit(String digits, int startWeight) {
        int sum = 0;
        for (int i = 0; i < digits.length(); i++) {
            sum += (digits.charAt(i) - '0') * (startWeight - i);
        }
        int rest = sum % 11;
        return rest < 2 ? 0 : 11 - rest;
    }

    /**
     * Verdadeiro quando todo caractere de {@code digits} é o mesmo (000..., 111... e assim por
     * diante).
     */
    private static boolean isRepeated(String digits) {
        return digits.chars().distinct().count() == 1;
    }
}
