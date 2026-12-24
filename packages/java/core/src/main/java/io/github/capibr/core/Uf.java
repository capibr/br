package io.github.capibr.core;

import java.util.List;
import java.util.Optional;

/**
 * As unidades federativas e a regra única com que todos os pacotes leem a sigla de um estado.
 *
 * <p>Espelha {@code normalizeUf()} e {@code UFS} do TypeScript, {@code Uf::normalize()} do PHP e
 * {@code normalize_uf()} do Python.
 */
public final class Uf {
    /** As 26 siglas de estado e a do Distrito Federal, em ordem alfabética. */
    public static final List<String> ALL =
            List.of(
                    "AC", "AL", "AM", "AP", "BA", "CE", "DF", "ES", "GO", "MA", "MG", "MS", "MT",
                    "PA", "PB", "PE", "PI", "PR", "RJ", "RN", "RO", "RR", "RS", "SC", "SE", "SP",
                    "TO");

    /**
     * O que o trim() do PHP remove das pontas: espaço, tabulação, quebra de linha, retorno de
     * carro, NUL e tabulação vertical ({@link String#trim()} e {@link String#strip()} removeriam
     * mais).
     */
    private static final String TRIMMED = " \t\n\r\0\u000B";

    private static final String LOWER = "abcdefghijklmnopqrstuvwxyz";

    /** A maiúscula de cada letra de {@link #LOWER}. */
    private static final String UPPER = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";

    private Uf() {}

    /**
     * Lê a sigla de um estado do jeito que todos os pacotes leem: apara das pontas só os seis
     * caracteres do trim() do PHP, põe em maiúscula só as letras ASCII (como o strtoupper() do PHP;
     * {@link String#toUpperCase()} mudaria mais) e exige uma das 27 siglas de {@link #ALL}. Nenhum
     * outro caractere é removido, então {@code "S P"} não é estado.
     *
     * @param value a sigla como escrita, ou {@code null}
     * @return a sigla em maiúsculas, ou vazio quando o valor não indica um estado brasileiro
     */
    public static Optional<String> normalize(String value) {
        if (value == null) {
            return Optional.empty();
        }
        int start = 0;
        int end = value.length();
        while (start < end && TRIMMED.indexOf(value.charAt(start)) >= 0) {
            start++;
        }
        while (end > start && TRIMMED.indexOf(value.charAt(end - 1)) >= 0) {
            end--;
        }
        StringBuilder code = new StringBuilder(end - start);
        for (int i = start; i < end; i++) {
            char c = value.charAt(i);
            int letter = LOWER.indexOf(c);
            code.append(letter >= 0 ? UPPER.charAt(letter) : c);
        }
        String uf = code.toString();
        return ALL.contains(uf) ? Optional.of(uf) : Optional.empty();
    }
}
