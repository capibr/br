package io.github.capibr.pis;

import io.github.capibr.core.AbstractValidatableDocument;
import io.github.capibr.core.RandomSource;
import io.github.capibr.core.ReasonCode;
import io.github.capibr.core.ValidationResult;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Valida números de PIS/PASEP/NIT (Programa de Integração Social).
 *
 * <p>PIS, PASEP, NIT e NIS compartilham o mesmo número de 11 dígitos e o mesmo dígito verificador
 * de módulo 11, então esta classe valida todos eles. Use como objeto ({@code new
 * Pis(value).validate()}, com listas de permissão e de bloqueio) ou pelos métodos estáticos, que
 * espelham os auxiliares de TypeScript.
 */
public final class Pis extends AbstractValidatableDocument {
    /** Pesos dos 10 dígitos base, da esquerda para a direita. */
    private static final int[] WEIGHTS = {3, 2, 9, 8, 7, 6, 5, 4, 3, 2};

    private static final Pattern MASK = Pattern.compile("([0-9]{3})([0-9]{5})([0-9]{2})([0-9])");

    /**
     * Recebe um valor a validar, com ou sem separadores.
     *
     * @param value o PIS/PASEP como digitado; {@code null} é informado como {@code invalid_format}
     */
    public Pis(String value) {
        super(value);
    }

    /**
     * Verdadeiro quando {@code value} é um PIS/PASEP válido, com ou sem separadores.
     *
     * @param value o PIS/PASEP como digitado
     * @return se é válido
     */
    public static boolean isValid(String value) {
        return new Pis(value).isValid();
    }

    /**
     * Valida {@code value} e devolve o resultado completo (valid, reason, normalized, meta).
     *
     * @param value o PIS/PASEP como digitado
     * @return o resultado
     */
    public static ValidationResult validate(String value) {
        return new Pis(value).validate();
    }

    /**
     * Aplica a máscara 000.00000.00-0 (um valor que não cabe nela é devolvido limpo).
     *
     * @param value o PIS/PASEP como digitado
     * @return o valor formatado
     */
    public static String format(String value) {
        return new Pis(value).format();
    }

    /**
     * Remove todo caractere que não seja dígito ASCII.
     *
     * @param value o PIS/PASEP como digitado
     * @return o valor limpo
     */
    public static String strip(String value) {
        return new Pis(value).strip();
    }

    /**
     * Gera um PIS/PASEP válido, sem máscara.
     *
     * @return onze dígitos que passam em {@link #validate(String)}
     */
    public static String generate() {
        return generate(false);
    }

    /**
     * Gera um PIS/PASEP válido, para dados de teste: dez dígitos sorteados com {@link
     * RandomSource#randomInt(int, int)} (de novo enquanto forem um só dígito repetido) e depois o
     * dígito verificador.
     *
     * @param formatted se devolve a forma com máscara (000.00000.00-0)
     * @return um PIS/PASEP que passa em {@link #validate(String)}
     */
    public static String generate(boolean formatted) {
        // 10 dígitos base sorteados, evitando a sequência de dígitos iguais (reservada como
        // inválida).
        String base = RandomSource.randomDigits(10);
        while (isRepeated(base)) {
            base = RandomSource.randomDigits(10);
        }

        String value = base + checkDigit(base);
        return formatted ? format(value) : value;
    }

    @Override
    public Pis denyList(Iterable<String> values) {
        super.denyList(values);
        return this;
    }

    @Override
    public Pis denyList(String... values) {
        super.denyList(values);
        return this;
    }

    @Override
    public Pis allowList(Iterable<String> values) {
        super.allowList(values);
        return this;
    }

    @Override
    public Pis allowList(String... values) {
        super.allowList(values);
        return this;
    }

    @Override
    protected String documentName() {
        return "pis";
    }

    @Override
    protected Optional<ReasonCode> doValidate() {
        String digits = strip();

        if (digits.length() != 11) {
            return Optional.of(ReasonCode.WRONG_LENGTH);
        }

        // A Caixa Econômica Federal nunca emite uma sequência de 11 dígitos iguais.
        if (isRepeated(digits)) {
            return Optional.of(ReasonCode.KNOWN_INVALID);
        }

        // O 11º dígito é o dígito verificador dos 10 primeiros.
        return digits.charAt(10) - '0' == checkDigit(digits)
                ? Optional.empty()
                : Optional.of(ReasonCode.BAD_CHECK_DIGIT);
    }

    /** Máscara canônica do PIS: 000.00000.00-0. */
    @Override
    protected String mask(String stripped) {
        Matcher m = MASK.matcher(stripped);
        return m.matches()
                ? m.group(1) + "." + m.group(2) + "." + m.group(3) + "-" + m.group(4)
                : stripped;
    }

    /**
     * Dígito verificador de módulo 11 sobre os 10 dígitos base: 11 - resto, em que 10 e 11 dão 0.
     */
    private static int checkDigit(String base) {
        int total = 0;
        for (int i = 0; i < WEIGHTS.length; i++) {
            total += (base.charAt(i) - '0') * WEIGHTS[i];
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
