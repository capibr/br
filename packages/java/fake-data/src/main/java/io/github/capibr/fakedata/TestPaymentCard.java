package io.github.capibr.fakedata;

import io.github.capibr.paymentcard.CardBrand;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Um cartão de pagamento fictício, só para testes: passa em Luhn, mas nenhum emissor o criou.
 * {@link #toMap()} dá as chaves e os valores que as outras linguagens (e o {@code spec/}) usam.
 *
 * @param number o número do cartão
 * @param brand a bandeira como o seu BIN é detectado
 * @param expiry {@code MM/YY}, de um a oito anos depois da data de referência
 */
public record TestPaymentCard(String number, CardBrand brand, String expiry) {

    /**
     * Todos os componentes, sob a chave que o objeto de TypeScript e o {@code spec/} usam, com a
     * bandeira como o seu código.
     *
     * @return um mapa imutável
     */
    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("number", number);
        map.put("brand", brand.code());
        map.put("expiry", expiry);
        return Collections.unmodifiableMap(map);
    }
}
