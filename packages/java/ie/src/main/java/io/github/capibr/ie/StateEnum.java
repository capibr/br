package io.github.capibr.ie;

import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Todos os estados brasileiros, pelo código do IBGE.
 *
 * <p>A sigla da UF é o nome da constante e o código do IBGE é o seu {@link #code()}. {@link Ie}
 * aceita qualquer uma das formas (ou a própria constante) e devolve a sigla em {@code meta().uf()}.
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

    /**
     * O que o trim() de PHP remove: espaço, tabulação, quebra de linha, retorno de carro, NUL e
     * tabulação vertical.
     */
    static final String TRIMMED = " \t\n\r\0\u000B";

    private static final String LOWER = "abcdefghijklmnopqrstuvwxyz";

    private static final String UPPER = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";

    private static final Pattern DIGITS = Pattern.compile("[0-9]+");

    private final int code;

    StateEnum(int code) {
        this.code = code;
    }

    /**
     * O código do IBGE do estado ({@code 35} para SP).
     *
     * @return o código
     */
    public int code() {
        return code;
    }

    /**
     * O estado com o código do IBGE {@code code}.
     *
     * @param code o código do IBGE ({@code 35})
     * @return o estado, ou vazio quando nenhum estado tem esse código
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
     * O estado que {@code state} indica: aparado como o trim() de PHP faz, uma string de dígitos
     * ASCII é lida como o código do IBGE ({@code "35"}, {@code "035"}) e qualquer outra coisa como
     * sigla de UF em maiúsculas ou minúsculas ({@code "SP"}, {@code "sp"}, {@code " Sp "}; só
     * letras ASCII, como o strtoupper() de PHP).
     *
     * @param state o estado como escrito, ou {@code null}
     * @return o estado, ou vazio quando não indica nenhum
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

    /** Remove das duas pontas os caracteres de {@link #TRIMMED}. */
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

    /**
     * Passa para maiúscula só as letras ASCII de a a z ({@link String#toUpperCase()} mudaria mais).
     */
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
