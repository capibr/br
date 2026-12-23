package io.github.capibr.ie;

import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Every Brazilian state by its IBGE code.
 *
 * <p>The UF abbreviation is the constant name and the IBGE code its {@link #code()}. {@link Ie}
 * takes either form (or the constant itself) and echoes the abbreviation back as {@code
 * meta().uf()}.
 */
public enum StateEnum {
    /** Rondônia. */
    RO(11),
    /** Acre. */
    AC(12),
    /** Amazonas. */
    AM(13),
    /** Roraima. */
    RR(14),
    /** Pará. */
    PA(15),
    /** Amapá. */
    AP(16),
    /** Tocantins. */
    TO(17),
    /** Maranhão. */
    MA(21),
    /** Piauí. */
    PI(22),
    /** Ceará. */
    CE(23),
    /** Rio Grande do Norte. */
    RN(24),
    /** Paraíba. */
    PB(25),
    /** Pernambuco. */
    PE(26),
    /** Alagoas. */
    AL(27),
    /** Sergipe. */
    SE(28),
    /** Bahia. */
    BA(29),
    /** Minas Gerais. */
    MG(31),
    /** Espírito Santo. */
    ES(32),
    /** Rio de Janeiro. */
    RJ(33),
    /** São Paulo. */
    SP(35),
    /** Paraná. */
    PR(41),
    /** Santa Catarina. */
    SC(42),
    /** Rio Grande do Sul. */
    RS(43),
    /** Mato Grosso do Sul. */
    MS(50),
    /** Mato Grosso. */
    MT(51),
    /** Goiás. */
    GO(52),
    /** Distrito Federal. */
    DF(53);

    /** What PHP's trim() removes: space, tab, line feed, carriage return, NUL and vertical tab. */
    static final String TRIMMED = " \t\n\r\0\u000B";

    private static final String LOWER = "abcdefghijklmnopqrstuvwxyz";

    private static final String UPPER = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";

    private static final Pattern DIGITS = Pattern.compile("[0-9]+");

    private final int code;

    StateEnum(int code) {
        this.code = code;
    }

    /**
     * The IBGE code of the state ({@code 35} for SP).
     *
     * @return the code
     */
    public int code() {
        return code;
    }

    /**
     * The state with the IBGE code {@code code}.
     *
     * @param code the IBGE code ({@code 35})
     * @return the state, or empty when no state has that code
     */
    public static Optional<StateEnum> resolve(int code) {
        for (StateEnum state : values()) {
            if (state.code == code) {
                return Optional.of(state);
            }
        }
        return Optional.empty();
    }

    /**
     * The state that {@code state} names: trimmed as PHP's trim() does, a string of ASCII digits is
     * read as the IBGE code ({@code "35"}, {@code "035"}), anything else as a UF abbreviation in
     * any case ({@code "SP"}, {@code "sp"}, {@code " Sp "}; ASCII letters only, as PHP's
     * strtoupper()).
     *
     * @param state the state as written, or {@code null}
     * @return the state, or empty when it names none
     */
    public static Optional<StateEnum> resolve(String state) {
        if (state == null) {
            return Optional.empty();
        }
        String value = trim(state);
        if (DIGITS.matcher(value).matches()) {
            String code = value.replaceFirst("^0+", "");
            for (StateEnum candidate : values()) {
                if (Integer.toString(candidate.code).equals(code)) {
                    return Optional.of(candidate);
                }
            }
            return Optional.empty();
        }
        String uf = upper(value);
        for (StateEnum candidate : values()) {
            if (candidate.name().equals(uf)) {
                return Optional.of(candidate);
            }
        }
        return Optional.empty();
    }

    /** Removes from both ends the characters of {@link #TRIMMED}. */
    static String trim(String value) {
        int start = 0;
        int end = value.length();
        while (start < end && TRIMMED.indexOf(value.charAt(start)) >= 0) {
            start++;
        }
        while (end > start && TRIMMED.indexOf(value.charAt(end - 1)) >= 0) {
            end--;
        }
        return value.substring(start, end);
    }

    /** Uppercases the ASCII letters a-z only ({@link String#toUpperCase()} would map more). */
    private static String upper(String value) {
        StringBuilder out = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            int letter = LOWER.indexOf(c);
            out.append(letter >= 0 ? UPPER.charAt(letter) : c);
        }
        return out.toString();
    }
}
