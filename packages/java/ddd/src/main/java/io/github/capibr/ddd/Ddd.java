package io.github.capibr.ddd;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The Códigos Nacionais (DDD) in force in Anatel's numbering plan, with the state and the main
 * cities of each one.
 *
 * <p>The table comes from {@code packages/js/ddd/scripts/codigos-nacionais.json}, the file every
 * language generates its own from. A code is read as a number ({@code 11}) or a string with
 * optional ASCII whitespace and parentheses around it ({@code " (11) "}) and an optional leading
 * national prefix 0 ({@code "011"}).
 */
public final class Ddd {
    /** What a code drops: ASCII whitespace and parentheses. */
    private static final Pattern AROUND = Pattern.compile("[\\t\\n\\x0B\\f\\r ()]");

    /** A code: two ASCII digits after an optional national prefix 0. */
    private static final Pattern DDD = Pattern.compile("0?([0-9]{2})");

    /** ASCII whitespace, which a state code drops. */
    private static final Pattern WHITESPACE = Pattern.compile("[\\t\\n\\x0B\\f\\r ]");

    /** The ASCII letters a to z, which a state code may be written in. */
    private static final String LOWER = "abcdefghijklmnopqrstuvwxyz";

    /** The upper case of each letter of {@link #LOWER}. */
    private static final String UPPER = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";

    private Ddd() {}

    /**
     * The entry of a code given as a string.
     *
     * @param ddd the code, e.g. {@code "11"}, {@code "(11)"} or {@code "011"}
     * @return the entry, or empty when it is not a Código Nacional in force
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
     * The entry of a code given as a number.
     *
     * @param ddd the code, e.g. {@code 11}
     * @return the entry, or empty when it is not a Código Nacional in force
     */
    public static Optional<DddInfo> info(int ddd) {
        return info(Integer.toString(ddd));
    }

    /**
     * True when {@code ddd} is a Código Nacional in force ({@code "11"}, {@code "(61)"}, {@code
     * "011"}).
     *
     * @param ddd the code as a string
     * @return whether it is in force
     */
    public static boolean isValid(String ddd) {
        return info(ddd).isPresent();
    }

    /**
     * True when {@code ddd} is a Código Nacional in force.
     *
     * @param ddd the code as a number
     * @return whether it is in force
     */
    public static boolean isValid(int ddd) {
        return info(ddd).isPresent();
    }

    /**
     * The codes used in a state, in ascending order: every code with a municipality of the state in
     * Anatel's table ({@code byUf("GO")} includes {@code "61"}).
     *
     * @param uf the UF abbreviation in any case of the ASCII letters, ASCII whitespace allowed
     * @return the codes; empty for an unknown state or {@code null}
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
     * Every Código Nacional in force, in ascending order of the code.
     *
     * @return the 67 entries, an unmodifiable list
     */
    public static List<DddInfo> all() {
        return Codes.CODES;
    }

    /** Uppercases the ASCII letters a to z only, as PHP's strtoupper() does. */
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
