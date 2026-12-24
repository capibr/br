package io.github.capibr.ncm;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A Nomenclatura Comum do Mercosul (NCM): a tabela vigente embutida e as vigências desde
 * 2022-04-01.
 *
 * <p>Métodos estáticos que espelham as funções de TypeScript ({@code isValid}, {@code find}, {@code
 * format}, {@code chapter}, {@code search} e {@code isValidOn}); um valor que lá é {@code T | null}
 * aqui é um {@link Optional}. Um código vai só em dígitos ({@code "01012100"}) ou com os pontos da
 * tabela ({@code "0101.21.00"}), com o que o {@code trim()} do PHP tira nas pontas (espaço,
 * tabulação, quebra de linha, retorno de carro, NUL e tabulação vertical); um capítulo tem 2
 * dígitos e os outros níveis, de 4 a 8.
 */
public final class Ncm {
    /** Um código só em dígitos: 2 (capítulo) ou de 4 a 8 dígitos (posição a subitem). */
    private static final Pattern DIGITS = Pattern.compile("[0-9]{2}|[0-9]{4,8}");

    /** Os caracteres que o trim() do PHP tira das pontas. */
    private static final Pattern EDGES =
            Pattern.compile("^[ \\t\\n\\r\\x00\\x0B]+|[ \\t\\n\\r\\x00\\x0B]+\\z");

    /** Os espaços em branco ASCII que separam as palavras da busca. */
    private static final Pattern SPACE = Pattern.compile("[\\t\\n\\x0B\\f\\r ]");

    private static final Pattern ISO_DATE = Pattern.compile("([0-9]{4})-([0-9]{2})-([0-9]{2})");

    /** Quantos códigos {@link #search(String)} devolve no máximo. */
    private static final int DEFAULT_LIMIT = 20;

    private Ncm() {}

    /**
     * Verdadeiro quando {@code code} é um código de oito dígitos (subitem) da tabela vigente: o
     * código que vai na nota fiscal.
     *
     * @param code só dígitos ({@code "01012100"}) ou com os pontos da tabela ({@code
     *     "0101.21.00"}); {@code null} dá {@code false}
     * @return se o código está na tabela
     */
    public static boolean isValid(String code) {
        String digits = normalize(code);
        return digits.length() == 8 && Data.ROWS.containsKey(digits);
    }

    /**
     * O item da tabela vigente, de qualquer nível (capítulo, posição, subposição, item ou subitem),
     * com a descrição, o início da vigência e os itens acima dele.
     *
     * @param code só dígitos ({@code "01012100"}, {@code "0101"}) ou com os pontos da tabela
     *     ({@code "0101.21.00"}, {@code "0101.2"})
     * @return o item, ou vazio quando o código não está na tabela
     */
    public static Optional<NcmInfo> find(String code) {
        String digits = normalize(code);
        return Data.ROWS.containsKey(digits) ? Optional.of(info(digits)) : Optional.empty();
    }

    /**
     * O código com os pontos da tabela ({@code "0101.21.00"}, {@code "0101.2"}). Não consulta a
     * tabela: formata também um código que não existe.
     *
     * @param code o código, só em dígitos ou já com os pontos
     * @return o código formatado, ou vazio quando o valor não tem a forma de um código da NCM
     */
    public static Optional<String> format(String code) {
        String digits = normalize(code);
        return digits.isEmpty() ? Optional.empty() : Optional.of(mask(digits));
    }

    /**
     * O capítulo (os dois primeiros dígitos) de um código com a forma de um código da NCM. Não
     * confere se o código inteiro existe.
     *
     * @param code o código, de qualquer nível
     * @return o capítulo, ou vazio quando a forma não é de código ou o capítulo não está na tabela
     *     (como {@code 77})
     */
    public static Optional<NcmItem> chapter(String code) {
        String digits = normalize(code);
        String chapter = digits.substring(0, Math.min(2, digits.length()));
        return Data.ROWS.containsKey(chapter) ? Optional.of(item(chapter)) : Optional.empty();
    }

    /**
     * Os até 20 códigos de oito dígitos que têm todas as palavras de {@code text}, como em {@link
     * #search(String, int)}.
     *
     * @param text as palavras procuradas
     * @return os códigos encontrados, em ordem de código
     */
    public static List<NcmInfo> search(String text) {
        return search(text, DEFAULT_LIMIT);
    }

    /**
     * Os códigos de oito dígitos cuja descrição, somada às dos itens acima dele (menos a do
     * capítulo), contém todas as palavras de {@code text}, em ordem de código, até {@code limit}
     * deles. A comparação ignora a caixa e os acentos; as palavras são separadas por espaços em
     * branco ASCII. Um texto sem palavras (ou {@code null}) dá a lista vazia.
     *
     * @param text as palavras procuradas
     * @param limit quantos códigos devolver no máximo, um inteiro positivo
     * @return os códigos encontrados, em ordem de código (uma lista imutável)
     * @throws IllegalArgumentException quando {@code limit} é menor que 1
     */
    public static List<NcmInfo> search(String text, int limit) {
        if (limit < 1) {
            throw new IllegalArgumentException(
                    "The limit must be a positive integer, got " + limit + ".");
        }
        List<String> words = words(text);
        List<NcmInfo> found = new ArrayList<>();
        for (Map.Entry<String, String> leaf : Data.LEAVES.entrySet()) {
            if (containsAll(leaf.getValue(), words)) {
                found.add(info(leaf.getKey()));
                if (found.size() == limit) {
                    break;
                }
            }
        }
        return List.copyOf(found);
    }

