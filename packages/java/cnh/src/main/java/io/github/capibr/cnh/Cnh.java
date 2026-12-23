package io.github.capibr.cnh;

import io.github.capibr.core.AbstractValidatableDocument;
import io.github.capibr.core.RandomSource;
import io.github.capibr.core.ReasonCode;
import io.github.capibr.core.ValidationResult;
import java.util.Optional;

/**
 * Valida o número de registro da CNH (Carteira Nacional de Habilitação).
 *
 * <p>O número tem 9 dígitos base e 2 dígitos verificadores, os dois calculados sobre os 9 dígitos
 * base:
 *
 * <ol>
 *   <li>DV1: soma ponderada com pesos de 9 a 1, módulo 11. Resto 10 dá 0 e marca o DV1 como
 *       estourado.
 *   <li>DV2: soma ponderada com pesos de 1 a 9, módulo 11. Quando o DV1 estourou, subtrai-se 2,
 *       somando 11 a um resultado negativo (então 0 vira 9 e 1 vira 10). Resultado 10 dá 0.
 * </ol>
 *
 * <p>A CNH não tem máscara canônica: {@link #format(String)} devolve os dígitos.
 */
public final class Cnh extends AbstractValidatableDocument {
    /**
     * Recebe um valor a validar, com ou sem separadores.
     *
     * @param value o número de registro da CNH como digitado; {@code null} é informado como {@code
     *     invalid_format}
     */
    public Cnh(String value) {
        super(value);
    }

    /**
     * Verdadeiro quando {@code value} é um número de registro de CNH válido, com ou sem
     * separadores.
     *
     * @param value o número como digitado
     * @return se é válido
     */
    public static boolean isValid(String value) {
        return new Cnh(value).isValid();
    }

    /**
     * Valida {@code value} e devolve o resultado completo (valid, reason, normalized, meta).
     *
     * @param value o número como digitado
     * @return o resultado
     */
    public static ValidationResult validate(String value) {
        return new Cnh(value).validate();
    }

    /**
     * A CNH não tem máscara: devolve os dígitos de {@code value}.
     *
     * @param value o número como digitado
     * @return os dígitos
     */
    public static String format(String value) {
        return new Cnh(value).format();
    }

    /**
     * Remove todo caractere que não seja dígito ASCII.
     *
     * @param value o número como digitado
     * @return os dígitos
     */
    public static String strip(String value) {
        return new Cnh(value).strip();
    }

    /**
     * Gera um número de registro de CNH válido (11 dígitos, sem máscara), para dados de teste: nove
     * dígitos sorteados com {@link RandomSource#randomInt(int, int)} (de novo enquanto forem um só
     * dígito repetido) e depois os dígitos verificadores.
     *
     * @return um número que passa em {@link #validate(String)}
     */
    public static String generate() {
        // Uma base de um dígito repetido nove vezes dá esse dígito onze vezes, que a validação
        // rejeita como known_invalid, então ela é sorteada de novo.
        String base = RandomSource.randomDigits(9);
        while (isRepeated(base)) {
            base = RandomSource.randomDigits(9);
        }
        return base + checkDigits(base);
    }

    @Override
    public Cnh denyList(Iterable<String> values) {
        super.denyList(values);
        return this;
    }

    @Override
    public Cnh denyList(String... values) {
        super.denyList(values);
        return this;
    }

    @Override
    public Cnh allowList(Iterable<String> values) {
        super.allowList(values);
        return this;
    }

    @Override
    public Cnh allowList(String... values) {
        super.allowList(values);
        return this;
    }

    @Override
    protected String documentName() {
        return "cnh";
    }

    @Override
    protected Optional<ReasonCode> doValidate() {
        String digits = strip();

        if (digits.length() != 11) {
            return Optional.of(ReasonCode.WRONG_LENGTH);
        }

        // O órgão emissor não usa um número feito de um só dígito repetido.
        if (isRepeated(digits)) {
            return Optional.of(ReasonCode.KNOWN_INVALID);
        }

        return digits.endsWith(checkDigits(digits))
                ? Optional.empty()
                : Optional.of(ReasonCode.BAD_CHECK_DIGIT);
    }

    /**
     * Os dois dígitos verificadores dos 9 primeiros dígitos de {@code digits} (a base), como
     * string.
     */
    private static String checkDigits(String digits) {
        int sum1 = 0;
        int sum2 = 0;
        for (int i = 0; i < 9; i++) {
            int digit = digits.charAt(i) - '0';
            sum1 += digit * (9 - i);
            sum2 += digit * (i + 1);
        }

        int dv1 = sum1 % 11;
        int dv2 = sum2 % 11;
        if (dv1 == 10) {
            dv1 = 0;
            // Subtrai 2, somando 11 quando o resultado é negativo: o mesmo que (dv2 + 9) % 11 para
            // um resto de 0 a 10.
            dv2 = (dv2 + 9) % 11;
        }
        if (dv2 == 10) {
            dv2 = 0;
        }

        return "" + dv1 + dv2;
    }

    /**
     * Verdadeiro quando todo caractere de {@code digits} é o mesmo (000..., 111... e assim por
     * diante).
     */
    private static boolean isRepeated(String digits) {
        return digits.chars().distinct().count() == 1;
    }
}
