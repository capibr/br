package io.github.capibr.fakedata;

import java.time.LocalDate;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Uma empresa fictícia cujos documentos combinam entre si e com o estado; {@link #toMap()} dá as
 * chaves e os valores que as outras linguagens (e o {@code spec/}) usam.
 *
 * @param legalName a razão social
 * @param tradeName o nome fantasia
 * @param cnpj o CNPJ, numérico ou alfanumérico
 * @param ie uma Inscrição Estadual válida para {@code uf}, sem máscara
 * @param uf o estado da sede
 * @param openingDate de 30 dias a cerca de 40 anos antes da data de referência
 * @param cep um CEP dentro das faixas de {@code uf}
 * @param phone um telefone fixo com um código de área de {@code uf}
 * @param email num subdomínio de {@code example.com}, reservado para testes
 */
public record Company(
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
     * Todos os componentes, sob a chave em camelCase que o objeto de TypeScript e o {@code spec/}
     * usam, na ordem de declaração, com a data de abertura como {@code YYYY-MM-DD}.
     *
     * @return um mapa imutável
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
