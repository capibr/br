package io.github.capibr.certidao;

import io.github.capibr.core.AbstractValidatableDocument;
import io.github.capibr.core.DocumentMeta;
import io.github.capibr.core.RandomSource;
import io.github.capibr.core.ReasonCode;
import io.github.capibr.core.ValidationResult;
import java.time.Year;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Valida a matrícula das certidões do registro civil brasileiro.
 *
 * <p>As certidões de nascimento, casamento e óbito trazem o número nacional de 32 dígitos do
 * Provimento CNJ 63/2017, consolidado pelo Provimento 149/2023. Layout: CNS do cartório (6), acervo
 * (2), RCPN (2), ano (4), tipo do livro (1), livro (5), folha (3), termo (7), D1 (1), D2 (1).
 *
 * <p>Os dígitos verificadores usam módulo 11 com um passo x10: cada dígito é (soma ponderada x 10)
 * % 11, em que resto 10 dá 1. Não confundir com o número de processo judicial de 20 dígitos nem com
 * o CNM dos imóveis, que usam módulo 97. A matrícula não tem máscara canônica: {@link
 * #format(String)} devolve os dígitos.
 */
public final class Certidao extends AbstractValidatableDocument {
    /**
     * Os dígitos de tipo de livro conhecidos (posição 15), na ordem em que o gerador os sorteia.
     */
    private static final List<Character> BOOK_DIGITS = List.of('1', '2', '3', '4', '5', '7');

    /** Dígito de tipo de livro (posição 15) para o tipo de certidão. */
    private static final Map<Character, String> BOOK_TYPES =
            Map.of(
                    '1', "birth", // Livro A
                    '2', "marriage", // Livro B
                    '3', "marriage", // Livro B-Auxiliar
                    '4', "death", // Livro C
                    '5', "stillbirth", // Livro C-Auxiliar (natimorto)
                    '7', "other"); // Livro E

    /**
     * Recebe um valor a validar, com ou sem separadores.
     *
     * @param value a matrícula como digitada; {@code null} é informado como {@code invalid_format}
     */
    public Certidao(String value) {
        super(value);
    }

    /**
     * Verdadeiro quando {@code value} é uma matrícula válida, com ou sem separadores.
     *
     * @param value a matrícula como digitada
     * @return se é válida
     */
    public static boolean isValid(String value) {
        return new Certidao(value).isValid();
    }

    /**
     * Valida {@code value} e devolve o resultado completo (valid, reason, normalized, meta).
     *
     * @param value a matrícula como digitada
     * @return o resultado
     */
    public static ValidationResult validate(String value) {
        return new Certidao(value).validate();
    }

    /**
     * A matrícula não tem máscara: devolve os dígitos de {@code value}.
     *
     * @param value a matrícula como digitada
     * @return o valor formatado
     */
    public static String format(String value) {
        return new Certidao(value).format();
    }

    /**
     * Remove todo caractere que não seja dígito ASCII.
     *
     * @param value a matrícula como digitada
     * @return o valor limpo
     */
    public static String strip(String value) {
        return new Certidao(value).strip();
    }

    /**
     * Gera uma matrícula válida de 32 dígitos (sem máscara), só para dados de teste: um código de
     * cartório sorteado, acervo 01, RCPN 55, um ano de 1976 até o ano corrente (pelo relógio, em
     * UTC), um dos tipos de livro conhecidos, livro, folha e termo sorteados e depois os dois
     * dígitos verificadores. Ela não aponta para um registro real.
     *
     * @return uma matrícula que passa em {@link #validate(String)}
     */
    public static String generate() {
        String base =
                RandomSource.randomDigits(6)
                        + "01"
                        + "55"
                        + RandomSource.randomInt(1976, Year.now(ZoneOffset.UTC).getValue())
                        + BOOK_DIGITS.get(RandomSource.randomInt(0, BOOK_DIGITS.size() - 1))
                        + RandomSource.randomDigits(5)
                        + RandomSource.randomDigits(3)
                        + RandomSource.randomDigits(7);
        int d1 = checkDigit(base, 31);
        return base + d1 + checkDigit(base + d1, 32);
    }

    @Override
    public Certidao denyList(Iterable<String> values) {
        super.denyList(values);
        return this;
    }

    @Override
    public Certidao denyList(String... values) {
        super.denyList(values);
        return this;
    }

    @Override
    public Certidao allowList(Iterable<String> values) {
        super.allowList(values);
        return this;
    }

    @Override
    public Certidao allowList(String... values) {
        super.allowList(values);
        return this;
    }

    @Override
    protected String documentName() {
        return "certidao";
    }

    @Override
    protected Optional<ReasonCode> doValidate() {
        String digits = strip();

        if (digits.length() != 32) {
            return Optional.of(ReasonCode.WRONG_LENGTH);
        }

        int d1 = checkDigit(digits.substring(0, 30), 31);
        int d2 = checkDigit(digits.substring(0, 31), 32);
        return digits.endsWith("" + d1 + d2)
                ? Optional.empty()
                : Optional.of(ReasonCode.BAD_CHECK_DIGIT);
    }

    /**
     * Tipo de certidão pelo dígito de tipo de livro (posição 15); {@code null} quando não mapeado.
     */
    @Override
    protected DocumentMeta extractMeta(String normalized) {
        return DocumentMeta.builder().type(BOOK_TYPES.get(normalized.charAt(14))).build();
    }

    /**
     * Dígito verificador de módulo 11 x10, pesos decrescentes a partir de {@code startWeight}; 10
     * dá 1.
     */
    private static int checkDigit(String digits, int startWeight) {
        int sum = 0;
        for (int i = 0; i < digits.length(); i++) {
            sum += (digits.charAt(i) - '0') * (startWeight - i);
        }
        int dv = sum * 10 % 11;
        return dv == 10 ? 1 : dv;
    }
}
