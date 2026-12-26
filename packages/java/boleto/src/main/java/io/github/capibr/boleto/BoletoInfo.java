package io.github.capibr.boleto;

import java.time.LocalDate;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Tudo o que o próprio número diz de um boleto válido, como {@link Boleto#parse()} o devolve.
 *
 * <p>Os componentes espelham a interface {@code BoletoInfo} de TypeScript, a classe {@code
 * BoletoInfo} de PHP e a dataclass de Python; {@link #toMap()} dá as chaves em camelCase que as
 * outras linguagens (e o {@code spec/}) usam. Um componente que não se aplica à família do boleto é
 * {@code null}.
 *
 * @param type {@code BANK} (cobrança bancária) ou {@code COLLECTION} (concessionárias, tributos e
 *     convênios)
 * @param barcode o código de barras de 44 dígitos
 * @param digitableLine a linha digitável, só dígitos: 47 dígitos (bancário) ou 48 (arrecadação)
 * @param bankCode bancário: o código do banco de 3 dígitos (posições 1 a 3 do código de barras)
 * @param currencyCode bancário: o código da moeda (posição 4): {@code "9"} é o real e {@code "0"},
 *     outra moeda; nenhum outro é válido
 * @param dueFactor bancário: o fator de vencimento (posições 6 a 9)
 * @param dueDate bancário: o vencimento do fator no ciclo que começou em 2025-02-22; {@code null}
 *     quando o fator é menor que 1000 (0000 indica sem vencimento)
 * @param amountInCents o valor em centavos: posições 10 a 19 no bancário; posições 5 a 15 na
 *     arrecadação quando o identificador de valor é 6 ou 8 (um valor em reais), senão {@code null}
 * @param segment arrecadação: o segmento (posição 2)
 * @param segmentName arrecadação: o nome do segmento como a FEBRABAN o lista
 * @param valueIdentifier arrecadação: o identificador de valor (posição 3: 6, 7, 8 ou 9)
 * @param freeField bancário: o campo livre do banco (posições 20 a 44)
 */
public record BoletoInfo(
        BoletoType type,
        String barcode,
        String digitableLine,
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
     * Todos os componentes, sob a chave em camelCase que o objeto de TypeScript e o {@code spec/}
     * usam, na ordem de declaração: o tipo como o seu código e o vencimento como {@code
     * YYYY-MM-DD}.
     *
     * @return um mapa imutável
     */
    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("type", type.code());
        map.put("barcode", barcode);
        map.put("digitableLine", digitableLine);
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
