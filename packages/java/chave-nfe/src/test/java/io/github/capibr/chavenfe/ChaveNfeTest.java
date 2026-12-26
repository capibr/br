package io.github.capibr.chavenfe;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.capibr.core.DocumentMeta;
import io.github.capibr.core.ReasonCode;
import io.github.capibr.core.ValidationException;
import io.github.capibr.core.ValidationResult;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ChaveNfeTest {
    /** O exemplo resolvido do MOC (Manual de Orientação do Contribuinte) de NF-e e NFC-e. */
    static final String MOC = "52060433009911002506550120000007800267301615";

    private static ReasonCode reason(String value) {
        return new ChaveNfe(value).validate().reason();
    }

    /**
     * {@code body} (43 caracteres) com o dígito verificador certo, achado testando os dez dígitos.
     */
    static String withDigit(String body) {
        for (int digit = 0; digit <= 9; digit++) {
            String key = body + digit;
            if (new ChaveNfe(key).validate().reason() != ReasonCode.BAD_CHECK_DIGIT
                    || ChaveNfe.parse(key).isPresent()) {
                if (ChaveNfe.isValid(key)) {
                    return key;
                }
            }
        }
        throw new AssertionError("no check digit for " + body);
    }

    @Test
    void validatesTheWorkedExampleOfTheMoc() {
        assertTrue(ChaveNfe.isValid(MOC));
        assertFalse(ChaveNfe.isValid("1"));
        assertEquals(
                new ValidationResult(
                        true,
                        null,
                        MOC,
                        DocumentMeta.builder().uf("GO").type("nfe").isAlphanumeric(false).build()),
                ChaveNfe.validate(MOC));
    }

    @Test
    void removesEachSeparator() {
        for (String sep : List.of("\t", "\n", "\u000B", "\f", "\r", " ", ".", "/", "-")) {
            String value =
                    MOC.substring(0, 4) + sep + MOC.substring(4, 20) + sep + MOC.substring(20);
            assertEquals(MOC, ChaveNfe.strip(value), sep);
        }
    }

    @Test
    void keepsAnyOtherCharacter() {
        for (String other : List.of("_", ",", "\\", "\0", "\u00a0", "\ufeff", "\u2028")) {
            String value = MOC.substring(0, 43) + other;
            assertEquals(value, ChaveNfe.strip(value), other);
        }
    }

    @Test
    void uppercasesAsciiLettersOnly() {
        assertEquals("AZ", ChaveNfe.strip("az"));
        assertEquals("AZ@[`{", ChaveNfe.strip("AZ@[`{"));
        assertEquals("é", ChaveNfe.strip("é"));
        assertEquals("ß", ChaveNfe.strip("ß"));
        assertEquals("ı", ChaveNfe.strip("ı"));
    }

    @Test
    void countsTheLengthInUtf8Bytes() {
        assertEquals(ReasonCode.INVALID_FORMAT, reason(MOC.substring(0, 42) + "é"));
        assertEquals(ReasonCode.WRONG_LENGTH, reason(MOC.substring(0, 43) + "é"));
        assertEquals(ReasonCode.INVALID_FORMAT, reason(MOC.substring(0, 41) + "€"));
        assertEquals(ReasonCode.INVALID_FORMAT, reason(MOC.substring(0, 40) + "😀"));
        assertEquals(ReasonCode.WRONG_LENGTH, reason(MOC.substring(0, 41) + "😀"));
        assertEquals(ReasonCode.INVALID_FORMAT, reason(MOC.substring(0, 41) + "\ud800"));
        assertEquals(ReasonCode.INVALID_FORMAT, reason(MOC.substring(0, 41) + "\ude00"));
        assertEquals(ReasonCode.WRONG_LENGTH, reason(MOC.substring(0, 42) + "\ud800"));
        assertEquals(ReasonCode.WRONG_LENGTH, reason(MOC.substring(0, 43)));
        assertEquals(ReasonCode.WRONG_LENGTH, reason(MOC + "0"));
    }

    @Test
    void utf8LengthCountsEachCharacter() {
        assertEquals(0, ChaveNfe.utf8Length(""));
        assertEquals(1, ChaveNfe.utf8Length("\u007f"));
        assertEquals(2, ChaveNfe.utf8Length("\u0080"));
        assertEquals(2, ChaveNfe.utf8Length("\u07ff"));
        assertEquals(3, ChaveNfe.utf8Length("\u0800"));
        assertEquals(3, ChaveNfe.utf8Length("\uffff"));
        assertEquals(4, ChaveNfe.utf8Length("\ud83d\ude00"));
        assertEquals(5, ChaveNfe.utf8Length("\ud83d\ude00a"));
        assertEquals(3, ChaveNfe.utf8Length("\ud83d"));
        assertEquals(4, ChaveNfe.utf8Length("\ud83da"));
        assertEquals(6, ChaveNfe.utf8Length("\ude00\ud83d"));
        assertEquals(6, ChaveNfe.utf8Length("\ude00\ude00"));
        assertEquals(6, ChaveNfe.utf8Length("\ud83d\ud83d"));
        assertEquals(5, ChaveNfe.utf8Length("\ud83d\u00e9"));
    }

    @Test
    void validateOrFailThrowsTheReason() {
        assertDoesNotThrow(() -> new ChaveNfe(MOC).validateOrFail());
        ValidationException e =
                assertThrows(ValidationException.class, () -> new ChaveNfe("123").validateOrFail());
        assertEquals("chave-nfe", e.document());
        assertEquals(ReasonCode.WRONG_LENGTH, e.reason());
    }

    @Test
    void honoursTheListsAndParseReadsTheKeyItself() {
        assertEquals(
                ReasonCode.DENIED,
                new ChaveNfe(MOC).denyList(List.of(ChaveNfe.format(MOC))).validate().reason());
        assertEquals(ReasonCode.DENIED, new ChaveNfe(MOC).denyList(MOC).validate().reason());
        assertEquals("GO", new ChaveNfe(MOC).denyList(MOC).parse().orElseThrow().uf());
        ChaveNfe allowed = new ChaveNfe("abc").allowList(List.of("ABC"));
        assertEquals(ValidationResult.success("ABC"), allowed.validate());
        assertEquals(Optional.empty(), allowed.parse());
        assertEquals(
                ValidationResult.success("ABC"), new ChaveNfe("abc").allowList("a.b.c").validate());
    }

    @Test
    void listMethodsReturnTheKey() {
        ChaveNfe key = new ChaveNfe(MOC);
        assertSame(key, key.denyList(List.of("1")));
        assertSame(key, key.denyList("1"));
        assertSame(key, key.allowList(List.of("1")));
        assertSame(key, key.allowList("1"));
    }

    @Test
    void reportsInvalidFormatForNull() {
        assertEquals(ReasonCode.INVALID_FORMAT, reason(null));
        assertEquals(Optional.empty(), ChaveNfe.parse(null));
    }

    @Test
    void masksOnly44LettersAndDigits() {
        assertEquals(
                "5206 0433 0099 1100 2506 5501 2000 0007 8002 6730 1615",
                ChaveNfe.format(MOC.toLowerCase(java.util.Locale.ROOT)));
        assertEquals(
                "5206 0433 0099 1100 2506 5501 2000 0007 8002 6730 1615",
                new ChaveNfe(MOC).format());
        assertEquals(MOC.substring(0, 43), ChaveNfe.format(MOC.substring(0, 43)));
        assertEquals(MOC.substring(0, 43) + "_", ChaveNfe.format(MOC.substring(0, 43) + "_"));
        assertEquals(MOC + "0", ChaveNfe.format(MOC + "0"));
        assertEquals("_" + MOC, ChaveNfe.format("_" + MOC));
        assertEquals(
                "ABCD EFGH IJKL MNOP QRST UVWX YZ01 2345 6789 ABCD EFGH",
                ChaveNfe.format("ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789ABCDEFGH"));
    }

    @Test
    void checksEachPart() {
        // Letras só no corpo do CNPJ.
        assertEquals(ReasonCode.INVALID_FORMAT, reason("A" + MOC.substring(1)));
        assertEquals(
                ReasonCode.INVALID_FORMAT, reason(MOC.substring(0, 5) + "A" + MOC.substring(6)));
        assertEquals(
                ReasonCode.INVALID_FORMAT, reason(MOC.substring(0, 18) + "A" + MOC.substring(19)));
        assertEquals(ReasonCode.INVALID_FORMAT, reason(MOC.substring(0, 43) + "A"));
        assertEquals(
                ReasonCode.BAD_CHECK_DIGIT, reason(MOC.substring(0, 6) + "A" + MOC.substring(7)));
        assertEquals(
                ReasonCode.BAD_CHECK_DIGIT, reason(MOC.substring(0, 17) + "A" + MOC.substring(18)));
        // Um estado desconhecido.
        assertEquals(ReasonCode.UNKNOWN_UF, reason("10" + MOC.substring(2)));
        assertEquals(ReasonCode.UNKNOWN_UF, reason("34" + MOC.substring(2)));
        // O mês.
        assertEquals(
                ReasonCode.INVALID_FORMAT, reason(MOC.substring(0, 4) + "00" + MOC.substring(6)));
        assertEquals(
                ReasonCode.INVALID_FORMAT, reason(MOC.substring(0, 4) + "13" + MOC.substring(6)));
        assertEquals(
                ReasonCode.BAD_CHECK_DIGIT, reason(MOC.substring(0, 4) + "01" + MOC.substring(6)));
        assertEquals(
                ReasonCode.BAD_CHECK_DIGIT, reason(MOC.substring(0, 4) + "12" + MOC.substring(6)));
        // O modelo.
        assertEquals(
                ReasonCode.INVALID_FORMAT, reason(MOC.substring(0, 20) + "56" + MOC.substring(22)));
        assertEquals(
                ReasonCode.INVALID_FORMAT, reason(MOC.substring(0, 20) + "01" + MOC.substring(22)));
        // O dígito verificador.
        assertEquals(ReasonCode.BAD_CHECK_DIGIT, reason(MOC.substring(0, 43) + "4"));
    }

    @Test
    void computesTheCheckDigitWithEveryWeightAndBothSpecialRemainders() {
        int zero = 0;
        int one = 0;
        for (int i = 0; i < 400; i++) {
            String key = ChaveNfe.generate(i % 2 == 0 ? "55" : "65");
            assertTrue(ChaveNfe.isValid(key), key);
            for (int digit = 0; digit <= 9; digit++) {
                String other = key.substring(0, 43) + digit;
                if (digit != key.charAt(43) - '0') {
                    assertEquals(ReasonCode.BAD_CHECK_DIGIT, reason(other), other);
                }
            }
            if (key.charAt(43) == '0') {
                zero++;
            }
            one += key.charAt(43) == '1' ? 1 : 0;
        }
        assertTrue(zero > 0 && one > 0);
    }

    @Test
    void readsTheIssuerAsACnpjOrACpf() {
        ChaveNfeInfo cnpj = ChaveNfe.parse(MOC).orElseThrow();
        assertEquals(IssuerType.CNPJ, cnpj.issuerType());
        assertEquals("33009911002506", cnpj.issuer());
        String cpf = withDigit("3519010005299822472555001000000001100000001");
        ChaveNfeInfo person = ChaveNfe.parse(cpf).orElseThrow();
        assertEquals(IssuerType.CPF, person.issuerType());
        assertEquals("52998224725", person.issuer());
        assertEquals("cpf", person.toMap().get("issuerType"));
        // Nem um CNPJ nem 000 seguido de um CPF.
        String neither = "3519010015299822472555001000000001100000001";
        for (int digit = 0; digit <= 9; digit++) {
            assertFalse(ChaveNfe.isValid(neither + digit));
        }
        String badCpf = "3519010005299822472655001000000001100000001";
        for (int digit = 0; digit <= 9; digit++) {
            assertFalse(ChaveNfe.isValid(badCpf + digit));
        }
    }

    @Test
    void decodesEveryField() {
        ChaveNfeInfo info = ChaveNfe.parse(MOC).orElseThrow();
        assertEquals(
                new ChaveNfeInfo(
                        "GO",
                        "52",
                        2006,
                        4,
                        "33009911002506",
                        IssuerType.CNPJ,
                        "55",
                        "NF-e",
                        "nfe",
                        "012",
                        "000000780",
                        "0",
                        null,
                        null,
                        "26730161",
                        "5"),
                info);
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("uf", "GO");
        map.put("ufCode", "52");
        map.put("year", 2006);
        map.put("month", 4);
        map.put("issuer", "33009911002506");
        map.put("issuerType", "cnpj");
        map.put("model", "55");
        map.put("modelName", "NF-e");
        map.put("modelType", "nfe");
        map.put("series", "012");
        map.put("number", "000000780");
        map.put("emissionType", "0");
        map.put("site", null);
        map.put("issuerKind", null);
        map.put("numericCode", "26730161");
        map.put("checkDigit", "5");
        assertEquals(map, info.toMap());
        assertEquals(List.copyOf(map.keySet()), List.copyOf(info.toMap().keySet()));
        assertThrows(UnsupportedOperationException.class, () -> info.toMap().put("x", 1));
    }

    @Test
    void readsTheSiteAndTheIssuerKindOfEachLayout() {
        String body = "520604330099110025";
        String seven = withDigit(body + "06" + "62" + "012000000780" + "1" + "2" + "3456789");
        ChaveNfeInfo nfcom = ChaveNfe.parse(seven).orElseThrow();
        assertEquals("NFCom", nfcom.modelName());
        assertEquals("2", nfcom.site());
        assertNull(nfcom.issuerKind());
        assertEquals("3456789", nfcom.numericCode());
        String six = withDigit(body + "06" + "99" + "012000000780" + "1" + "2" + "3" + "456789");
        ChaveNfeInfo dce = ChaveNfe.parse(six).orElseThrow();
        assertEquals("DC-e", dce.modelName());
        assertEquals("dce", ChaveNfe.validate(six).meta().type());
        assertEquals("2", dce.issuerKind());
        assertEquals("3", dce.site());
        assertEquals("456789", dce.numericCode());
        assertEquals("1", dce.emissionType());
    }

    @Test
    void namesEveryModel() {
        String[][] models = {
            {"55", "NF-e", "nfe"},
            {"57", "CT-e", "cte"},
            {"58", "MDF-e", "mdfe"},
            {"62", "NFCom", "nfcom"},
            {"63", "BP-e", "bpe"},
            {"64", "GTV-e", "gtve"},
            {"65", "NFC-e", "nfce"},
            {"66", "NF3e", "nf3e"},
            {"67", "CT-e OS", "cteos"},
            {"75", "NFAg", "nfag"},
            {"76", "NFGas", "nfgas"},
            {"99", "DC-e", "dce"}
        };
        for (String[] model : models) {
            String key = ChaveNfe.generate(model[0]);
            ChaveNfeInfo info = ChaveNfe.parse(key).orElseThrow();
            assertEquals(model[0], info.model());
            assertEquals(model[1], info.modelName());
            assertEquals(model[2], info.modelType());
            assertEquals(model[2], ChaveNfe.validate(key).meta().type());
        }
    }

    @Test
    void decodesTheStateOfEachOfThe27IbgeCodes() {
        String[] pairs = {
            "11", "RO", "12", "AC", "13", "AM", "14", "RR", "15", "PA", "16", "AP", "17", "TO",
            "21", "MA", "22", "PI", "23", "CE", "24", "RN", "25", "PB", "26", "PE", "27", "AL",
            "28", "SE", "29", "BA", "31", "MG", "32", "ES", "33", "RJ", "35", "SP", "41", "PR",
            "42", "SC", "43", "RS", "50", "MS", "51", "MT", "52", "GO", "53", "DF"
        };
        for (int i = 0; i < pairs.length; i += 2) {
            String key = withDigit(pairs[i] + MOC.substring(2, 43));
            assertEquals(pairs[i + 1], ChaveNfe.parse(key).orElseThrow().uf(), pairs[i]);
            assertEquals(pairs[i + 1], ChaveNfe.validate(key).meta().uf());
            assertEquals(pairs[i], ChaveNfe.parse(key).orElseThrow().ufCode());
        }
    }

    @Test
    void reportsAnAlphanumericIssuer() {
        String key = ChaveNfe.generateAlphanumeric();
        assertTrue(ChaveNfe.validate(key).meta().isAlphanumeric(), key);
        assertFalse(ChaveNfe.validate(MOC).meta().isAlphanumeric());
    }

    @Test
    void issuerTypeCodes() {
        assertEquals("cnpj", IssuerType.CNPJ.code());
        assertEquals("cpf", IssuerType.CPF.code());
        assertEquals("cnpj", IssuerType.CNPJ.toString());
        assertEquals("cpf", IssuerType.CPF.toString());
    }
}
