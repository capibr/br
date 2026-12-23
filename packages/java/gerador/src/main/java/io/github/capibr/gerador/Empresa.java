package io.github.capibr.gerador;

import java.time.LocalDate;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A fake company whose documents agree with each other and with the state; {@link #toMap()} gives
 * the keys and values the other languages (and {@code spec/}) use.
 *
 * @param legalName the razão social
 * @param tradeName the nome fantasia
 * @param cnpj the CNPJ, numeric or alphanumeric
 * @param ie an Inscrição Estadual valid for {@code uf}, unmasked
 * @param uf the state of the head office
 * @param openingDate from 30 days to about 40 years before the reference date
 * @param cep a CEP inside the ranges of {@code uf}
 * @param phone a landline with an area code of {@code uf}
 * @param email on a subdomain of {@code example.com}, reserved for tests
 */
public record Empresa(
        String legalName,
        String tradeName,
        String cnpj,
        String ie,
        String uf,
        LocalDate openingDate,
        String cep,
        String phone,
        String email) {

    /**
     * Every component, under the camelCase key the TypeScript object and {@code spec/} use, in
     * declaration order, with the opening date as {@code YYYY-MM-DD}.
     *
     * @return an unmodifiable map
     */
    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("legalName", legalName);
        map.put("tradeName", tradeName);
        map.put("cnpj", cnpj);
        map.put("ie", ie);
        map.put("uf", uf);
        map.put("openingDate", openingDate.toString());
        map.put("cep", cep);
        map.put("phone", phone);
        map.put("email", email);
        return Collections.unmodifiableMap(map);
    }
}
