package io.github.capibr.ddd;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class DddTest {
    @Test
    void readsACodeAsTyped() {
        DddInfo sp = Ddd.info("11").orElseThrow();
        assertEquals("11", sp.ddd());
        assertEquals("SP", sp.uf());
        assertEquals(List.of("SP"), sp.ufs());
        assertEquals("São Paulo", sp.cities().get(0));
        for (String typed : List.of(" 11 ", "(11)", "011", "( 0 1 1 )", "\t11\n", "\u000B11\f\r")) {
            assertEquals(Optional.of(sp), Ddd.info(typed), typed);
        }
        assertEquals(Optional.of(sp), Ddd.info(11));
        assertTrue(Ddd.isValid("11"));
        assertTrue(Ddd.isValid(11));
        assertTrue(Ddd.isValid(99));
        assertFalse(Ddd.isValid(10));
        assertFalse(Ddd.isValid(-11));
        assertFalse(Ddd.isValid(111));
        assertFalse(Ddd.isValid("10"));
    }

    @Test
    void rejectsWhatIsNotShapedLikeACode() {
        for (String value :
                List.of(
                        "",
                        "1",
                        "111",
                        "0011",
                        "1a",
                        "+55",
                        "\u00a011",
                        "11.",
                        "1-1",
                        "\uff11\uff11")) {
            assertEquals(Optional.empty(), Ddd.info(value), value);
        }
        assertEquals(Optional.empty(), Ddd.info(null));
        assertFalse(Ddd.isValid(null));
    }

    @Test
    void listsTheCodesOfAState() {
        assertEquals(List.of("61", "62", "64"), Ddd.byUf("GO"));
        assertEquals(List.of("61"), Ddd.byUf("DF"));
        assertEquals(List.of("68"), Ddd.byUf("ac"));
        assertEquals(List.of("63"), Ddd.byUf(" to\0"));
        assertEquals(List.of(), Ddd.byUf(" t o "));
        assertEquals(List.of(), Ddd.byUf("\fTO"));
        assertEquals(List.of("98", "99"), Ddd.byUf("\tMa\u000B"));
        assertEquals(List.of("27", "28"), Ddd.byUf("es"));
        assertEquals(List.of(), Ddd.byUf("XX"));
        assertEquals(List.of(), Ddd.byUf(""));
        assertEquals(List.of(), Ddd.byUf(null));
        assertEquals(List.of(), Ddd.byUf("\u017fp"));
        assertEquals(List.of(), Ddd.byUf("S\u00a0P"));
        assertThrows(UnsupportedOperationException.class, () -> Ddd.byUf("SP").add("00"));
    }

    @Test
    void listsEveryCodeInAscendingOrder() {
        List<DddInfo> all = Ddd.all();
        assertEquals(67, all.size());
        List<String> codes = new ArrayList<>();
        for (DddInfo entry : all) {
            codes.add(entry.ddd());
            assertSame(entry, Ddd.info(entry.ddd()).orElseThrow());
        }
        List<String> sorted = new ArrayList<>(codes);
        sorted.sort(null);
        assertEquals(sorted, codes);
        assertThrows(UnsupportedOperationException.class, () -> all.add(all.get(0)));
    }

    @Test
    void infoIsImmutable() {
        List<String> ufs = new ArrayList<>(List.of("SP"));
        DddInfo info = new DddInfo("11", "SP", ufs, List.of("São Paulo"));
        ufs.add("RJ");
        assertEquals(List.of("SP"), info.ufs());
        assertThrows(UnsupportedOperationException.class, () -> info.cities().add("x"));
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("ddd", "11");
        map.put("uf", "SP");
        map.put("ufs", List.of("SP"));
        map.put("cities", List.of("São Paulo"));
        assertEquals(map, info.toMap());
        assertEquals(List.copyOf(map.keySet()), List.copyOf(info.toMap().keySet()));
        assertThrows(UnsupportedOperationException.class, () -> info.toMap().put("x", 1));
    }
}
