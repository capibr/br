package io.github.capibr.ie;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class StateEnumTest {
    private static Optional<StateEnum> resolve(String state) {
        return StateEnum.resolve(state);
    }

    private static Optional<StateEnum> sp() {
        return Optional.of(StateEnum.SP);
    }

    @Test
    void holdsThe27IbgeCodes() {
        Map<String, Integer> codes = new LinkedHashMap<>();
        for (StateEnum state : StateEnum.values()) {
            codes.put(state.name(), state.code());
        }
        Map<String, Integer> expected = new LinkedHashMap<>();
        String[] ufs = {
            "RO", "AC", "AM", "RR", "PA", "AP", "TO", "MA", "PI", "CE", "RN", "PB", "PE", "AL",
            "SE", "BA", "MG", "ES", "RJ", "SP", "PR", "SC", "RS", "MS", "MT", "GO", "DF"
        };
        int[] ibge = {
            11, 12, 13, 14, 15, 16, 17, 21, 22, 23, 24, 25, 26, 27, 28, 29, 31, 32, 33, 35, 41, 42,
            43, 50, 51, 52, 53
        };
        for (int i = 0; i < ufs.length; i++) {
            expected.put(ufs[i], ibge[i]);
        }
        assertEquals(expected, codes);
    }

    @Test
    void resolvesEveryStateByCodeAndName() {
        for (StateEnum state : StateEnum.values()) {
            assertEquals(Optional.of(state), StateEnum.resolve(state.code()));
            assertEquals(Optional.of(state), resolve(Integer.toString(state.code())));
            assertEquals(Optional.of(state), resolve("0" + state.code()));
            assertEquals(Optional.of(state), resolve(state.name()));
            assertEquals(
                    Optional.of(state), resolve(state.name().toLowerCase(java.util.Locale.ROOT)));
        }
    }

    @Test
    void resolvesATrimmedString() {
        assertEquals(sp(), resolve(" \t\n\r\0\u000Bsp \t\n\r\0\u000B"));
        assertEquals(sp(), resolve(" 35\n"));
        // Só o que o trim() de PHP remove: o avanço de página e os espaços Unicode ficam.
        assertEquals(Optional.empty(), resolve("\fSP"));
        assertEquals(Optional.empty(), resolve("\u00a0SP"));
        assertEquals(Optional.empty(), resolve("35\u00a0"));
        assertEquals("", StateEnum.trim(" \t\n\r\0\u000B"));
        assertEquals("a b", StateEnum.trim("\0a b\u000B"));
    }

    @Test
    void uppercasesAsciiLettersOnly() {
        assertEquals(sp(), resolve("sP"));
        assertEquals(Optional.of(StateEnum.AC), resolve("ac"));
        assertEquals(Optional.of(StateEnum.TO), resolve("tO"));
        assertEquals(Optional.empty(), resolve("\u017fp")); // s longo: toUpperCase() dá "S"
        assertEquals(Optional.empty(), resolve("`P"));
        assertEquals(Optional.empty(), resolve("{P"));
    }

    @Test
    void readsAsciiDigitsOnlyAsACode() {
        assertEquals(Optional.empty(), resolve("\u0663\u0665")); // 35 em dígitos arábico-índicos
        assertEquals(Optional.empty(), resolve("\uff13\uff15")); // 35 em largura total
        assertEquals(sp(), resolve("0".repeat(5000) + "35"));
        assertEquals(Optional.empty(), resolve("0"));
        assertEquals(Optional.empty(), resolve("00"));
        assertEquals(Optional.empty(), resolve("350"));
        assertEquals(Optional.empty(), resolve("3".repeat(5000)));
    }

    @Test
    void namesNoStateForAnythingElse() {
        for (String state :
                new String[] {"XX", "", "S P", "name", "values", "+35", "-35", "3.5", "SP1"}) {
            assertEquals(Optional.empty(), resolve(state), state);
        }
        assertEquals(Optional.empty(), resolve(null));
        for (int code : new int[] {0, 1, 99, -35, 350, 10, 54}) {
            assertEquals(Optional.empty(), StateEnum.resolve(code), Integer.toString(code));
        }
    }
}
