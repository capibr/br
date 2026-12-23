package io.github.capibr.tituloeleitor;

import io.github.capibr.core.AbstractValidatableDocument;
import io.github.capibr.core.RandomSource;
import io.github.capibr.core.ReasonCode;
import io.github.capibr.core.ValidationResult;
import java.util.Optional;

/**
 * Valida números de inscrição eleitoral (título de eleitor).
 *
 * <p>Os 12 dígitos são um número sequencial de 8 dígitos, o código de 2 dígitos do estado em que a
 * inscrição foi feita (01 a 28) e dois dígitos verificadores de módulo 11: o primeiro sobre o
 * número sequencial, o segundo sobre o código do estado seguido do primeiro dígito verificador
 * (Resolução TSE nº 23.659/2021, art. 36).
 *
 * <p>O título de eleitor não tem máscara canônica: {@link #format(String)} devolve os dígitos.
 */
public final class TituloEleitor extends AbstractValidatableDocument {
    /**
     * Recebe um valor a validar, com ou sem separadores.
     *
     * @param value o número de inscrição eleitoral como digitado; {@code null} é informado como
     *     {@code invalid_format}
     */
    public TituloEleitor(String value) {
        super(value);
    }

    /**
     * Verdadeiro quando {@code value} é um número de inscrição eleitoral válido, com ou sem
     * separadores.
     *
     * @param value o número de inscrição eleitoral como digitado
     * @return se é válido
     */
    public static boolean isValid(String value) {
        return new TituloEleitor(value).isValid();
    }

    /**
     * Valida {@code value} e devolve o resultado completo (valid, reason, normalized, meta).
     *
     * @param value o número de inscrição eleitoral como digitado
     * @return o resultado
     */
    public static ValidationResult validate(String value) {
        return new TituloEleitor(value).validate();
    }

    /**
     * O título de eleitor não tem máscara: devolve os dígitos de {@code value}.
     *
     * @param value o número de inscrição eleitoral como digitado
     * @return o valor formatado
     */
    public static String format(String value) {
        return new TituloEleitor(value).format();
    }

    /**
     * Remove todo caractere que não seja dígito ASCII.
     *
     * @param value o número de inscrição eleitoral como digitado
     * @return o valor limpo
     */
    public static String strip(String value) {
        return new TituloEleitor(value).strip();
    }

    /**
     * Gera um número de inscrição eleitoral válido (12 dígitos, sem máscara), para dados de teste:
     * o número sequencial com {@code randomInt(1, 99999999)}, depois o código do estado com {@code
     * randomInt(1, 28)} e depois os dígitos verificadores. TypeScript e PHP aceitam uma opção
     * {@code formatted} que não muda nada; sem máscara a aplicar, o gerador de Java não recebe
     * argumento, como em Python.
     *
     * @return um número que passa em {@link #validate(String)}
     */
    public static String generate() {
        // Número sequencial de 8 dígitos e um código de estado de 01 a 28.
        String serial = pad(RandomSource.randomInt(1, 99999999), 8);
        String uf = pad(RandomSource.randomInt(1, 28), 2);
        int dv1 = firstCheckDigit(serial);
        return serial + uf + dv1 + secondCheckDigit(uf, dv1);
    }

    @Override
    public TituloEleitor denyList(Iterable<String> values) {
        super.denyList(values);
        return this;
    }

    @Override
    public TituloEleitor denyList(String... values) {
        super.denyList(values);
        return this;
    }

    @Override
    public TituloEleitor allowList(Iterable<String> values) {
        super.allowList(values);
        return this;
    }

    @Override
    public TituloEleitor allowList(String... values) {
        super.allowList(values);
        return this;
    }

    @Override
    protected String documentName() {
        return "titulo-eleitor";
    }

    @Override
    protected Optional<ReasonCode> doValidate() {
        String digits = strip();

        if (digits.length() != 12) {
            return Optional.of(ReasonCode.WRONG_LENGTH);
        }

        // A Justiça Eleitoral não emite sequências de dígitos iguais.
        if (digits.chars().distinct().count() == 1) {
            return Optional.of(ReasonCode.KNOWN_INVALID);
        }

        String uf = digits.substring(8, 10);
        int dv1 = firstCheckDigit(digits.substring(0, 8));
        if (!digits.endsWith("" + dv1 + secondCheckDigit(uf, dv1))) {
            return Optional.of(ReasonCode.BAD_CHECK_DIGIT);
        }

        // O código do estado vai de 01 (SP) a 28 (Exterior, ZZ): Resolução TSE nº 23.659/2021, art.
        // 36, parágrafo único, alínea b.
        int code = Integer.parseInt(uf);
        return code >= 1 && code <= 28 ? Optional.empty() : Optional.of(ReasonCode.UNKNOWN_UF);
    }

    /** Soma ponderada do número sequencial (pesos de 2 a 9), módulo 11; 10 dá 0. */
    private static int firstCheckDigit(String serial) {
        int sum = 0;
        for (int i = 0; i < serial.length(); i++) {
            sum += digit(serial, i) * (i + 2);
        }
        return sum % 11 % 10;
    }

    /**
     * Dígitos do código do estado e o primeiro dígito verificador (pesos 7, 8, 9), módulo 11; 10 dá
     * 0.
     */
    private static int secondCheckDigit(String uf, int dv1) {
        int sum = digit(uf, 0) * 7 + digit(uf, 1) * 8 + dv1 * 9;
        return sum % 11 % 10;
    }

    /**
     * O valor do dígito ASCII em {@code index}. Um só auxiliar para os dois dígitos verificadores:
     * só no primeiro, um deslocamento somado a todo dígito passaria despercebido, já que os seus
     * pesos (2 a 9) somam 44, múltiplo de 11.
     */
    private static int digit(String digits, int index) {
        return digits.charAt(index) - '0';
    }

    /** {@code number} em decimal, com zeros à esquerda até {@code width} dígitos. */
    private static String pad(int number, int width) {
        String digits = Integer.toString(number);
        return "0".repeat(width - digits.length()) + digits;
    }
}
