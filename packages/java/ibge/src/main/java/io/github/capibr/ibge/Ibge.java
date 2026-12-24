package io.github.capibr.ibge;

import io.github.capibr.core.Uf;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Os estados e os municípios da Divisão Territorial Brasileira (DTB) do IBGE: as 27 UFs e os
 * municípios com o código IBGE, o nome, a UF e as regiões geográficas intermediária e imediata.
 *
 * <p>A tabela vem de {@link Data}, que {@code scripts/data/ibge/generate.py} escreve a partir do
 * relatório oficial, o mesmo de que toda linguagem gera a sua. Um código é lido como {@code int} ou
 * como {@code String}, de que só o que o {@code trim()} do PHP tira sai das pontas; uma UF é o
 * código IBGE ou a sigla, lida por {@link Uf#normalize(String)}.
 */
public final class Ibge {
    /** O que o {@code trim()} do PHP tira das pontas: espaço, tabulação, LF, CR, NUL e VT. */
    private static final String TRIMMED = " \t\n\r\0\u000B";

    /** Um código de município: sete dígitos ASCII. */
    private static final Pattern CODE = Pattern.compile("[0-9]{7}");

    /** Os sinais diacríticos combinantes (U+0300 a U+036F), que a busca descarta. */
    private static final Pattern COMBINING_MARK = Pattern.compile("[\\u0300-\\u036F]");

    /** Um trecho de caracteres que não são letra ASCII minúscula nem dígito. */
    private static final Pattern SEPARATOR = Pattern.compile("[^a-z0-9]+");

    /** As letras acentuadas que a busca troca pela letra sem acento, na ordem de {@link #PLAIN}. */
    private static final String ACCENTED = "ÀÁÂÃÄÅàáâãäåÇçÈÉÊËèéêëÌÍÎÏìíîïÑñÒÓÔÕÖòóôõöÙÚÛÜùúûüÝýÿ";

    /** A letra sem acento de cada letra de {@link #ACCENTED}. */
    private static final String PLAIN = "AAAAAAaaaaaaCcEEEEeeeeIIIIiiiiNnOOOOOoooooUUUUuuuuYyy";

    /** As UFs, em ordem de código. */
    private static final List<StateInfo> STATES;

    /** As UFs, pelo código. */
    private static final Map<Integer, StateInfo> STATE_BY_CODE = new HashMap<>();

    /** Os municípios, em ordem de código. */
    private static final List<Municipality> MUNICIPALITIES;

    /** Os municípios, pelo código. */
    private static final Map<Integer, Municipality> MUNICIPALITY_BY_CODE = new HashMap<>();

    /** O nome de cada município como a busca o compara, na ordem de {@link #MUNICIPALITIES}. */
    private static final List<String> FOLDED_NAMES;

    static {
        List<StateInfo> states = new ArrayList<>();
        for (String line : Data.STATES.split("\n", -1)) {
            if (line.isEmpty()) {
                continue;
            }
            String[] row = line.split("\\|", -1);
            Region region = Region.NORTH;
            for (Region candidate : Region.values()) {
                if (candidate.code().equals(row[3])) {
                    region = candidate;
                }
            }
            StateInfo state = new StateInfo(Integer.parseInt(row[0]), row[1], row[2], region);
            states.add(state);
            STATE_BY_CODE.put(state.code(), state);
        }
        STATES = List.copyOf(states);

        Map<Integer, String> intermediate = new HashMap<>();
        for (String line : Data.INTERMEDIATE_REGIONS.split("\n", -1)) {
            if (!line.isEmpty()) {
                String[] row = line.split("\\|", -1);
                intermediate.put(Integer.parseInt(row[0]), row[1]);
            }
        }
        Map<Integer, String[]> immediate = new HashMap<>();
        for (String line : Data.IMMEDIATE_REGIONS.split("\n", -1)) {
            if (!line.isEmpty()) {
                String[] row = line.split("\\|", -1);
                immediate.put(Integer.parseInt(row[0]), row);
            }
        }

        List<Municipality> municipalities = new ArrayList<>();
        List<String> folded = new ArrayList<>();
        for (String block : Data.MUNICIPALITIES) {
            for (String line : block.split("\n", -1)) {
                if (line.isEmpty()) {
                    continue;
                }
                String[] row = line.split("\\|", -1);
                int code = Integer.parseInt(row[0]);
                String[] region = immediate.get(Integer.parseInt(row[2]));
                int intermediateCode = Integer.parseInt(region[2]);
                Municipality municipality =
                        new Municipality(
                                code,
                                row[1],
                                STATE_BY_CODE.get(code / 100000).uf(),
                                intermediateCode,
                                intermediate.get(intermediateCode),
                                Integer.parseInt(region[0]),
                                region[1]);
                municipalities.add(municipality);
                MUNICIPALITY_BY_CODE.put(code, municipality);
                folded.add(fold(row[1]));
            }
        }
        MUNICIPALITIES = List.copyOf(municipalities);
        FOLDED_NAMES = List.copyOf(folded);
    }

    private Ibge() {}

    /**
     * A UF dada pelo código IBGE ou pela sigla.
     *
     * @param codeOrUf o código ({@code "51"}) ou a sigla, lida por {@link Uf#normalize(String)}
     *     ({@code "MT"}, {@code " mt "}; {@code "M T"} não é UF)
     * @return a UF, ou vazio quando não é uma das 27 (ou é {@code null})
     */
    public static Optional<StateInfo> findState(String codeOrUf) {
        if (codeOrUf == null) {
            return Optional.empty();
        }
        String value = trim(codeOrUf);
        String uf = Uf.normalize(value).orElse("");
        for (StateInfo state : STATES) {
            if (state.uf().equals(uf) || Integer.toString(state.code()).equals(value)) {
                return Optional.of(state);
            }
        }
        return Optional.empty();
    }

    /**
     * A UF dada pelo código IBGE.
     *
     * @param code o código, por exemplo {@code 51}
     * @return a UF, ou vazio quando não é uma das 27
     */
    public static Optional<StateInfo> findState(int code) {
        return findState(Integer.toString(code));
    }

    /**
     * As 27 UFs, em ordem de código IBGE.
     *
     * @return uma lista imutável
     */
    public static List<StateInfo> states() {
        return STATES;
    }

    /**
     * O município de um código IBGE dado como string.
     *
     * @param code o código, por exemplo {@code "5103403"}
     * @return o município, ou vazio quando o código não está na tabela
     */
    public static Optional<Municipality> findMunicipality(String code) {
        String digits = digits(code);
        return digits == null
                ? Optional.empty()
                : Optional.ofNullable(MUNICIPALITY_BY_CODE.get(Integer.parseInt(digits)));
    }

    /**
     * O município de um código IBGE dado como número.
     *
     * @param code o código, por exemplo {@code 5103403}
     * @return o município, ou vazio quando o código não está na tabela
     */
    public static Optional<Municipality> findMunicipality(int code) {
        return findMunicipality(Integer.toString(code));
    }

    /**
     * Todos os municípios, em ordem de código IBGE.
     *
     * @return uma lista imutável
     */
    public static List<Municipality> municipalities() {
        return MUNICIPALITIES;
    }

    /**
     * Os municípios de uma UF, em ordem de código IBGE.
     *
     * @param codeOrUf a UF, como em {@link #findState(String)}; com {@code null}, todos os
     *     municípios
     * @return uma lista imutável; vazia para uma UF desconhecida
     */
    public static List<Municipality> municipalities(String codeOrUf) {
        if (codeOrUf == null) {
            return MUNICIPALITIES;
        }
        Optional<StateInfo> state = findState(codeOrUf);
        if (state.isEmpty()) {
            return List.of();
        }
        int target = state.get().code();
        List<Municipality> list = new ArrayList<>();
        for (Municipality municipality : MUNICIPALITIES) {
            if (municipality.code() / 100000 == target) {
                list.add(municipality);
            }
        }
        return List.copyOf(list);
    }

    /**
     * Os municípios de uma UF dada pelo código IBGE, em ordem de código.
     *
     * @param code o código da UF, por exemplo {@code 51}
     * @return uma lista imutável; vazia para uma UF desconhecida
     */
    public static List<Municipality> municipalities(int code) {
        return municipalities(Integer.toString(code));
    }

    /**
     * Os municípios cujo nome contém {@code name}, sem diferença de acento, caixa ou pontuação
     * ({@code "sao paulo"} acha São Paulo; {@code "d oeste"} acha Alta Floresta D'Oeste). Primeiro
     * o nome igual, depois os que começam pelo texto, depois os que o contêm; em cada grupo, em
     * ordem de código.
     *
     * @param name o texto procurado
     * @return uma lista imutável; vazia para um texto sem letra nem dígito, ou {@code null}
     */
    public static List<Municipality> searchMunicipalities(String name) {
        return search(name, 0);
    }

    /**
     * Como {@link #searchMunicipalities(String)}, só nos municípios de uma UF.
     *
     * @param name o texto procurado
     * @param codeOrUf a UF, como em {@link #findState(String)}; com {@code null}, todas
     * @return uma lista imutável; vazia também para uma UF desconhecida
     */
    public static List<Municipality> searchMunicipalities(String name, String codeOrUf) {
        if (codeOrUf == null) {
            return search(name, 0);
        }
        Optional<StateInfo> state = findState(codeOrUf);
        return state.isEmpty() ? List.of() : search(name, state.get().code());
    }

    /**
     * Como {@link #searchMunicipalities(String)}, só nos municípios da UF de um código IBGE.
     *
     * @param name o texto procurado
     * @param code o código da UF, por exemplo {@code 22}
     * @return uma lista imutável; vazia também para uma UF desconhecida
     */
    public static List<Municipality> searchMunicipalities(String name, int code) {
        return searchMunicipalities(name, Integer.toString(code));
    }

    /**
     * Verdadeiro quando {@code code} é um código de município válido: sete dígitos, os dois
     * primeiros de uma das 27 UFs e o sétimo igual ao dígito verificador da regra do IBGE; ou um
     * código da tabela, que inclui os nove que o IBGE publicou com um dígito fora da regra (como
     * 2201919, Bom Princípio do Piauí). Um código válido pode ainda não estar na tabela: use {@link
     * #findMunicipality(String)} para saber se o município existe.
     *
     * @param code o código, por exemplo {@code "5103403"}
     * @return se o código é válido
     */
    public static boolean isValidMunicipalityCode(String code) {
        String digits = digits(code);
        if (digits == null) {
            return false;
        }
        if (MUNICIPALITY_BY_CODE.containsKey(Integer.parseInt(digits))) {
            return true;
        }
        return STATE_BY_CODE.containsKey(Integer.parseInt(digits.substring(0, 2)))
                && checkDigit(digits) == digits.charAt(6) - '0';
    }

    /**
     * Verdadeiro quando {@code code} é um código de município válido.
     *
     * @param code o código, por exemplo {@code 5103403}
     * @return se o código é válido
     */
    public static boolean isValidMunicipalityCode(int code) {
        return isValidMunicipalityCode(Integer.toString(code));
    }

    /** A busca, em todas as UFs ({@code state} 0) ou numa só. */
    private static List<Municipality> search(String name, int state) {
        String query = name == null ? "" : fold(name);
        if (query.isEmpty()) {
            return List.of();
        }
        List<Municipality> exact = new ArrayList<>();
        List<Municipality> prefix = new ArrayList<>();
        List<Municipality> inside = new ArrayList<>();
        for (int i = 0; i < MUNICIPALITIES.size(); i++) {
            Municipality municipality = MUNICIPALITIES.get(i);
            String folded = FOLDED_NAMES.get(i);
            int at = folded.indexOf(query);
            if (at < 0 || (state != 0 && municipality.code() / 100000 != state)) {
                continue;
            }
            if (folded.equals(query)) {
                exact.add(municipality);
            } else if (at == 0) {
                prefix.add(municipality);
            } else {
                inside.add(municipality);
            }
        }
        exact.addAll(prefix);
        exact.addAll(inside);
        return List.copyOf(exact);
    }

    /** Tira das pontas só o que o {@code trim()} do PHP tira. */
    private static String trim(String value) {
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

    /** Os sete dígitos ASCII de um código de município, ou {@code null} sem essa forma. */
    private static String digits(String code) {
        if (code == null) {
            return null;
        }
        String value = trim(code);
        return CODE.matcher(value).matches() ? value : null;
    }

    /**
     * O dígito verificador de um código de município, pela regra do IBGE: os seis primeiros dígitos
     * com pesos 1, 2, 1, 2, 1, 2; de um produto de dois dígitos somam-se os dígitos; o verificador
     * é o que falta para a soma chegar à dezena seguinte (0 quando ela já é uma dezena).
     */
    private static int checkDigit(String digits) {
        int total = 0;
        for (int i = 0; i < 6; i++) {
            int product = (digits.charAt(i) - '0') * (i % 2 == 0 ? 1 : 2);
            total += product > 9 ? product - 9 : product;
        }
        return (10 - total % 10) % 10;
    }

    /**
     * Prepara um nome para a busca: tira os sinais diacríticos combinantes, troca as letras
     * acentuadas pela letra sem acento, põe em minúscula só as letras ASCII e junta cada trecho de
     * caracteres que não são letra ASCII nem dígito num espaço, sem espaço nas pontas ({@code "Alta
     * Floresta D'Oeste"} vira {@code "alta floresta d oeste"}).
     */
    private static String fold(String value) {
        String unmarked = COMBINING_MARK.matcher(value).replaceAll("");
        StringBuilder out = new StringBuilder(unmarked.length());
        for (int i = 0; i < unmarked.length(); i++) {
            char c = unmarked.charAt(i);
            int accented = ACCENTED.indexOf(c);
            char plain = accented >= 0 ? PLAIN.charAt(accented) : c;
            out.append(plain >= 'A' && plain <= 'Z' ? (char) (plain - 'A' + 'a') : plain);
        }
        return SEPARATOR.matcher(out).replaceAll(" ").trim();
    }
}
