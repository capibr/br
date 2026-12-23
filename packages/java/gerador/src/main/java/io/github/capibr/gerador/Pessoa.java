package io.github.capibr.gerador;

import java.time.LocalDate;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A fake person whose documents agree with each other and with the state. Every document passes its
 * own package's validation; {@link #toMap()} gives the keys and values the other languages (and
 * {@code spec/}) use.
 *
 * @param name first name and two surnames
 * @param sex the sex
 * @param birthDate the date of birth
 * @param age age in whole years on the reference date
 * @param cpf the CPF
 * @param rg the shape of an RG only: no state publishes a check digit that could be confirmed
 * @param cnh the CNH
 * @param tituloEleitor the título de eleitor, with the code of {@code uf} in positions 9 and 10
 * @param pis the PIS
 * @param cns the CNS
 * @param uf the state of residence
 * @param cep a CEP inside the ranges of {@code uf}
 * @param phone a landline with an area code of {@code uf}
 * @param mobile a mobile with the same area code
 * @param email built from the name, on a domain reserved for tests ({@code example.com}, {@code
 *     .net}, {@code .org})
 * @param pix a PIX key built from the same data, or {@code null} when none was asked for
 */
public record Pessoa(
        String name,
        Sex sex,
        LocalDate birthDate,
        int age,
        String cpf,
        String rg,
        String cnh,
        String tituloEleitor,
        String pis,
        String cns,
        String uf,
        String cep,
        String phone,
        String mobile,
        String email,
        PixKey pix) {

    /**
     * Every component, under the camelCase key the TypeScript object and {@code spec/} use, in
     * declaration order: the sex as its code, the birth date as {@code YYYY-MM-DD} and the PIX key
     * as its own map (or {@code null}).
     *
     * @return an unmodifiable map
     */
    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("name", name);
        map.put("sex", sex.code());
        map.put("birthDate", birthDate.toString());
        map.put("age", age);
        map.put("cpf", cpf);
        map.put("rg", rg);
        map.put("cnh", cnh);
        map.put("tituloEleitor", tituloEleitor);
        map.put("pis", pis);
        map.put("cns", cns);
        map.put("uf", uf);
        map.put("cep", cep);
        map.put("phone", phone);
        map.put("mobile", mobile);
        map.put("email", email);
        map.put("pix", pix == null ? null : pix.toMap());
        return Collections.unmodifiableMap(map);
    }
}
