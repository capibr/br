package io.github.capibr.pixcopiaecola;

import io.github.capibr.pix.PixKeyType;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Os campos de um PIX copia e cola (BR Code) válido, como {@link PixCopiaECola#parse()} os devolve.
 *
 * <p>Os componentes espelham a interface {@code PixCopiaEColaInfo} de TypeScript e a classe de PHP
 * e a dataclass de Python de mesmo nome; {@link #toMap()} dá as chaves em camelCase que as outras
 * linguagens (e o {@code spec/}) usam.
 *
 * @param type {@code STATIC} (uma chave PIX, campo 26-01) ou {@code DYNAMIC} (uma URL de payload,
 *     campo 26-25)
 * @param pointOfInitiationMethod campo 01: {@code "11"} (estático), {@code "12"} (uso único) ou
 *     {@code null}
 * @param key campo 26-01, a chave PIX, ou {@code null} quando o código não tem
 * @param keyType o tipo da chave, ou {@code null}
 * @param url campo 26-25, a URL do payload sem o protocolo, ou {@code null}
 * @param additionalInfo campo 26-02, o texto livre para o pagador, ou {@code null}
 * @param fss campo 26-03, o ISPB do facilitador de saque (Pix Saque), ou {@code null}
 * @param merchantCategoryCode campo 52, Merchant Category Code ({@code "0000"} quando não
 *     informado)
 * @param transactionCurrency campo 53, Transaction Currency ({@code "986"}, o real)
 * @param amount campo 54, Transaction Amount como escrito no código ({@code "100.50"}), ou {@code
 *     null}
 * @param countryCode campo 58, Country Code ({@code "BR"})
 * @param merchantName campo 59, Merchant Name (o recebedor)
 * @param merchantCity campo 60, Merchant City
 * @param postalCode campo 61, Postal Code, ou {@code null}
 * @param txid campo 62-05, o identificador da transação, ou {@code null} quando ausente ou {@code
 *     ***} (sem identificador)
 * @param crc campo 63, o CRC16 como escrito no código
 */
public record PixCopiaEColaInfo(
        BrCodeType type,
        String pointOfInitiationMethod,
        String key,
        PixKeyType keyType,
        String url,
        String additionalInfo,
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
     * Todos os componentes, sob a chave em camelCase que o objeto de TypeScript e o {@code spec/}
     * usam, na ordem de declaração, com o tipo e o tipo da chave como os seus códigos.
     *
     * @return um mapa imutável
     */
    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("type", type.code());
        map.put("pointOfInitiationMethod", pointOfInitiationMethod);
        map.put("key", key);
        map.put("keyType", keyType == null ? null : keyType.code());
        map.put("url", url);
        map.put("additionalInfo", additionalInfo);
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
