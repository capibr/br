package io.github.capibr.cfop;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A Tabela de CFOP (Código Fiscal de Operações e Prestações) do Informe Técnico 2023.002 do Portal
 * da NF-e: consulta, vigência, formatação e busca sem acentos.
 *
 * <p>A tabela vem da planilha oficial, gerada por {@code scripts/data/cfop.py} na raiz do
 * repositório. Um código é lido como número ({@code 5102}) ou como string: o primeiro dígito (1, 2,
 * 3, 5, 6 ou 7), um ponto opcional e mais três dígitos ASCII, com espaços em branco ASCII opcionais
 * nas pontas ({@code " 5.102 "}).
 */
public final class Cfop {
    /** Um CFOP como pode ser digitado, lido com {@link Matcher#matches()}. */
    private static final Pattern SHAPE =
            Pattern.compile("[\\t\\n\\x0B\\f\\r ]*([1235-7])\\.?([0-9]{3})[\\t\\n\\x0B\\f\\r ]*");

    /** Um termo de busca: o que fica entre os espaços em branco ASCII. */
    private static final Pattern TERM = Pattern.compile("[^\\t\\n\\x0B\\f\\r ]+");

    /** Uma data {@code yyyy-mm-dd}, só com dígitos ASCII, lida com {@link Matcher#matches()}. */
    private static final Pattern ISO_DATE = Pattern.compile("([0-9]{4})-([0-9]{2})-([0-9]{2})");

    /** As letras acentuadas que a busca reconhece, cada uma na mesma posição da sua letra base. */
    private static final String ACCENTED = "ÁÀÂÃÄáàâãäÉÈÊËéèêëÍÌÎÏíìîïÓÒÔÕÖóòôõöÚÙÛÜúùûüÇçÑñ";

    private static final String BASE = "aaaaaaaaaaeeeeeeeeiiiiiiiioooooooooouuuuuuuuccnn";

    /** As entradas pelo código de quatro dígitos. */
    private static final Map<String, CfopInfo> BY_CODE = new HashMap<>();

    /** O título e a descrição de cada entrada, já dobrados para a busca, na ordem da tabela. */
    private static final List<String> HAYSTACKS = new ArrayList<>();

    static {
        for (CfopInfo entry : Table.ALL) {
            BY_CODE.put(entry.code(), entry);
            HAYSTACKS.add(fold(entry.title() + "\n" + entry.description()));
        }
    }

    private Cfop() {}

    /**
     * A entrada de um código dado como string, em vigor ou não.
     *
     * @param code o código, como {@code "5102"} ou {@code "5.102"}
     * @return a entrada, ou vazio quando o código não está na tabela (ou é {@code null})
     */
    public static Optional<CfopInfo> find(String code) {
        return Optional.ofNullable(BY_CODE.get(normalize(code)));
    }

    /**
     * A entrada de um código dado como número, em vigor ou não.
     *
     * @param code o código, como {@code 5102}
     * @return a entrada, ou vazio quando o código não está na tabela
     */
    public static Optional<CfopInfo> find(int code) {
        return find(Integer.toString(code));
    }

    /**
     * Verdadeiro quando o código está na tabela e em vigor hoje, no fuso horário padrão.
     *
     * @param code o código, lido como em {@link #find(String)}
     * @return se está em vigor hoje
     */
    public static boolean isValid(String code) {
        return isValid(code, LocalDate.now(ZoneId.systemDefault()));
    }

    /**
     * Verdadeiro quando o código está na tabela e em vigor hoje, no fuso horário padrão.
     *
     * @param code o código como número
     * @return se está em vigor hoje
     */
    public static boolean isValid(int code) {
        return isValid(Integer.toString(code));
    }

    /**
     * Verdadeiro quando o código está na tabela e em vigor na data: do início ao fim de vigência,
     * os dois dias incluídos.
     *
     * @param code o código, lido como em {@link #find(String)}
     * @param date a data de referência
     * @return se está em vigor na data
     * @throws IllegalArgumentException quando {@code date} é {@code null} ou o seu ano está fora de
     *     1 a 9999, mesmo quando o código não está na tabela
     */
    public static boolean isValid(String code, LocalDate date) {
        LocalDate day = checkDate(date);
        return find(code).map(entry -> inForce(entry, day)).orElse(false);
    }

    /**
     * Verdadeiro quando o código está na tabela e em vigor na data.
     *
     * @param code o código como número
     * @param date a data de referência
     * @return se está em vigor na data
     * @throws IllegalArgumentException como em {@link #isValid(String, LocalDate)}
     */
    public static boolean isValid(int code, LocalDate date) {
        return isValid(Integer.toString(code), date);
    }

    /**
     * Verdadeiro quando o código está na tabela e em vigor na data {@code yyyy-mm-dd}.
     *
     * @param code o código, lido como em {@link #find(String)}
     * @param date a data de referência, {@code yyyy-mm-dd}
     * @return se está em vigor na data
     * @throws IllegalArgumentException quando {@code date} é {@code null}, não tem a forma {@code
     *     yyyy-mm-dd} ou não é um dia do calendário, mesmo quando o código não está na tabela
     */
    public static boolean isValid(String code, String date) {
        return isValid(code, parseDate(date));
    }

