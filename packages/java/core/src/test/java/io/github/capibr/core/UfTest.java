package io.github.capibr.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class UfTest {
    @Test
    void listsTheStatesAndTheFederalDistrictInAlphabeticalOrder() {
        List<String> sorted = new ArrayList<>(Uf.ALL);
        sorted.sort(null);
        assertEquals(27, Uf.ALL.size());
        assertEquals(sorted, Uf.ALL);
        assertEquals("AC", Uf.ALL.get(0));
        assertEquals("TO", Uf.ALL.get(26));
        assertTrue(Uf.ALL.contains("DF"));
    }

    @Test
    void acceptsEveryUfInAnyCase() {
        for (String uf : Uf.ALL) {
            assertEquals(Optional.of(uf), Uf.normalize(uf));
            assertEquals(Optional.of(uf), Uf.normalize(uf.toLowerCase(Locale.ROOT)));
        }
    }

    @Test
    void trimsThePhpTrimSetAndUppercasesAsciiLetters() {
        assertEquals(Optional.of("SP"), Uf.normalize(" Sp "));
        assertEquals(Optional.of("DF"), Uf.normalize("\t df\n"));
        assertEquals(Optional.of("MT"), Uf.normalize("\0mt\0"));
        assertEquals(Optional.of("RJ"), Uf.normalize("\u000BRJ\r"));
        assertEquals(Optional.of("BA"), Uf.normalize("  \t\n\r\0\u000Bba\u000B\0\r\n\t  "));
        assertEquals(Optional.of("SP"), Uf.normalize("sP"));
    }

    @Test
    void rejectsAValueThatNamesNoState() {
        String[] values = {
            null,
            "",
            " ",
            " \t\n\r\0\u000B",
            "\fSP",
            "SP\f",
            "S P",
            "S\u00A0P",
            "\u00A0SP",
            "SP\u2003",
            "\uFEFFSP",
            "\uFF33\uFF30",
            "\u017Fp",
            "XX",
            "S",
            "SPP",
            "SP1",
            "São Paulo",
            "@P",
            "[P",
            "`p",
            "{p",
        };
        for (String value : values) {
            assertEquals(Optional.empty(), Uf.normalize(value), String.valueOf(value));
        }
    }
}
