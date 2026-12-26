package io.github.capibr.renavam;

import io.github.capibr.core.AbstractValidatableDocument;
import io.github.capibr.core.RandomSource;
import io.github.capibr.core.ReasonCode;
import io.github.capibr.core.ValidationResult;
import java.util.Optional;

/**
 * Valida números de RENAVAM (Registro Nacional de Veículos Automotores).
 *
 * <p>O número tem 10 dígitos base e 1 dígito verificador: a soma ponderada da base (pesos 2, 3, 4,
 * 5, 6, 7, 8, 9, 2, 3 do último dígito base para o primeiro), depois 11 menos a soma módulo 11;
 * resultado 10 ou 11 dá 0.
 *
 * <p>O RENAVAM não tem máscara canônica: {@link #format(String)} devolve os dígitos.
 */
public final class Renavam extends AbstractValidatableDocument {
    /**
     * Pesos dos 10 dígitos base, da esquerda para a direita (2, 3, 4, 5, 6, 7, 8, 9, 2, 3 a partir
     * do último).
     */
    private static final int[] WEIGHTS = {3, 2, 9, 8, 7, 6, 5, 4, 3, 2};

    /**
     * Recebe um valor a validar, com ou sem separadores.
     *
     * @param value o RENAVAM como digitado; {@code null} é informado como {@code invalid_format}
     */
    public Renavam(String value) {
        super(value);
    }

    /**
     * Verdadeiro quando {@code value} é um RENAVAM válido, com ou sem separadores.
     *
     * @param value o RENAVAM como digitado
     * @return se é válido
     */
    public static boolean isValid(String value) {
        return new Renavam(value).isValid();
    }

    /**
     * Valida {@code value} e devolve o resultado completo (valid, reason, normalized, meta).
     *
     * @param value o RENAVAM como digitado
     * @return o resultado
     */
    public static ValidationResult validate(String value) {
        return new Renavam(value).validate();
    }

    /**
     * O RENAVAM não tem máscara: devolve os dígitos de {@code value}.
     *
     * @param value o RENAVAM como digitado
     * @return o valor formatado
     */
    public static String format(String value) {
        return new Renavam(value).format();
    }

    /**
     * Remove todo caractere que não seja dígito ASCII.
     *
     * @param value o RENAVAM como digitado
     * @return o valor limpo
     */
    public static String strip(String value) {
        return new Renavam(value).strip();
    }

    /**
     * Gera um RENAVAM válido (11 dígitos, sem máscara), para dados de teste: dez dígitos sorteados
     * com {@link RandomSource#randomInt(int, int)} (de novo enquanto forem um só dígito repetido) e
     * depois o dígito verificador. TypeScript e PHP aceitam uma opção {@code formatted} que não
     * muda nada; sem máscara a aplicar, o gerador de Java não recebe argumento, como em Python.
     *
     * @return um RENAVAM que passa em {@link #validate(String)}
     */
    public static String generate() {
        String base = RandomSource.randomDigits(10);
        while (isRepeated(base)) {
            base = RandomSource.randomDigits(10);
        }
        return base + checkDigit(base);
    }

    @Override
    public Renavam denyList(Iterable<String> values) {
        super.denyList(values);
        return this;
    }

    @Override
    public Renavam denyList(String... values) {
        super.denyList(values);
        return this;
    }

    @Override
    public Renavam allowList(Iterable<String> values) {
        super.allowList(values);
        return this;
    }

    @Override
    public Renavam allowList(String... values) {
        super.allowList(values);
        return this;
    }

    @Override
    protected String documentName() {
        return "renavam";
    }

    @Override
    protected Optional<ReasonCode> doValidate() {
        String digits = strip();

        if (digits.length() != 11) {
            return Optional.of(ReasonCode.WRONG_LENGTH);
        }

        // O registro nacional não atribui um número feito de um só dígito repetido.
        if (isRepeated(digits)) {
            return Optional.of(ReasonCode.KNOWN_INVALID);
        }

        return digits.charAt(10) - '0' == checkDigit(digits)
                ? Optional.empty()
                : Optional.of(ReasonCode.BAD_CHECK_DIGIT);
    }

    /**
     * Dígito verificador dos 10 primeiros dígitos de {@code digits} (a base); os seguintes são
     * ignorados.
     */
    private static int checkDigit(String digits) {
        int total = 0;
        for (int i = 0; i < WEIGHTS.length; i++) {
            total += (digits.charAt(i) - '0') * WEIGHTS[i];
        }
        int dv = 11 - total % 11;
        return dv >= 10 ? 0 : dv;
    }

    /**
     * Verdadeiro quando todo caractere de {@code digits} é o mesmo (000..., 111... e assim por
     * diante).
     */
    private static boolean isRepeated(String digits) {
        return digits.chars().distinct().count() == 1;
    }
}
