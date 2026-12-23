package io.github.capibr.ddd;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Os Códigos Nacionais (DDD) em vigor no plano de numeração da Anatel, com o estado e as principais
 * cidades de cada um.
 *
 * <p>A tabela vem de {@code packages/js/ddd/scripts/codigos-nacionais.json}, o arquivo de que toda
 * linguagem gera a sua. Um código é lido como número ({@code 11}) ou como string com espaços em
 * branco ASCII e parênteses opcionais em volta ({@code " (11) "}) e um prefixo nacional 0 opcional
 * na frente ({@code "011"}).
 */
public final class Ddd {
    /** O que um código descarta: espaços em branco ASCII e parênteses. */
    private static final Pattern AROUND = Pattern.compile("[\\t\\n\\x0B\\f\\r ()]");

    /** Um código: dois dígitos ASCII depois de um prefixo nacional 0 opcional. */
    private static final Pattern DDD = Pattern.compile("0?([0-9]{2})");

    /** Espaços em branco ASCII, que um código de estado descarta. */
    private static final Pattern WHITESPACE = Pattern.compile("[\\t\\n\\x0B\\f\\r ]");

    /** As letras ASCII de a a z, em que um código de estado pode ser escrito. */
    private static final String LOWER = "abcdefghijklmnopqrstuvwxyz";

    /** A maiúscula de cada letra de {@link #LOWER}. */
    private static final String UPPER = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";

    private Ddd() {}

    /**
     * A entrada de um código dado como string.
     *
     * @param ddd o código, por exemplo {@code "11"}, {@code "(11)"} ou {@code "011"}
     * @return a entrada, ou vazio quando não é um Código Nacional em vigor
     */
    public static Optional<DddInfo> info(String ddd) {
        if (ddd == null) {
            return Optional.empty();
        }
        Matcher match = DDD.matcher(AROUND.matcher(ddd).replaceAll(""));
        if (!match.matches()) {
            return Optional.empty();
        }
        String code = match.group(1);
        for (DddInfo entry : Codes.CODES) {
            if (entry.ddd().equals(code)) {
                return Optional.of(entry);
            }
        }
        return Optional.empty();
    }

    /**
     * A entrada de um código dado como número.
     *
     * @param ddd o código, por exemplo {@code 11}
     * @return a entrada, ou vazio quando não é um Código Nacional em vigor
     */
    public static Optional<DddInfo> info(int ddd) {
        return info(Integer.toString(ddd));
    }

    /**
     * Verdadeiro quando {@code ddd} é um Código Nacional em vigor ({@code "11"}, {@code "(61)"},
     * {@code "011"}).
     *
     * @param ddd o código como string
     * @return se está em vigor
     */
    public static boolean isValid(String ddd) {
        return info(ddd).isPresent();
    }

    /**
     * Verdadeiro quando {@code ddd} é um Código Nacional em vigor.
     *
     * @param ddd o código como número
     * @return se está em vigor
     */
    public static boolean isValid(int ddd) {
        return info(ddd).isPresent();
    }

    /**
     * Os códigos usados num estado, em ordem crescente: todo código com um município do estado na
     * tabela da Anatel ({@code byUf("GO")} inclui {@code "61"}).
     *
     * @param uf a sigla da UF com as letras ASCII em maiúsculas ou minúsculas, espaços em branco
     *     ASCII permitidos
     * @return os códigos; vazio para um estado desconhecido ou {@code null}
     */
    public static List<String> byUf(String uf) {
        if (uf == null) {
            return List.of();
        }
        String target = upper(WHITESPACE.matcher(uf).replaceAll(""));
        List<String> codes = new ArrayList<>();
        for (DddInfo entry : Codes.CODES) {
            if (entry.ufs().contains(target)) {
                codes.add(entry.ddd());
            }
        }
        return List.copyOf(codes);
    }

    /**
     * Todos os Códigos Nacionais em vigor, em ordem crescente de código.
     *
     * @return as 67 entradas, numa lista imutável
     */
    public static List<DddInfo> all() {
        return Codes.CODES;
    }

    /** Passa para maiúscula só as letras ASCII de a a z, como o strtoupper() de PHP faz. */
    private static String upper(String value) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            int letter = LOWER.indexOf(c);
            out.append(letter >= 0 ? UPPER.charAt(letter) : c);
        }
        return out.toString();
    }
}
