package io.github.capibr.ibge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class IbgeTest {
    private static final Municipality CUIABA =
            new Municipality(5103403, "Cuiabá", "MT", 5101, "Cuiabá", 510001, "Cuiabá");

    private static final StateInfo MT = new StateInfo(51, "MT", "Mato Grosso", Region.CENTER_WEST);

    /** O dígito verificador pela regra do IBGE, escrito de novo aqui para conferir a tabela. */
    private static int ruleDigit(String firstSix) {
        int total = 0;
        for (int i = 0; i < firstSix.length(); i++) {
            int product = (firstSix.charAt(i) - '0') * (i % 2 == 0 ? 1 : 2);
            total += product / 10 + product % 10;
        }
        return (10 - total % 10) % 10;
    }

    private static List<Integer> codes(List<Municipality> list) {
        return list.stream().map(Municipality::code).toList();
    }

    @Test
    void listsThe27StatesInCodeOrderWithTheirRegion() {
        List<StateInfo> states = Ibge.states();
        assertEquals(27, states.size());
        assertEquals(new StateInfo(11, "RO", "Rondônia", Region.NORTH), states.get(0));
        assertEquals(
                new StateInfo(53, "DF", "Distrito Federal", Region.CENTER_WEST), states.get(26));
        List<Region> byDigit =
                List.of(
                        Region.NORTH,
                        Region.NORTHEAST,
                        Region.SOUTHEAST,
                        Region.SOUTH,
                        Region.CENTER_WEST);
        for (StateInfo state : states) {
            assertEquals(byDigit.get(state.code() / 10 - 1), state.region(), state.uf());
        }
        assertThrows(UnsupportedOperationException.class, () -> states.add(MT));
    }

    @Test
    void regionCodesAreTheIbgeNames() {
        assertEquals("Norte", Region.NORTH.code());
        assertEquals("Nordeste", Region.NORTHEAST.code());
        assertEquals("Sudeste", Region.SOUTHEAST.code());
        assertEquals("Sul", Region.SOUTH.code());
        assertEquals("Centro-Oeste", Region.CENTER_WEST.toString());
    }

    @ParameterizedTest
    @ValueSource(strings = {"MT", "51", "  51  ", "\0\u000B51\t\r\n ", "  mt  ", "mT"})
    void findsAStateByCodeOrAbbreviation(String value) {
        assertEquals(Optional.of(MT), Ibge.findState(value));
    }

    @Test
    void findsAStateByIntegerCode() {
        assertEquals(Optional.of(MT), Ibge.findState(51));
        assertEquals(Optional.empty(), Ibge.findState(10));
    }

    @ParameterizedTest
    @ValueSource(strings = {"5 1", "051", "51 1", "MTT", "M", "1", "", "X51", "51X"})
    void rejectsWhatNamesNoState(String value) {
        assertEquals(Optional.empty(), Ibge.findState(value));
    }

    @Test
    void rejectsNull() {
        assertEquals(Optional.empty(), Ibge.findState(null));
        assertEquals(Optional.empty(), Ibge.findMunicipality(null));
        assertFalse(Ibge.isValidMunicipalityCode(null));
        assertEquals(List.of(), Ibge.searchMunicipalities(null));
        assertEquals(List.of(), Ibge.searchMunicipalities(null, "MT"));
    }

    @Test
    void toMapGivesTheTypeScriptKeys() {
        assertEquals(
                Map.of(
                        "code",
                        53,
                        "uf",
                        "DF",
                        "name",
                        "Distrito Federal",
                        "region",
                        "Centro-Oeste"),
                Ibge.findState("DF").orElseThrow().toMap());
        assertEquals(
                List.of("code", "uf", "name", "region"),
                List.copyOf(Ibge.findState("DF").orElseThrow().toMap().keySet()));
        Map<String, Object> brasilia = Ibge.findMunicipality(5300108).orElseThrow().toMap();
        assertEquals(
                List.of(
                        "code",
                        "name",
                        "uf",
                        "intermediateRegionCode",
                        "intermediateRegionName",
                        "immediateRegionCode",
                        "immediateRegionName"),
                List.copyOf(brasilia.keySet()));
        assertEquals(
                List.of(
                        5300108,
                        "Brasília",
                        "DF",
                        5301,
                        "Distrito Federal",
                        530001,
                        "Distrito Federal"),
                List.copyOf(brasilia.values()));
        assertThrows(UnsupportedOperationException.class, () -> brasilia.put("x", 1));
        assertThrows(
                UnsupportedOperationException.class,
                () -> Ibge.findState("DF").orElseThrow().toMap().put("x", 1));
    }

    @ParameterizedTest
    @ValueSource(strings = {"5103403", "  5103403  ", "\0\u000B5103403\t\r\n "})
    void findsAMunicipalityByItsCode(String value) {
        assertEquals(Optional.of(CUIABA), Ibge.findMunicipality(value));
    }

    @Test
    void findsAMunicipalityByIntegerCode() {
        assertEquals(Optional.of(CUIABA), Ibge.findMunicipality(5103403));
        assertEquals("Alta Floresta D'Oeste", Ibge.findMunicipality(1100015).orElseThrow().name());
        assertEquals(Optional.empty(), Ibge.findMunicipality(5103404));
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "5103404",
                "510340",
                "51034030",
                "5103 403",
                "5103403x",
                "X5103403",
                "",
                "5103403\n0"
            })
    void rejectsWhatIsNotACodeInTheTable(String value) {
        assertEquals(Optional.empty(), Ibge.findMunicipality(value));
    }

    @Test
    void resolvesEveryMunicipalityToItsStateAndRegions() {
        List<Municipality> all = Ibge.municipalities();
        assertEquals(5571, all.size());
        assertEquals(1100015, all.get(0).code());
        assertEquals(5300108, all.get(5570).code());
        int previous = 0;
        for (Municipality m : all) {
            assertTrue(m.code() > previous);
            previous = m.code();
            assertEquals(Ibge.findState(m.code() / 100000).orElseThrow().uf(), m.uf());
            assertEquals(m.code() / 100000, m.intermediateRegionCode() / 100);
            assertEquals(m.code() / 100000, m.immediateRegionCode() / 10000);
            assertFalse(m.intermediateRegionName().isEmpty());
            assertFalse(m.immediateRegionName().isEmpty());
            assertEquals(Optional.of(m), Ibge.findMunicipality(m.code()));
        }
        assertThrows(UnsupportedOperationException.class, () -> all.add(CUIABA));
    }

    @Test
    void splitsTheMunicipalitiesAmongTheStates() {
        int total = 0;
        for (StateInfo state : Ibge.states()) {
            total += Ibge.municipalities(state.uf()).size();
        }
        assertEquals(5571, total);
        assertEquals(
                List.of("Brasília"),
                Ibge.municipalities("DF").stream().map(Municipality::name).toList());
        assertEquals(142, Ibge.municipalities("MT").size());
        assertEquals(645, Ibge.municipalities("SP").size());
        assertEquals(853, Ibge.municipalities("MG").size());
        assertThrows(
                UnsupportedOperationException.class, () -> Ibge.municipalities("DF").add(CUIABA));
    }

    @Test
    void followsTheCheckDigitRuleButForNineCodes() {
        List<Integer> exceptions =
                Ibge.municipalities().stream()
                        .map(Municipality::code)
                        .filter(code -> {
                            String text = Integer.toString(code);
                            return ruleDigit(text.substring(0, 6)) != text.charAt(6) - '0';
                        })
                        .toList();
        assertEquals(
                List.of(
                        2201919, 2201988, 2202251, 2611533, 3117836, 3152131, 4305871, 5203939,
                        5203962),
                exceptions);
    }

    @Test
    void acceptsAmongTheTenLastDigitsTheTableOneAndTheRuleOne() {
        Set<Integer> known = new HashSet<>(codes(Ibge.municipalities()));
        for (Municipality m : Ibge.municipalities()) {
            String prefix = Integer.toString(m.code()).substring(0, 6);
            for (int digit = 0; digit <= 9; digit++) {
                String code = prefix + digit;
                boolean expected =
                        known.contains(Integer.parseInt(code)) || digit == ruleDigit(prefix);
                assertEquals(expected, Ibge.isValidMunicipalityCode(code), code);
            }
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"00", "10", "18", "20", "30", "34", "36", "40", "44", "49", "54", "99"})
    void needsTheCodeOfAStateInTheFirstTwoDigits(String uf) {
        String prefix = uf + "0000";
        assertFalse(Ibge.isValidMunicipalityCode(prefix + ruleDigit(prefix)));
    }

    @Test
    void readsOnlySevenAsciiDigitsTrimmedAsTrimTrims() {
        assertTrue(Ibge.isValidMunicipalityCode("510000" + ruleDigit("510000")));
        assertTrue(Ibge.isValidMunicipalityCode("  5103403  "));
        assertTrue(Ibge.isValidMunicipalityCode(5103403));
        assertFalse(Ibge.isValidMunicipalityCode(5103404));
        for (String value :
                List.of(
                        "51034039",
                        "95103403",
                        "5103403x",
                        "x5103403",
                        "51 03403",
                        "5103403\n9",
                        "X5103403")) {
            assertFalse(Ibge.isValidMunicipalityCode(value), value);
        }
    }

    @Test
    void municipalitiesTakesTheStateByCodeOrAbbreviation() {
        assertEquals(5571, Ibge.municipalities((String) null).size());
        assertEquals(Ibge.municipalities("MT"), Ibge.municipalities(51));
        assertEquals(Ibge.municipalities("mt"), Ibge.municipalities(" 51 "));
        assertEquals(List.of(), Ibge.municipalities("XX"));
        assertEquals(List.of(), Ibge.municipalities(10));
    }

    @Test
    void searchPutsExactNamesFirstThenPrefixesThenTheRest() {
        assertEquals(
                List.of(
                        "São Paulo",
                        "São Paulo de Olivença",
                        "São Paulo do Potengi",
                        "São Paulo das Missões"),
                Ibge.searchMunicipalities("São Paulo").stream().map(Municipality::name).toList());
        assertThrows(
                UnsupportedOperationException.class,
                () -> Ibge.searchMunicipalities("cuiaba").add(CUIABA));
    }

    @ParameterizedTest
    @ValueSource(
            strings = {"Cuiabá", "cuiaba", "CUIABA", "  cuiabá!  ", "Cuiaba\u0301", "-cuiaba-"})
    void searchIgnoresAccentsCaseAndPunctuation(String query) {
        assertEquals(List.of(5103403), codes(Ibge.searchMunicipalities(query)));
    }

    @Test
    void searchJoinsSeparators() {
        assertEquals(List.of(1100015), codes(Ibge.searchMunicipalities("alta floresta d'oeste")));
        assertEquals(List.of(1100015), codes(Ibge.searchMunicipalities("alta  floresta  d oeste")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "!!!", "'", "\u0301", "\u00d7", "\uff43\uff55"})
    void searchGivesNothingForAQueryWithoutLettersOrDigits(String query) {
        assertEquals(List.of(), Ibge.searchMunicipalities(query));
    }

    @Test
    void searchKeepsAnUnknownLetterAsASeparator() {
        assertEquals(
                codes(Ibge.searchMunicipalities("cuiab")),
                codes(Ibge.searchMunicipalities("cuiab\u00e6")));
    }

    @Test
    void searchLowercasesEveryAsciiLetter() {
        assertEquals(
                codes(Ibge.searchMunicipalities("abcdefghijklmnopqrstuvwxyz")),
                codes(Ibge.searchMunicipalities("ABCDEFGHIJKLMNOPQRSTUVWXYZ")));
        assertEquals(List.of(2114007), codes(Ibge.searchMunicipalities("ZE DOCA")));
        assertEquals(
                codes(Ibge.searchMunicipalities("ze")), codes(Ibge.searchMunicipalities("ZE")));
        assertEquals(codes(Ibge.searchMunicipalities("a")), codes(Ibge.searchMunicipalities("A")));
    }

    @Test
    void searchFiltersByState() {
        assertEquals(List.of(2201903), codes(Ibge.searchMunicipalities("bom jesus", "PI")));
        assertEquals(
                Ibge.searchMunicipalities("bom jesus", "PI"),
                Ibge.searchMunicipalities("bom jesus", 22));
        assertEquals(
                Ibge.searchMunicipalities("bom jesus"),
                Ibge.searchMunicipalities("bom jesus", (String) null));
        assertEquals(List.of(), Ibge.searchMunicipalities("bom jesus", "XX"));
        assertEquals(List.of(), Ibge.searchMunicipalities("", "XX"));
    }
}
