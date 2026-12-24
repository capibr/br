package io.github.capibr.cfop;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

/** A tabela embutida: contagens e linhas conhecidas da fonte. */
class TableTest {
    private static long count(Predicate<CfopInfo> pick) {
        return Table.ALL.stream().filter(pick).count();
    }

    @Test
    void hasThe619Entries() {
        assertEquals(619, Table.ALL.size());
        Map<Character, Integer> byDigit = new TreeMap<>();
        for (CfopInfo entry : Table.ALL) {
            byDigit.merge(entry.code().charAt(0), 1, Integer::sum);
        }
        assertEquals(Map.of('1', 131, '2', 125, '3', 32, '5', 154, '6', 149, '7', 28), byDigit);
    }

    @Test
    void countsTheIndicators() {
        assertEquals(585, count(CfopInfo::allowedInNfe));
        assertEquals(15, count(CfopInfo::communication));
        assertEquals(23, count(CfopInfo::transport));
        assertEquals(105, count(CfopInfo::goodsReturn));
        assertEquals(64, count(CfopInfo::shipmentReturn));
        assertEquals(18, count(CfopInfo::annulment));
        assertEquals(52, count(CfopInfo::shipment));
        assertEquals(16, count(entry -> entry.fuelIndicator() == 1));
        assertEquals(47, count(entry -> entry.fuelIndicator() == 2));
        assertEquals(63, count(CfopInfo::fuel));
        assertEquals(72, count(CfopInfo::ibsCbsOnlyTaxpayer));
        assertEquals(0, count(entry -> entry.endDate() != null));
        assertEquals(59, count(entry -> !entry.startDate().equals(LocalDate.of(2006, 1, 1))));
    }

    @Test
    void keepsEachEntryConsistent() {
        for (CfopInfo entry : Table.ALL) {
            String code = entry.code();
            assertEquals(code.charAt(0) + "." + code.substring(1), entry.formatted());
            CfopDirection direction =
                    code.charAt(0) < '5' ? CfopDirection.ENTRY : CfopDirection.EXIT;
            assertEquals(direction, entry.direction(), code);
            assertEquals(entry.fuelIndicator() != 0, entry.fuel(), code);
        }
    }
}
