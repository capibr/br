package io.github.capibr.pixcopiaecola;

import io.github.capibr.pix.PixKeyType;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The fields of a valid PIX copia e cola (BR Code), as {@link PixCopiaECola#parse()} returns them.
 *
 * <p>The components mirror the TypeScript {@code PixCopiaEColaInfo} interface, the PHP class and
 * the Python dataclass of the same name; {@link #toMap()} gives the camelCase keys the other
 * languages (and {@code spec/}) use.
 *
 * @param type {@code STATIC} (a PIX key, field 26-01) or {@code DYNAMIC} (a payload URL, field
 *     26-25)
 * @param pointOfInitiationMethod field 01: {@code "11"} (static), {@code "12"} (single use) or
 *     {@code null}
 * @param key field 26-01, the PIX key, or {@code null} when the code has none
 * @param keyType the type of the key, or {@code null}
 * @param url field 26-25, the payload URL without the protocol, or {@code null}
 * @param infoAdicional field 26-02, the free text for the payer, or {@code null}
 * @param fss field 26-03, the ISPB of the cash-out facilitator (Pix Saque), or {@code null}
 * @param merchantCategoryCode field 52, Merchant Category Code ({@code "0000"} when not informed)
 * @param transactionCurrency field 53, Transaction Currency ({@code "986"}, the real)
 * @param amount field 54, Transaction Amount as written in the code ({@code "100.50"}), or {@code
 *     null}
 * @param countryCode field 58, Country Code ({@code "BR"})
 * @param merchantName field 59, Merchant Name (the payee)
 * @param merchantCity field 60, Merchant City
 * @param postalCode field 61, Postal Code, or {@code null}
 * @param txid field 62-05, the transaction id, or {@code null} when absent or {@code ***} (no id)
 * @param crc field 63, the CRC16 as written in the code
 */
public record PixCopiaEColaInfo(
        BrCodeType type,
        String pointOfInitiationMethod,
        String key,
        PixKeyType keyType,
        String url,
        String infoAdicional,
        String fss,
        String merchantCategoryCode,
        String transactionCurrency,
        String amount,
        String countryCode,
        String merchantName,
        String merchantCity,
        String postalCode,
        String txid,
        String crc) {

    /**
     * Every component, under the camelCase key the TypeScript object and {@code spec/} use, in
     * declaration order, with the type and the key type as their codes.
     *
     * @return an unmodifiable map
     */
    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("type", type.code());
        map.put("pointOfInitiationMethod", pointOfInitiationMethod);
        map.put("key", key);
        map.put("keyType", keyType == null ? null : keyType.code());
        map.put("url", url);
        map.put("infoAdicional", infoAdicional);
        map.put("fss", fss);
        map.put("merchantCategoryCode", merchantCategoryCode);
        map.put("transactionCurrency", transactionCurrency);
        map.put("amount", amount);
        map.put("countryCode", countryCode);
        map.put("merchantName", merchantName);
        map.put("merchantCity", merchantCity);
        map.put("postalCode", postalCode);
        map.put("txid", txid);
        map.put("crc", crc);
        return Collections.unmodifiableMap(map);
    }
}
