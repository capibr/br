package io.github.capibr.gerador;

import io.github.capibr.cartao.CardBrand;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A fake payment card, for tests only: it passes Luhn but no issuer ever made it. {@link #toMap()}
 * gives the keys and values the other languages (and {@code spec/}) use.
 *
 * @param number the card number
 * @param brand the brand its BIN is detected as
 * @param expiry {@code MM/YY}, one to eight years after the reference date
 */
public record CartaoTeste(String number, CardBrand brand, String expiry) {

    /**
     * Every component, under the key the TypeScript object and {@code spec/} use, with the brand as
     * its code.
     *
     * @return an unmodifiable map
     */
    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("number", number);
        map.put("brand", brand.code());
        map.put("expiry", expiry);
        return Collections.unmodifiableMap(map);
    }
}
