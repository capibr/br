package io.github.capibr.boleto;

import java.time.LocalDate;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Everything the number itself says about a valid boleto, as {@link Boleto#parse()} returns it.
 *
 * <p>The components mirror the TypeScript {@code BoletoInfo} interface, the PHP {@code BoletoInfo}
 * class and the Python dataclass; {@link #toMap()} gives the camelCase keys the other languages
 * (and {@code spec/}) use. A component that does not apply to the boleto's family is {@code null}.
 *
 * @param type {@code BANCARIO} (bank collection) or {@code ARRECADACAO} (utilities, taxes and
 *     agreements)
 * @param barcode the 44-digit barcode
 * @param linhaDigitavel the typeable line, digits only: 47 digits (bancário) or 48 (arrecadação)
 * @param bankCode bancário: the 3-digit bank code (barcode positions 1 to 3)
 * @param currencyCode bancário: the currency code (position 4, 9 is the real)
 * @param dueFactor bancário: the due-date factor (positions 6 to 9)
 * @param dueDate bancário: the due date of the factor in the cycle that started on 2025-02-22;
 *     {@code null} when the factor is below 1000 (0000 means no due date)
 * @param amountInCents the amount in cents: positions 10 to 19 for bancário; positions 5 to 15 for
 *     arrecadação when the value identifier is 6 or 8 (an amount in reais), else {@code null}
 * @param segment arrecadação: the segment (position 2)
 * @param segmentName arrecadação: the segment name as FEBRABAN lists it
 * @param valueIdentifier arrecadação: the value identifier (position 3: 6, 7, 8 or 9)
 * @param freeField bancário: the free field of the bank (positions 20 to 44)
 */
public record BoletoInfo(
        BoletoType type,
        String barcode,
        String linhaDigitavel,
        String bankCode,
        String currencyCode,
        Integer dueFactor,
        LocalDate dueDate,
        Long amountInCents,
        Integer segment,
        String segmentName,
        Integer valueIdentifier,
        String freeField) {

    /**
     * Every component, under the camelCase key the TypeScript object and {@code spec/} use, in
     * declaration order: the type as its code and the due date as {@code YYYY-MM-DD}.
     *
     * @return an unmodifiable map
     */
    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("type", type.code());
        map.put("barcode", barcode);
        map.put("linhaDigitavel", linhaDigitavel);
        map.put("bankCode", bankCode);
        map.put("currencyCode", currencyCode);
        map.put("dueFactor", dueFactor);
        map.put("dueDate", dueDate == null ? null : dueDate.toString());
        map.put("amountInCents", amountInCents);
        map.put("segment", segment);
        map.put("segmentName", segmentName);
        map.put("valueIdentifier", valueIdentifier);
        map.put("freeField", freeField);
        return Collections.unmodifiableMap(map);
    }
}