    /**
     * Verdadeiro quando {@code code} era um código de oito dígitos em vigor na data: pela tabela
     * vigente (a partir do início da vigência de cada código) ou pelo histórico, que começa em
     * 2022-04-01.
     *
     * @param code o código, só em dígitos ou com os pontos da tabela
     * @param date a data
     * @return se o código estava em vigor
     * @throws IllegalArgumentException quando {@code date} é {@code null}, é anterior a 2022-04-01,
     *     que o histórico embutido não cobre, ou tem ano depois de 9999
     */
    public static boolean isValidOn(String code, LocalDate date) {
        return isValidOn(code, date == null ? null : date.toString());
    }

    /**
     * Como {@link #isValidOn(String, LocalDate)}, com a data como {@code yyyy-mm-dd}.
     *
     * @param code o código, só em dígitos ou com os pontos da tabela
     * @param date a data do calendário como {@code yyyy-mm-dd}
     * @return se o código estava em vigor
     * @throws IllegalArgumentException quando {@code date} é {@code null}, não é uma data do
     *     calendário {@code yyyy-mm-dd} ou é anterior a 2022-04-01
     */
    public static boolean isValidOn(String code, String date) {
        String day = parseDate(date);
        String digits = normalize(code);
        if (digits.length() != 8) {
            return false;
        }
        Data.Row row = Data.ROWS.get(digits);
        if (row != null && row.startDate().compareTo(day) <= 0) {
            return true;
        }
        List<Data.Period> periods = Data.PERIODS.get(digits);
        return periods != null && Data.inPeriods(periods, day);
    }

    /**
     * Lê um código como foi digitado. Devolve os dígitos, ou {@code ""} quando o valor não tem a
     * forma de um código da NCM ({@code ""} não é código da tabela).
     */
    private static String normalize(String value) {
        if (value == null) {
            return "";
        }
        String text = EDGES.matcher(value).replaceAll("");
        String digits = text.replace(".", "");
        if (!DIGITS.matcher(digits).matches()) {
            return "";
        }
        return text.equals(digits) || text.equals(mask(digits)) ? digits : "";
    }

    /** O código com os pontos da tabela: 0101, 0101.2, 0101.21, 0101.21.1, 0101.21.00. */
    private static String mask(String digits) {
        if (digits.length() <= 4) {
            return digits;
        }
        String heading =
                digits.substring(0, 4) + "." + digits.substring(4, Math.min(6, digits.length()));
        return digits.length() <= 6 ? heading : heading + "." + digits.substring(6);
    }

    private static NcmItem item(String code) {
        return new NcmItem(code, mask(code), Data.ROWS.get(code).description());
    }

    private static NcmInfo info(String code) {
        Data.Row row = Data.ROWS.get(code);
        return new NcmInfo(
                code,
                mask(code),
                row.description(),
                LocalDate.parse(row.startDate()),
                Data.ancestors(code).stream().map(Ncm::item).toList());
    }

    /** As palavras da busca, separadas por espaços em branco ASCII. */
    private static List<String> words(String text) {
        return text == null
                ? List.of()
                : SPACE.splitAsStream(Data.fold(text)).filter(word -> !word.isEmpty()).toList();
    }

    /** Verdadeiro quando o texto tem todas as palavras; um texto sem palavras não acha nada. */
    private static boolean containsAll(String haystack, List<String> words) {
        if (words.isEmpty()) {
            return false;
        }
        for (String word : words) {
            if (!haystack.contains(word)) {
                return false;
            }
        }
        return true;
    }

    /** Lê uma data {@code yyyy-mm-dd} do calendário, de 2022-04-01 em diante. */
    private static String parseDate(String value) {
        if (value == null) {
            throw new IllegalArgumentException("Expected a yyyy-mm-dd string or a LocalDate.");
        }
        Matcher match = ISO_DATE.matcher(value);
        if (!match.matches()) {
            throw new IllegalArgumentException(
                    "Expected a date as yyyy-mm-dd, got \"" + value + "\".");
        }
        if (value.compareTo(Data.HISTORY_START) < 0) {
            throw new IllegalArgumentException(
                    "The history starts on " + Data.HISTORY_START + ", got " + value + ".");
        }
        try {
            return LocalDate.of(
                            Integer.parseInt(match.group(1)),
                            Integer.parseInt(match.group(2)),
                            Integer.parseInt(match.group(3)))
                    .toString();
        } catch (DateTimeException e) {
            throw new IllegalArgumentException(value + " is not a calendar date.", e);
        }
    }
}
