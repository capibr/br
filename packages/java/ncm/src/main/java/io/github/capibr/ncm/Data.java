package io.github.capibr.ncm;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/** A Tabela NCM embutida, lida uma vez dos recursos {@code table.tsv} e {@code history.tsv}. */
final class Data {
    /** O início do histórico embutido: a entrada em vigor da NCM 2022. */
    static final String HISTORY_START = "2022-04-01";

    /** Os tamanhos de código dos níveis acima do subitem: capítulo, posição, subposições e item. */
    private static final int[] LEVELS = {2, 4, 5, 6, 7};

    private static final Pattern TAB = Pattern.compile("\t");

    /** As letras que a busca lê em minúsculas e sem o acento, e a letra de cada uma. */
    private static final String FOLD_FROM =
            "ABCDEFGHIJKLMNOPQRSTUVWXYZÀÁÂÃÄÅàáâãäåÇçÈÉÊËẼèéêëẽÌÍÎÏìíîïÑñÒÓÔÕÖòóôõöÙÚÛÜùúûüÝýÿ";

    private static final String FOLD_TO =
            "abcdefghijklmnopqrstuvwxyzaaaaaaaaaaaacceeeeeeeeeeiiiiiiiinnoooooooooouuuuuuuuyyy";

    /**
     * Uma linha da tabela.
     *
     * @param description a descrição do item
     * @param startDate o início da vigência, {@code yyyy-mm-dd}
     */
    record Row(String description, String startDate) {}

    /**
     * Um período encerrado de um código.
     *
     * @param start o primeiro dia, {@code yyyy-mm-dd}
     * @param end o último dia, {@code yyyy-mm-dd}
     */
    record Period(String start, String end) {}

    /** As linhas da tabela pelo código, em ordem de código. */
    static final Map<String, Row> ROWS = rows(resource("table.tsv"));

    /** Os períodos encerrados de cada código de oito dígitos, em ordem de data. */
    static final Map<String, List<Period>> PERIODS = periods(resource("history.tsv"));

    /**
     * Os códigos de oito dígitos, em ordem de código, cada um com o texto em que a busca procura.
     */
    static final Map<String, String> LEAVES = leaves(ROWS);

    private Data() {}

    /** O texto de um recurso deste pacote. */
    static String resource(String name) {
        return read(Data.class.getResourceAsStream(name));
    }

    /** O texto UTF-8 de um fluxo, que é fechado no fim. */
    static String read(InputStream in) {
        try (InputStream stream = in) {
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** As linhas de um texto TSV, sem as do cabeçalho (as que começam com {@code #}). */
    private static List<String[]> lines(String text) {
        return text.lines()
                .filter(line -> !line.startsWith("#"))
                .map(line -> TAB.splitAsStream(line).toArray(String[]::new))
                .toList();
    }

    /** As linhas da tabela: código, descrição e, quando não é 2022-04-01, o início da vigência. */
    static Map<String, Row> rows(String text) {
        Map<String, Row> rows = new LinkedHashMap<>();
        for (String[] fields : lines(text)) {
            rows.put(fields[0], new Row(fields[1], fields.length == 3 ? fields[2] : HISTORY_START));
        }
        return Collections.unmodifiableMap(rows);
    }

    /** Os períodos encerrados: código, início e fim. */
    static Map<String, List<Period>> periods(String text) {
        Map<String, List<Period>> periods = new LinkedHashMap<>();
        for (String[] fields : lines(text)) {
            periods.computeIfAbsent(fields[0], code -> new ArrayList<>())
                    .add(new Period(fields[1], fields[2]));
        }
        periods.replaceAll((code, list) -> List.copyOf(list));
        return Collections.unmodifiableMap(periods);
    }

    /** O texto de busca de cada código de oito dígitos: a descrição e as dos itens acima dele. */
    static Map<String, String> leaves(Map<String, Row> rows) {
        Map<String, String> leaves = new LinkedHashMap<>();
        for (Map.Entry<String, Row> entry : rows.entrySet()) {
            String code = entry.getKey();
            if (code.length() == 8) {
                // A busca lê a descrição do código e as dos itens acima dele, menos a do capítulo.
                StringBuilder text = new StringBuilder();
                for (String up : ancestors(code, rows)) {
                    if (up.length() > 2) {
                        text.append(rows.get(up).description()).append('\n');
                    }
                }
                text.append(entry.getValue().description());
                leaves.put(code, fold(text.toString()));
            }
        }
        return Collections.unmodifiableMap(leaves);
    }

    /** Os códigos da tabela acima de um código, do capítulo para baixo. */
    static List<String> ancestors(String code) {
        return ancestors(code, ROWS);
    }

    private static List<String> ancestors(String code, Map<String, Row> rows) {
        List<String> found = new ArrayList<>();
        for (int size : LEVELS) {
            if (size < code.length() && rows.containsKey(code.substring(0, size))) {
                found.add(code.substring(0, size));
            }
        }
        return found;
    }

    /** Verdadeiro quando {@code day} cai num dos períodos, com as duas pontas incluídas. */
    static boolean inPeriods(List<Period> periods, String day) {
        for (Period period : periods) {
            if (period.start().compareTo(day) <= 0 && day.compareTo(period.end()) <= 0) {
                return true;
            }
        }
        return false;
    }

    /**
     * O texto como a busca o compara: letras ASCII em minúsculas, as letras acentuadas do português
     * (e as do Latin-1) sem o acento e sem os acentos combinantes (U+0300 a U+036F); o resto fica
     * como está.
     */
    static String fold(String text) {
        StringBuilder folded = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c < '\u0300' || c > '\u036f') {
                int at = FOLD_FROM.indexOf(c);
                folded.append(at < 0 ? c : FOLD_TO.charAt(at));
            }
        }
        return folded.toString();
    }
}
