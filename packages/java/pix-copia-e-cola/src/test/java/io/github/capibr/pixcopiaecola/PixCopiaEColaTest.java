package io.github.capibr.pixcopiaecola;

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
import io.github.capibr.pix.PixKeyType;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class PixCopiaEColaTest {
    /** Os exemplos estático e dinâmico do Manual de Padrões para Iniciação do Pix. */
    static final String STATIC =
            "00020126580014br.gov.bcb.pix0136123e4567-e12b-12d1-a456-4266554400005204000053039865802BR5913Fulano de Tal6008BRASILIA62070503***63041D3D";

    static final String DYNAMIC =
            "00020101021226700014br.gov.bcb.pix2548pix.example.com/8b3da2f39a4140d1a91abd93113bd4415204000053039865802BR5913Fulano de Tal6008BRASILIA62070503***630464E4";

    static final String KEY = "123e4567-e12b-12d1-a456-426655440000";

    static PixCopiaEColaOptions base() {
        return PixCopiaEColaOptions.of(KEY, "Fulano de Tal", "BRASILIA");
    }

    private static ReasonCode reason(String value) {
        return new PixCopiaECola(value).validate().reason();
    }

    /** Um código com {@code payload} (tudo antes do CRC) e o seu CRC16-CCITT-FALSE. */
    static String withCrc(String payload) {
        String body = payload + "6304";
        int crc = 0xFFFF;
        for (byte b : body.getBytes(StandardCharsets.UTF_8)) {
            crc ^= (b & 0xFF) << 8;
            for (int bit = 0; bit < 8; bit++) {
                crc = (crc & 0x8000) != 0 ? ((crc << 1) ^ 0x1021) & 0xFFFF : (crc << 1) & 0xFFFF;
            }
        }
        return body + String.format("%04X", crc);
    }

    private static String tlv(String id, String value) {
        int length = value.codePointCount(0, value.length());
        return id + (length < 10 ? "0" : "") + length + value;
    }

    private static final String MAI = tlv("26", tlv("00", "br.gov.bcb.pix") + tlv("01", KEY));

    private static final String TAIL =
            "52040000" + "5303986" + "5802BR" + tlv("59", "Fulano de Tal") + tlv("60", "BRASILIA");

    private static final String TXID = tlv("62", tlv("05", "***"));

    @Test
    void validatesTheExamplesOfTheManual() {
        assertEquals(
                new ValidationResult(
                        true,
                        null,
                        STATIC,
                        DocumentMeta.builder().type("static").keyType("evp").build()),
                PixCopiaECola.validate(STATIC));
        assertEquals(
                new ValidationResult(
                        true, null, DYNAMIC, DocumentMeta.builder().type("dynamic").build()),
                PixCopiaECola.validate(DYNAMIC));
        assertTrue(PixCopiaECola.isValid(STATIC));
        assertFalse(PixCopiaECola.isValid("pix"));
    }

    @Test
    void trimsWhatPhpTrimRemovesAndNothingElse() {
        for (String c : List.of(" ", "\t", "\n", "\r", "\0", "\u000B")) {
            assertEquals(STATIC, PixCopiaECola.strip(c + c + STATIC + c + c));
            assertEquals(STATIC, PixCopiaECola.format(c + STATIC + c));
        }
        for (String c : List.of("\f", "\u00a0", "\u2028", "\ufeff")) {
            assertEquals(c + STATIC + c, PixCopiaECola.strip(c + STATIC + c));
            assertEquals(ReasonCode.INVALID_FORMAT, reason(c + STATIC));
        }
        assertEquals("", PixCopiaECola.strip(" \t "));
        assertEquals("", PixCopiaECola.strip(""));
    }

    @Test
    void rejectsTextThatIsNotUnicode() {
        assertEquals(
                ReasonCode.INVALID_FORMAT,
                reason(STATIC.substring(0, 40) + "\ud800" + STATIC.substring(41)));
        assertEquals(
                ReasonCode.INVALID_FORMAT,
                reason(STATIC.substring(0, 40) + "\udc00" + STATIC.substring(41)));
        assertEquals(
                ReasonCode.INVALID_FORMAT,
                reason(STATIC.substring(0, 40) + "\udbff" + STATIC.substring(41)));
        assertEquals(
                ReasonCode.INVALID_FORMAT,
                reason(STATIC.substring(0, 40) + "\udfff" + STATIC.substring(41)));
        // Num campo sem regra, só a verificação de surrogate o pega (o CRC aqui é o da sua
        // codificação UTF-8 com um '?' no lugar dele).
        for (String lone : List.of("\ud800", "\udbff", "\udc00", "\udfff")) {
            assertEquals(
                    ReasonCode.INVALID_FORMAT,
                    reason(
                            withCrc(
                                    "000201"
                                            + MAI
                                            + TAIL.replace(
                                                            "Fulano de Tal",
                                                            "Fulano de " + lone.charAt(0) + "al")
                                                    .replace("5913", "5913")
                                            + TXID)),
                    lone);
        }
        // Um par é um caractere.
        assertTrue(
                PixCopiaECola.isValid(
                        withCrc(
                                "000201"
                                        + MAI
                                        + TAIL.replace(
                                                tlv("59", "Fulano de Tal"),
                                                tlv("59", "Fulano \ud83d\ude00"))
                                        + TXID)));
        // Um caractere logo fora dos surrogates é texto, então só o seu campo quebra.
        assertTrue(
                PixCopiaECola.isValid(
                        PixCopiaECola.build(base().withMerchantName("A\ud7ff\ue000"))));
    }

    @Test
    void countsLengthsInCodePoints() {
        String name = "A".repeat(24) + "😀";
        String code =
                PixCopiaECola.build(base().withMerchantName(name).withMerchantCity("SÃO PAULO"));
        assertTrue(code.contains("5925" + name + "6009SÃO PAULO"), code);
        assertEquals(name, PixCopiaECola.parse(code).orElseThrow().merchantName());
        assertThrows(
                IllegalArgumentException.class,
                () -> PixCopiaECola.build(base().withMerchantName("A".repeat(25) + "😀")));
    }

    @Test
    void validateOrFailThrowsTheReason() {
        assertDoesNotThrow(() -> new PixCopiaECola(STATIC).validateOrFail());
        ValidationException e =
                assertThrows(
                        ValidationException.class, () -> new PixCopiaECola("pix").validateOrFail());
        assertEquals("pix-copia-e-cola", e.document());
        assertEquals(ReasonCode.INVALID_FORMAT, e.reason());
    }

    @Test
    void honoursTheListsAndParseReadsTheCodeItself() {
        assertEquals(
                ReasonCode.DENIED,
                new PixCopiaECola(STATIC).denyList(List.of(" " + STATIC)).validate().reason());
        assertEquals(
                ReasonCode.DENIED, new PixCopiaECola(STATIC).denyList(STATIC).validate().reason());
        assertEquals(
                "1D3D", new PixCopiaECola(STATIC).denyList(STATIC).parse().orElseThrow().crc());
        PixCopiaECola allowed = new PixCopiaECola("pix").allowList(List.of("pix"));
        assertEquals(ValidationResult.success("pix"), allowed.validate());
        assertEquals(Optional.empty(), allowed.parse());
        assertEquals(
                ValidationResult.success("pix"),
                new PixCopiaECola("pix").allowList("pix").validate());
    }

    @Test
    void listMethodsReturnTheCode() {
        PixCopiaECola code = new PixCopiaECola(STATIC);
        assertSame(code, code.denyList(List.of("1")));
        assertSame(code, code.denyList("1"));
        assertSame(code, code.allowList(List.of("1")));
        assertSame(code, code.allowList("1"));
    }

    @Test
    void reportsInvalidFormatForNull() {
        assertEquals(ReasonCode.INVALID_FORMAT, reason(null));
        assertEquals(Optional.empty(), PixCopiaECola.parse(null));
    }

    @Test
    void parsesEveryField() {
        PixCopiaEColaInfo info = PixCopiaECola.parse(STATIC).orElseThrow();
        assertEquals(
                new PixCopiaEColaInfo(
                        BrCodeType.STATIC,
                        null,
                        KEY,
                        PixKeyType.EVP,
                        null,
                        null,
                        null,
                        "0000",
                        "986",
                        null,
                        "BR",
                        "Fulano de Tal",
                        "BRASILIA",
                        null,
                        null,
                        "1D3D"),
                info);
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("type", "static");
        map.put("pointOfInitiationMethod", null);
        map.put("key", KEY);
        map.put("keyType", "evp");
        map.put("url", null);
        map.put("additionalInfo", null);
        map.put("fss", null);
        map.put("merchantCategoryCode", "0000");
        map.put("transactionCurrency", "986");
        map.put("amount", null);
        map.put("countryCode", "BR");
        map.put("merchantName", "Fulano de Tal");
        map.put("merchantCity", "BRASILIA");
        map.put("postalCode", null);
        map.put("txid", null);
        map.put("crc", "1D3D");
        assertEquals(map, info.toMap());
        assertEquals(List.copyOf(map.keySet()), List.copyOf(info.toMap().keySet()));
        assertThrows(UnsupportedOperationException.class, () -> info.toMap().put("x", 1));

        PixCopiaEColaInfo dynamic = PixCopiaECola.parse(DYNAMIC).orElseThrow();
        assertEquals(BrCodeType.DYNAMIC, dynamic.type());
        assertEquals("12", dynamic.pointOfInitiationMethod());
        assertNull(dynamic.key());
        assertNull(dynamic.keyType());
        assertNull(dynamic.toMap().get("keyType"));
        assertEquals("pix.example.com/8b3da2f39a4140d1a91abd93113bd441", dynamic.url());

        String full =
                PixCopiaECola.build(
                        PixCopiaEColaOptions.of("52998224725", "José", "São Paulo")
                                .withAmountInCents(1L)
                                .withAdditionalInfo("Pedido 42")
                                .withPostalCode("01001000")
                                .withMerchantCategoryCode("5812")
                                .withTxid("ABC123")
                                .withUnique(true));
        PixCopiaEColaInfo all = PixCopiaECola.parse(full).orElseThrow();
        assertEquals("12", all.pointOfInitiationMethod());
        assertEquals(PixKeyType.CPF, all.keyType());
        assertEquals("Pedido 42", all.additionalInfo());
        assertEquals("01001000", all.postalCode());
        assertEquals("5812", all.merchantCategoryCode());
        assertEquals("0.01", all.amount());
        assertEquals("ABC123", all.txid());
        assertEquals("cpf", PixCopiaECola.validate(full).meta().keyType());
    }

    @Test
    void readsEachKeyType() {
        Map<String, PixKeyType> keys = new LinkedHashMap<>();
        keys.put("52998224725", PixKeyType.CPF);
        keys.put("84773274000103", PixKeyType.CNPJ);
        keys.put("pix@bcb.gov.br", PixKeyType.EMAIL);
        keys.put("+5561999999999", PixKeyType.PHONE);
        keys.put(KEY, PixKeyType.EVP);
        keys.forEach((key, type) ->
                assertEquals(
                        type,
                        PixCopiaECola.parse(
                                        PixCopiaECola.build(PixCopiaEColaOptions.of(key, "A", "B")))
                                .orElseThrow()
                                .keyType()));
    }

    @Test
    void readsTheFssOfPixSaque() {
        String mai =
                tlv("26", tlv("00", "br.gov.bcb.pix") + tlv("01", KEY) + tlv("03", "12345678"));
        String code = withCrc("000201" + mai + TAIL + TXID);
        assertEquals("12345678", PixCopiaECola.parse(code).orElseThrow().fss());
        String shortFss =
                tlv("26", tlv("00", "br.gov.bcb.pix") + tlv("01", KEY) + tlv("03", "1234567"));
        assertEquals(
                ReasonCode.WRONG_LENGTH,
                reason(withCrc("000201" + shortFss + TAIL + TXID).replace("6304", "6304")));
        String letters =
                tlv("26", tlv("00", "br.gov.bcb.pix") + tlv("01", KEY) + tlv("03", "1234567a"));
        assertEquals(ReasonCode.INVALID_FORMAT, reason(withCrc("000201" + letters + TAIL + TXID)));
    }

    @Test
    void buildsTheStaticExampleOfTheManual() {
        assertEquals(STATIC, PixCopiaECola.build(base()));
        assertEquals(STATIC, PixCopiaECola.build(base().withUnique(false)));
        assertEquals(STATIC, PixCopiaECola.build(base().withTxid(null)));
        assertEquals(STATIC, PixCopiaECola.build(base().withTxid("***")));
        assertEquals(STATIC, PixCopiaECola.build(base().withMerchantCategoryCode(null)));
        assertEquals(STATIC, PixCopiaECola.build(base().withMerchantCategoryCode("0000")));
        assertEquals(STATIC, PixCopiaECola.build(base().withAmountInCents(null)));
        assertEquals(STATIC, PixCopiaECola.build(base().withAdditionalInfo(null)));
        assertEquals(STATIC, PixCopiaECola.build(base().withPostalCode(null)));
        assertTrue(PixCopiaECola.build(base().withUnique(true)).startsWith("000201010212"));
    }

    @Test
    void optionsKeepEveryFieldTheyAreNotAskedToChange() {
        PixCopiaEColaOptions all =
                base().withAmountInCents(5L)
                        .withTxid("T")
                        .withAdditionalInfo("I")
                        .withPostalCode("P")
                        .withMerchantCategoryCode("1234")
                        .withUnique(true);
        assertEquals(
                new PixCopiaEColaOptions(
                        KEY, "Fulano de Tal", "BRASILIA", 5L, "T", "I", "P", "1234", true),
                all);
        assertEquals(
                new PixCopiaEColaOptions(
                        KEY, "Fulano de Tal", "BRASILIA", null, null, null, null, null, false),
                base());
        assertEquals(all, all.withAmountInCents(5L));
        assertEquals(all, all.withTxid("T"));
        assertEquals(all, all.withAdditionalInfo("I"));
        assertEquals(all, all.withPostalCode("P"));
        assertEquals(all, all.withMerchantCategoryCode("1234"));
        assertEquals(all, all.withUnique(true));
        assertEquals("City", all.withMerchantCity("City").merchantCity());
        assertEquals("k", all.withKey("k").key());
        assertEquals(
                all,
                all.withKey(KEY).withMerchantName("Fulano de Tal").withMerchantCity("BRASILIA"));
        assertEquals("Name", all.withMerchantName("Name").merchantName());
    }

    @Test
    void optionsNeedTheThreeRequiredFields() {
        assertEquals(
                "key",
                assertThrows(
                                NullPointerException.class,
                                () -> PixCopiaEColaOptions.of(null, "A", "B"))
                        .getMessage());
        assertEquals(
                "merchantName",
                assertThrows(
                                NullPointerException.class,
                                () -> PixCopiaEColaOptions.of("k", null, "B"))
                        .getMessage());
        assertEquals(
                "merchantCity",
                assertThrows(
                                NullPointerException.class,
                                () -> PixCopiaEColaOptions.of("k", "A", null))
                        .getMessage());
    }

    @Test
    void writesTheAmountWithTwoDecimals() {
        for (Object[] row :
                new Object[][] {
                    {1L, "0.01"},
                    {10L, "0.10"},
                    {99L, "0.99"},
                    {100L, "1.00"},
                    {109L, "1.09"},
                    {110L, "1.10"},
                    {12345L, "123.45"},
                    {999_999_999_999L, "9999999999.99"}
                }) {
            assertEquals(
                    row[1],
                    PixCopiaECola.parse(
                                    PixCopiaECola.build(base().withAmountInCents((Long) row[0])))
                            .orElseThrow()
                            .amount());
        }
        assertEquals(
                "Invalid BR Code: wrong_length",
                assertThrows(
                                IllegalArgumentException.class,
                                () ->
                                        PixCopiaECola.build(
                                                base().withAmountInCents(1_000_000_000_000L)))
                        .getMessage());
    }

    @Test
    void buildRejectsAnAmountThatIsNotPositive() {
        for (long cents : new long[] {0, -1, Long.MIN_VALUE}) {
            assertEquals(
                    "amountInCents must be a positive integer",
                    assertThrows(
                                    IllegalArgumentException.class,
                                    () -> PixCopiaECola.build(base().withAmountInCents(cents)))
                            .getMessage());
        }
    }

    @Test
    void buildRejectsAValueOfMoreThan99CharactersOrNone() {
        assertEquals(
                "Field 01 must have 1 to 99 characters",
                assertThrows(
                                IllegalArgumentException.class,
                                () ->
                                        PixCopiaECola.build(
                                                PixCopiaEColaOptions.of("k".repeat(100), "A", "B")))
                        .getMessage());
        assertEquals(
                "Field 59 must have 1 to 99 characters",
                assertThrows(
                                IllegalArgumentException.class,
                                () -> PixCopiaECola.build(base().withMerchantName("")))
                        .getMessage());
        assertEquals(
                "Field 26 must have 1 to 99 characters",
                assertThrows(
                                IllegalArgumentException.class,
                                () ->
                                        PixCopiaECola.build(
                                                PixCopiaEColaOptions.of("k".repeat(99), "A", "B")))
                        .getMessage());
    }

    @Test
    void buildRejectsACodeThatWouldNotValidateNamingTheReason() {
        assertEquals(
                "Invalid BR Code: wrong_length",
                assertThrows(
                                IllegalArgumentException.class,
                                () -> PixCopiaECola.build(base().withMerchantName("N".repeat(26))))
                        .getMessage());
        assertEquals(
                "Invalid BR Code: bad_check_digit",
                assertThrows(
                                IllegalArgumentException.class,
                                () ->
                                        PixCopiaECola.build(
                                                PixCopiaEColaOptions.of("52998224726", "A", "B")))
                        .getMessage());
        assertEquals(
                "Invalid BR Code: invalid_format",
                assertThrows(
                                IllegalArgumentException.class,
                                () -> PixCopiaECola.build(base().withTxid("a-b")))
                        .getMessage());
    }

    @Test
    void readsTheStructure() {
        String good = withCrc("000201" + MAI + TAIL + TXID);
        assertTrue(PixCopiaECola.isValid(good));
        // Vazio, não TLV, tamanho zero, tamanho além do fim.
        assertEquals(ReasonCode.INVALID_FORMAT, reason(""));
        assertEquals(ReasonCode.INVALID_FORMAT, reason("000"));
        assertEquals(ReasonCode.INVALID_FORMAT, reason("0002"));
        assertEquals(ReasonCode.INVALID_FORMAT, reason("0000" + good.substring(6)));
        assertEquals(ReasonCode.INVALID_FORMAT, reason("0003" + good.substring(4)));
        assertEquals(ReasonCode.INVALID_FORMAT, reason("a00201" + good.substring(6)));
        assertEquals(ReasonCode.INVALID_FORMAT, reason("0a0201" + good.substring(6)));
        assertEquals(ReasonCode.INVALID_FORMAT, reason("00a201" + good.substring(6)));
        assertEquals(ReasonCode.INVALID_FORMAT, reason("000a01" + good.substring(6)));
        // Caracteres sobrando depois do último objeto.
        assertEquals(ReasonCode.INVALID_FORMAT, reason(good + "1"));
        assertEquals(ReasonCode.INVALID_FORMAT, reason(good + "0101"));
        assertEquals(ReasonCode.INVALID_FORMAT, reason(good + "01011"));
        // Um objeto de 1 caractere no fim de um template.
        assertTrue(
                PixCopiaECola.isValid(withCrc("000201" + MAI + TAIL + tlv("62", tlv("05", "A")))));
        // Um tamanho que chega exatamente ao fim é lido.
        assertEquals(ReasonCode.INVALID_FORMAT, reason("000201"));
        // Um objeto raiz repetido.
        assertEquals(
                ReasonCode.INVALID_FORMAT,
                reason(withCrc("000201" + "000201" + MAI + TAIL + TXID)));
        // 00 primeiro e 63 por último.
        assertEquals(ReasonCode.INVALID_FORMAT, reason(withCrc(MAI + "000201" + TAIL + TXID)));
        assertEquals(
                ReasonCode.INVALID_FORMAT, reason("000201" + MAI + TAIL + TXID + "6304ABCD5802BR"));
        // Todo objeto obrigatório.
        for (String mandatory :
                List.of(
                        "52040000",
                        "5303986",
                        "5802BR",
                        tlv("59", "Fulano de Tal"),
                        tlv("60", "BRASILIA"))) {
            assertEquals(
                    ReasonCode.INVALID_FORMAT,
                    reason(withCrc("000201" + MAI + TAIL.replace(mandatory, "") + TXID)),
                    mandatory);
        }
        assertEquals(ReasonCode.INVALID_FORMAT, reason(withCrc("000201" + MAI + TAIL)));
        // Um template que não se divide, em qualquer posição de 26 a 51.
        assertEquals(
                ReasonCode.INVALID_FORMAT,
                reason(withCrc("000201" + MAI + tlv("51", "xx") + TAIL + TXID)));
        assertEquals(
                ReasonCode.INVALID_FORMAT,
                reason(
                        withCrc(
                                "000201"
                                        + tlv("26", "xx")
                                        + MAI.replaceFirst("26", "27")
                                        + TAIL
                                        + TXID)));
        // Templates fora de 26 a 51 não são lidos.
        assertTrue(PixCopiaECola.isValid(withCrc("000201" + MAI + tlv("25", "xx") + TAIL + TXID)));
        assertTrue(
                PixCopiaECola.isValid(
                        withCrc(
                                "000201"
                                        + MAI
                                        + tlv("52", "0000").substring(0, 0)
                                        + TAIL
                                        + tlv("80", "xx")
                                        + TXID)));
        // Um template que passa do próprio fim ou tem um objeto vazio, ao lado do template do PIX.
        assertEquals(
                ReasonCode.INVALID_FORMAT,
                reason(withCrc("000201" + MAI + tlv("27", "0005ab") + TAIL + TXID)));
        assertEquals(
                ReasonCode.INVALID_FORMAT,
                reason(withCrc("000201" + MAI + tlv("27", "00000") + TAIL + TXID)));
        assertEquals(
                ReasonCode.INVALID_FORMAT,
                reason(withCrc("000201" + MAI + TAIL + tlv("62", "0500x"))));
        assertEquals(
                ReasonCode.INVALID_FORMAT,
                reason(withCrc("000201" + MAI + TAIL + tlv("62", "0505ab"))));
        // Um template de dados adicionais que não se divide.
        assertEquals(
                ReasonCode.INVALID_FORMAT,
                reason(withCrc("000201" + MAI + TAIL + tlv("62", "xx"))));
        // Nenhum template do PIX, ou um de outro GUI.
        assertEquals(ReasonCode.INVALID_FORMAT, reason(withCrc("000201" + TAIL + TXID)));
        assertEquals(
                ReasonCode.INVALID_FORMAT,
                reason(
                        withCrc(
                                "000201"
                                        + tlv("26", tlv("00", "br.gov.bcb.pax") + tlv("01", KEY))
                                        + TAIL
                                        + TXID)));
        assertEquals(
                ReasonCode.INVALID_FORMAT,
                reason(withCrc("000201" + tlv("26", tlv("01", KEY)) + TAIL + TXID)));
    }

    @Test
    void readsTheGuiInAnyCaseOfAsciiLetters() {
        assertTrue(
                PixCopiaECola.isValid(
                        withCrc(
                                "000201"
                                        + tlv("26", tlv("00", "BR.GOV.BCB.PIX") + tlv("01", KEY))
                                        + TAIL
                                        + TXID)));
        assertTrue(
                PixCopiaECola.isValid(
                        withCrc(
                                "000201"
                                        + tlv("26", tlv("00", "Br.Gov.Bcb.Pix") + tlv("01", KEY))
                                        + TAIL
                                        + TXID)));
        // Só de A a Z: o sinal de Kelvin e o I com ponto não são k e i.
        assertEquals(
                ReasonCode.INVALID_FORMAT,
                reason(
                        withCrc(
                                "000201"
                                        + tlv(
                                                "26",
                                                tlv("00", "br.gov.bcb.p\u0130x") + tlv("01", KEY))
                                        + TAIL
                                        + TXID)));
        assertEquals(
                ReasonCode.INVALID_FORMAT,
                reason(
                        withCrc(
                                "000201"
                                        + tlv("26", tlv("00", "br.gov.bcb.pix@") + tlv("01", KEY))
                                        + TAIL
                                        + TXID)));
        assertEquals(
                ReasonCode.INVALID_FORMAT,
                reason(
                        withCrc(
                                "000201"
                                        + tlv("26", tlv("00", "[r.gov.bcb.pix") + tlv("01", KEY))
                                        + TAIL
                                        + TXID)));
        // O primeiro template do PIX vale.
        String second = tlv("27", tlv("00", "br.gov.bcb.pix") + tlv("01", "pix@bcb.gov.br"));
        assertEquals(
                PixKeyType.EVP,
                PixCopiaECola.parse(withCrc("000201" + MAI + second + TAIL + TXID))
                        .orElseThrow()
                        .keyType());
        String other = tlv("26", tlv("00", "br.gov.other") + tlv("01", "x"));
        assertEquals(
                PixKeyType.EMAIL,
                PixCopiaECola.parse(withCrc("000201" + other + second + TAIL + TXID))
                        .orElseThrow()
                        .keyType());
    }

    @Test
    void checksTheLengths() {
        assertEquals(ReasonCode.WRONG_LENGTH, reason(withCrc("0003001" + MAI + TAIL + TXID)));
        assertEquals(
                ReasonCode.WRONG_LENGTH, reason(withCrc("000201" + "01031 2" + MAI + TAIL + TXID)));
        assertEquals(
                ReasonCode.WRONG_LENGTH,
                reason(withCrc("000201" + MAI + TAIL.replace("52040000", "5203000") + TXID)));
        assertEquals(
                ReasonCode.WRONG_LENGTH,
                reason(withCrc("000201" + MAI + TAIL.replace("5303986", "53049860") + TXID)));
        assertEquals(
                ReasonCode.WRONG_LENGTH,
                reason(withCrc("000201" + MAI + TAIL.replace("5802BR", "5803BRA") + TXID)));
        assertEquals(
                ReasonCode.WRONG_LENGTH,
                reason(
                        withCrc(
                                "000201"
                                        + MAI
                                        + TAIL.replace(
                                                "5802BR",
                                                "5414" + "1".repeat(11) + ".11" + "5802BR")
                                        + TXID)));
        assertTrue(
                PixCopiaECola.isValid(
                        withCrc(
                                "000201"
                                        + MAI
                                        + TAIL.replace(
                                                "5802BR",
                                                "5413" + "1".repeat(10) + ".11" + "5802BR")
                                        + TXID)));
        assertEquals(
                ReasonCode.WRONG_LENGTH,
                reason(
                        withCrc(
                                "000201"
                                        + MAI
                                        + TAIL.replace(
                                                tlv("59", "Fulano de Tal"),
                                                tlv("59", "N".repeat(26)))
                                        + TXID)));
        assertTrue(
                PixCopiaECola.isValid(
                        withCrc(
                                "000201"
                                        + MAI
                                        + TAIL.replace(
                                                tlv("59", "Fulano de Tal"),
                                                tlv("59", "N".repeat(25)))
                                        + TXID)));
        assertEquals(
                ReasonCode.WRONG_LENGTH,
                reason(
                        withCrc(
                                "000201"
                                        + MAI
                                        + TAIL.replace(
                                                tlv("60", "BRASILIA"), tlv("60", "C".repeat(16)))
                                        + TXID)));
        assertTrue(
                PixCopiaECola.isValid(
                        withCrc(
                                "000201"
                                        + MAI
                                        + TAIL.replace(
                                                tlv("60", "BRASILIA"), tlv("60", "C".repeat(15)))
                                        + TXID)));
        assertEquals(
                ReasonCode.WRONG_LENGTH,
                reason(withCrc("000201" + MAI + TAIL + tlv("62", tlv("05", "A".repeat(26))))));
        assertTrue(
                PixCopiaECola.isValid(
                        withCrc("000201" + MAI + TAIL + tlv("62", tlv("05", "A".repeat(25))))));
        // O CRC tem 4 caracteres.
        assertEquals(ReasonCode.WRONG_LENGTH, reason("000201" + MAI + TAIL + TXID + "63051D3D0"));
        assertEquals(ReasonCode.WRONG_LENGTH, reason("000201" + MAI + TAIL + TXID + "63031D3"));
        // Objetos sem regra podem ter qualquer tamanho.
        assertTrue(
                PixCopiaECola.isValid(
                        withCrc("000201" + MAI + TAIL + tlv("61", "1".repeat(99)) + TXID)));
    }

    @Test
    void checksTheContentOfEachObject() {
        assertEquals(ReasonCode.INVALID_FORMAT, reason(withCrc("000202" + MAI + TAIL + TXID)));
        assertTrue(PixCopiaECola.isValid(withCrc("000201010211" + MAI + TAIL + TXID)));
        assertTrue(PixCopiaECola.isValid(withCrc("000201010212" + MAI + TAIL + TXID)));
        assertEquals(
                ReasonCode.INVALID_FORMAT, reason(withCrc("000201010213" + MAI + TAIL + TXID)));
        assertEquals(
                ReasonCode.INVALID_FORMAT, reason(withCrc("000201010210" + MAI + TAIL + TXID)));
        assertEquals(
                ReasonCode.INVALID_FORMAT,
                reason(withCrc("000201" + MAI + TAIL.replace("52040000", "5204000a") + TXID)));
        assertEquals(
                ReasonCode.INVALID_FORMAT,
                reason(withCrc("000201" + MAI + TAIL.replace("5303986", "5303987") + TXID)));
        assertEquals(
                ReasonCode.INVALID_FORMAT,
                reason(withCrc("000201" + MAI + TAIL.replace("5802BR", "5802br") + TXID)));
        for (String amount : List.of("1", "1.", "1.5", ".5", "0.01", "10.00")) {
            assertTrue(
                    PixCopiaECola.isValid(
                            withCrc(
                                    "000201"
                                            + MAI
                                            + TAIL.replace("5802BR", tlv("54", amount) + "5802BR")
                                            + TXID)),
                    amount);
        }
        for (String amount : List.of("0", "0.00", ".", "1.2.3", "1,50", "-1", "a", " 1", ".0")) {
            assertEquals(
                    ReasonCode.INVALID_FORMAT,
                    reason(
                            withCrc(
                                    "000201"
                                            + MAI
                                            + TAIL.replace("5802BR", tlv("54", amount) + "5802BR")
                                            + TXID)),
                    amount);
        }
        // Uma URL com o protocolo, em maiúsculas ou minúsculas.
        for (String url :
                List.of(
                        "https://pix.example.com/1",
                        "http://pix.example.com/1",
                        "HTTPS://pix.example.com/1",
                        "Http://x")) {
            assertEquals(
                    ReasonCode.INVALID_FORMAT,
                    reason(
                            withCrc(
                                    "000201"
                                            + tlv(
                                                    "26",
                                                    tlv("00", "br.gov.bcb.pix") + tlv("25", url))
                                            + TAIL
                                            + TXID)),
                    url);
        }
        assertTrue(
                PixCopiaECola.isValid(
                        withCrc(
                                "000201"
                                        + tlv(
                                                "26",
                                                tlv("00", "br.gov.bcb.pix")
                                                        + tlv("25", "x.example/https://"))
                                        + TAIL
                                        + TXID)));
        // Um txid de letras e dígitos, ou ***.
        for (String txid : List.of("a-b", "**", "****", "a b", "é")) {
            assertEquals(
                    ReasonCode.INVALID_FORMAT,
                    reason(withCrc("000201" + MAI + TAIL + tlv("62", tlv("05", txid)))),
                    txid);
        }
        assertTrue(
                PixCopiaECola.isValid(
                        withCrc("000201" + MAI + TAIL + tlv("62", tlv("05", "Az09")))));
        assertTrue(
                PixCopiaECola.isValid(withCrc("000201" + MAI + TAIL + tlv("62", tlv("50", "x")))));
        // O CRC é hexadecimal, em maiúsculas ou minúsculas.
        assertEquals(
                ReasonCode.INVALID_FORMAT,
                reason(STATIC.substring(0, STATIC.length() - 4) + "1D3G"));
        assertTrue(PixCopiaECola.isValid(STATIC.substring(0, STATIC.length() - 4) + "1d3d"));
        assertEquals(
                ReasonCode.BAD_CHECK_DIGIT,
                reason(STATIC.substring(0, STATIC.length() - 4) + "1D3E"));
    }

    @Test
    void checksTheKey() {
        assertEquals(
                ReasonCode.BAD_CHECK_DIGIT,
                reason(
                        withCrc(
                                "000201"
                                        + tlv(
                                                "26",
                                                tlv("00", "br.gov.bcb.pix")
                                                        + tlv("01", "52998224726"))
                                        + TAIL
                                        + TXID)));
        assertEquals(
                ReasonCode.INVALID_FORMAT,
                reason(
                        withCrc(
                                "000201"
                                        + tlv(
                                                "26",
                                                tlv("00", "br.gov.bcb.pix")
                                                        + tlv("01", "not-a-key"))
                                        + TAIL
                                        + TXID)));
        // Uma chave que o PIX apararia não está como o DICT a guarda.
        assertEquals(
                ReasonCode.INVALID_FORMAT,
                reason(
                        withCrc(
                                "000201"
                                        + tlv(
                                                "26",
                                                tlv("00", "br.gov.bcb.pix") + tlv("01", " " + KEY))
                                        + TAIL
                                        + TXID)));
        // Uma chave e uma URL juntas: a chave continua sendo conferida.
        assertTrue(
                PixCopiaECola.isValid(
                        withCrc(
                                "000201"
                                        + tlv(
                                                "26",
                                                tlv("00", "br.gov.bcb.pix")
                                                        + tlv("01", KEY)
                                                        + tlv("25", "x.example/1"))
                                        + TAIL
                                        + TXID)));
    }

    @Test
    void brCodeTypeCodes() {
        assertEquals("static", BrCodeType.STATIC.code());
        assertEquals("dynamic", BrCodeType.DYNAMIC.code());
        assertEquals("static", BrCodeType.STATIC.toString());
        assertEquals("dynamic", BrCodeType.DYNAMIC.toString());
    }
}
