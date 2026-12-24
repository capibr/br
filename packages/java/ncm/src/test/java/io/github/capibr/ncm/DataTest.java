package io.github.capibr.ncm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class DataTest {
    @Test
    void readsEveryRowInCodeOrderWithTheStartDateOr20220401() {
        List<String> codes = new ArrayList<>(Data.ROWS.keySet());
        assertEquals("2022-04-01", Data.HISTORY_START);
        assertEquals(new Data.Row("Animais vivos.", "2022-04-01"), Data.ROWS.get("01"));
        assertEquals("01", codes.get(0));
        assertEquals("97069000", codes.get(codes.size() - 1));
        assertEquals(codes.stream().sorted().toList(), codes);
        assertEquals(new Data.Row("Com miudezas", "2023-04-01"), Data.ROWS.get("02071210"));
        assertEquals("2026-11-01", Data.ROWS.get("38249983").startDate());
    }

    @Test
    void readsTheEndedPeriodsOfEachCodeInDateOrder() {
        assertEquals(
                List.of(
                        new Data.Period("2022-04-01", "2024-03-31"),
                        new Data.Period("2024-04-01", "2026-01-31")),
                Data.PERIODS.get("29309051"));
        assertEquals(
                List.of(new Data.Period("2022-04-01", "2023-03-31")), Data.PERIODS.get("02071200"));
        assertFalse(Data.PERIODS.containsKey("01012100"));
        assertThrows(
                UnsupportedOperationException.class,
                () -> Data.PERIODS.get("02071200").add(new Data.Period("a", "b")));
    }

    @Test
    void parsesTheTsvTextSkippingTheHeader() {
        String table = "# cabeçalho\n#\n01\tAnimais vivos.\n0101\tCavalos\t2024-01-01\n";
        assertEquals(
                Map.of(
                        "01", new Data.Row("Animais vivos.", "2022-04-01"),
                        "0101", new Data.Row("Cavalos", "2024-01-01")),
                Data.rows(table));
        assertEquals(
                Map.of("01012100", List.of(new Data.Period("2022-04-01", "2023-01-31"))),
                Data.periods("# x\n01012100\t2022-04-01\t2023-01-31\n"));
    }

    @Test
    void keepsTheParsedPeriodsImmutable() {
        List<Data.Period> periods =
                Data.periods("01012100\t2022-04-01\t2023-01-31\n").get("01012100");
        assertThrows(UnsupportedOperationException.class, () -> periods.add(periods.get(0)));
    }

    @Test
    void buildsTheSearchTextOfEach8DigitCodeFromTheGivenRows() {
        Map<String, Data.Row> rows = new LinkedHashMap<>();
        rows.put("01", new Data.Row("Animais VIVOS.", "2022-04-01"));
        rows.put("0101", new Data.Row("Cavalos, vivos.", "2022-04-01"));
        rows.put("01012", new Data.Row("Cavalos:", "2022-04-01"));
        rows.put("01012100", new Data.Row("Reprodutores de raça pura", "2022-04-01"));
        rows.put("0102291", new Data.Row("Para reprodução", "2022-04-01"));
        rows.put("04090000", new Data.Row("Mel natural.", "2023-01-01"));
        Map<String, String> leaves = Data.leaves(rows);
        assertEquals(List.of("01012100", "04090000"), List.copyOf(leaves.keySet()));
        assertEquals(
                "cavalos, vivos.\ncavalos:\nreprodutores de raca pura", leaves.get("01012100"));
        assertEquals("mel natural.", leaves.get("04090000"));
        assertThrows(UnsupportedOperationException.class, leaves::clear);
    }

    @Test
    void tellsWhetherADayFallsInAPeriodBothEndsIncluded() {
        List<Data.Period> periods =
                List.of(
                        new Data.Period("2023-01-01", "2023-06-30"),
                        new Data.Period("2024-04-01", "2026-01-31"));
        assertFalse(Data.inPeriods(periods, "2022-12-31"));
        assertTrue(Data.inPeriods(periods, "2023-01-01"));
        assertTrue(Data.inPeriods(periods, "2023-06-30"));
        assertFalse(Data.inPeriods(periods, "2023-07-01"));
        assertFalse(Data.inPeriods(periods, "2024-03-31"));
        assertTrue(Data.inPeriods(periods, "2024-04-01"));
        assertFalse(Data.inPeriods(periods, "2026-02-01"));
        assertFalse(Data.inPeriods(List.of(), "2024-04-01"));
    }

    @Test
    void findsTheRowsAboveACodeFromTheChapterDown() {
        assertEquals(List.of("01", "0101", "01012"), Data.ancestors("01012100"));
        assertEquals(
                List.of("01", "0102", "01022", "010229", "0102291"), Data.ancestors("01022911"));
        assertEquals(List.of("04"), Data.ancestors("04090000"));
        assertEquals(List.of("01"), Data.ancestors("0101"));
        assertEquals(List.of(), Data.ancestors("01"));
    }

    @Test
    void keepsTheTextEach8DigitCodeIsSearchedInWithoutTheChapter() {
        assertEquals(10516, Data.LEAVES.size());
        assertTrue(Data.LEAVES.keySet().stream().allMatch(code -> code.length() == 8));
        assertEquals("01012100", Data.LEAVES.keySet().iterator().next());
        assertEquals(
                "cavalos, asininos e muares, vivos.\ncavalos:\nreprodutores de raca pura",
                Data.LEAVES.get("01012100"));
        assertEquals("mel natural.", Data.LEAVES.get("04090000"));
    }

    @Test
    void foldLowercasesAsciiAndTakesTheAccentOffTheLatin1Letters() {
        assertEquals("abcdefghijklmnopqrstuvwxyz", Data.fold("ABCDEFGHIJKLMNOPQRSTUVWXYZ"));
        assertEquals("aaaaaaaaaaaa", Data.fold("ÀÁÂÃÄÅàáâãäå"));
        assertEquals("cc", Data.fold("Çç"));
        assertEquals("eeeeeeeeee", Data.fold("ÈÉÊËẼèéêëẽ"));
        assertEquals("iiiiiiii", Data.fold("ÌÍÎÏìíîï"));
        assertEquals("nn", Data.fold("Ññ"));
        assertEquals("oooooooooo", Data.fold("ÒÓÔÕÖòóôõö"));
        assertEquals("uuuuuuuu", Data.fold("ÙÚÛÜùúûü"));
        assertEquals("yyy", Data.fold("Ýýÿ"));
    }

    @Test
    void foldDropsTheCombiningMarksFromU0300ToU036fOnly() {
        StringBuilder marks = new StringBuilder();
        for (char c = '\u0300'; c <= '\u036f'; c++) {
            marks.append(c);
        }
        assertEquals("eaoc", Data.fold("e\u0301a\u0300o\u0303c\u0327"));
        assertEquals("ab", Data.fold("a" + marks + "b"));
        assertEquals("a\u02ffb\u0370c", Data.fold("a\u02ffb\u0370c"));
    }

    @Test
    void foldKeepsEverythingElse() {
        assertEquals("abc 123 .,;:-/()", Data.fold("abc 123 .,;:-/()"));
        assertEquals("ßÆæØøÐÞ×÷µ°ºª³ΩΣЖ", Data.fold("ßÆæØøÐÞ×÷µ°ºª³ΩΣЖ"));
        assertEquals("\uD835\uDC00\u00a0\t", Data.fold("\uD835\uDC00\u00a0\t"));
        assertEquals("", Data.fold(""));
    }

    @Test
    void readsAResourceAndClosesTheStream() {
        boolean[] closed = {false};
        InputStream in =
                new ByteArrayInputStream("ação".getBytes(StandardCharsets.UTF_8)) {
                    @Override
                    public void close() {
                        closed[0] = true;
                    }
                };
        assertEquals("ação", Data.read(in));
        assertTrue(closed[0]);
        assertTrue(Data.resource("history.tsv").startsWith("# Gerado por scripts/data/ncm.mjs."));
    }

    @Test
    void wrapsAnIoErrorWhileReading() {
        IOException cause = new IOException("boom");
        InputStream in =
                new InputStream() {
                    @Override
                    public int read() throws IOException {
                        throw cause;
                    }

                    @Override
                    public int read(byte[] buffer, int offset, int length) throws IOException {
                        throw cause;
                    }
                };
        UncheckedIOException error = assertThrows(UncheckedIOException.class, () -> Data.read(in));
        assertSame(cause, error.getCause());
    }
}