    /**
     * Verdadeiro quando o código está na tabela e em vigor na data {@code yyyy-mm-dd}.
     *
     * @param code o código como número
     * @param date a data de referência, {@code yyyy-mm-dd}
     * @return se está em vigor na data
     * @throws IllegalArgumentException como em {@link #isValid(String, String)}
     */
    public static boolean isValid(int code, String date) {
        return isValid(Integer.toString(code), date);
    }

    /**
     * O código com o ponto depois do primeiro dígito ({@code "5102"} dá {@code "5.102"}). Formata
     * pela forma, esteja o código na tabela ou não.
     *
     * @param code o código como string
     * @return o código formatado, ou vazio quando o valor não tem a forma de um CFOP
     */
    public static Optional<String> format(String code) {
        return Optional.ofNullable(normalize(code))
                .map(key -> key.charAt(0) + "." + key.substring(1));
    }

    /**
     * O código com o ponto depois do primeiro dígito.
     *
     * @param code o código como número
     * @return o código formatado, ou vazio quando o valor não tem a forma de um CFOP
     */
    public static Optional<String> format(int code) {
        return format(Integer.toString(code));
    }

    /**
     * As entradas cujo título ou descrição contém todos os termos da busca, em ordem crescente de
     * código. Os termos são separados por espaços em branco ASCII; a comparação ignora acentos e
     * caixa ({@code "COMBUSTIVEIS armazenagem"} acha {@code "Entrada de combustíveis ou
     * lubrificantes para armazenagem."}).
     *
     * @param text a busca
     * @return as entradas, numa lista imutável; vazia para uma busca sem termos ou {@code null}
     */
    public static List<CfopInfo> search(String text) {
        List<String> terms = new ArrayList<>();
        Matcher match = TERM.matcher(text == null ? "" : fold(text));
        while (match.find()) {
            terms.add(match.group());
        }
        if (terms.isEmpty()) {
            return List.of();
        }
        List<CfopInfo> found = new ArrayList<>();
        for (int i = 0; i < Table.ALL.size(); i++) {
            if (holdsAll(HAYSTACKS.get(i), terms)) {
                found.add(Table.ALL.get(i));
            }
        }
        return List.copyOf(found);
    }

    /**
     * Todas as entradas da Tabela de CFOP, em vigor ou não, em ordem crescente de código.
     *
     * @return as entradas, numa lista imutável
     */
    public static List<CfopInfo> all() {
        return Table.ALL;
    }

    /** Verdadeiro quando a entrada está em vigor no dia, do início ao fim, os dois incluídos. */
    static boolean inForce(CfopInfo entry, LocalDate day) {
        return !day.isBefore(entry.startDate())
                && (entry.endDate() == null || !day.isAfter(entry.endDate()));
    }

    /**
     * O texto como a busca o compara: sem marcas combinantes (U+0300 a U+036F), com as letras ASCII
     * em minúsculas e cada letra acentuada da lista trocada pela sua letra base. Nada mais muda,
     * então o resultado é o mesmo em toda linguagem.
     */
    static String fold(String text) {
        StringBuilder out = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            int index = ACCENTED.indexOf(c);
            if (index >= 0) {
                out.append(BASE.charAt(index));
            } else if (c >= 'A' && c <= 'Z') {
                out.append((char) (c - 'A' + 'a'));
            } else if (c < '\u0300' || c > '\u036f') {
                // Uma marca combinante (U+0300 a U+036F) sai; o resto fica como está.
                out.append(c);
            }
        }
        return out.toString();
    }

    /** Verdadeiro quando o texto contém todos os termos. */
    private static boolean holdsAll(String haystack, List<String> terms) {
        for (String term : terms) {
            if (!haystack.contains(term)) {
                return false;
            }
        }
        return true;
    }

    /** Os quatro dígitos de um código digitado, ou {@code null} quando ele não tem a forma. */
    private static String normalize(String code) {
        if (code == null) {
            return null;
        }
        Matcher match = SHAPE.matcher(code);
        return match.matches() ? match.group(1) + match.group(2) : null;
    }

    /** Confere a data de referência: não nula e com o ano de 1 a 9999. */
    private static LocalDate checkDate(LocalDate date) {
        if (date == null) {
            throw new IllegalArgumentException("Expected a yyyy-mm-dd string or a LocalDate.");
        }
        int year = date.getYear();
        if (year < 1 || year > 9999) {
            throw new IllegalArgumentException(
                    "The year must be between 1 and 9999, got " + year + ".");
        }
        return date;
    }

    /** Lê uma data do calendário {@code yyyy-mm-dd}. */
    private static LocalDate parseDate(String value) {
        if (value == null) {
            throw new IllegalArgumentException("Expected a yyyy-mm-dd string or a LocalDate.");
        }
        Matcher match = ISO_DATE.matcher(value);
        if (!match.matches()) {
            throw new IllegalArgumentException(
                    "Expected a date as yyyy-mm-dd, got \"" + value + "\".");
        }
        int year = Integer.parseInt(match.group(1));
        int month = Integer.parseInt(match.group(2));
        int day = Integer.parseInt(match.group(3));
        if (year < 1 || month < 1 || month > 12 || day < 1 || day > daysInMonth(year, month)) {
            throw new IllegalArgumentException(value + " is not a calendar date.");
        }
        return LocalDate.of(year, month, day);
    }

    /** Quantos dias tem o mês no calendário gregoriano proléptico. */
    private static int daysInMonth(int year, int month) {
        return LocalDate.of(year, month, 1).lengthOfMonth();
    }
}
