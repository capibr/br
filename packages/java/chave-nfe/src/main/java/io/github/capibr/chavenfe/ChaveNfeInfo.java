package io.github.capibr.chavenfe;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Tudo o que os 44 caracteres de uma chave de acesso válida dizem, como {@link ChaveNfe#parse()} o
 * devolve.
 *
 * <p>Os componentes espelham a interface {@code ChaveNfeInfo} de TypeScript e a classe de PHP e a
 * dataclass de Python de mesmo nome; {@link #toMap()} dá as chaves em camelCase que as outras
 * linguagens (e o {@code spec/}) usam.
 *
 * @param uf o estado do emitente, por exemplo {@code "SP"} (de cUF, posições 1 e 2)
 * @param ufCode o código do IBGE do estado, por exemplo {@code "35"} (cUF)
 * @param year ano de emissão, 2000 mais os dois dígitos de AAMM (posições 3 e 4)
 * @param month mês de emissão, de 1 a 12 (posições 5 e 6)
 * @param issuer o emitente: um CNPJ de 14 caracteres ou um CPF de 11 dígitos (posições 7 a 20)
 * @param issuerType {@code CNPJ} ou {@code CPF}
 * @param model o código do modelo, por exemplo {@code "55"} (mod, posições 21 e 22)
 * @param modelName o nome do modelo, por exemplo {@code "NF-e"}
 * @param modelType o modelo como identificador curto, por exemplo {@code "nfe"} (também {@code
 *     meta().type()})
 * @param series a série, 3 dígitos (serie, posições 23 a 25)
 * @param number o número do documento, 9 dígitos (posições 26 a 34)
 * @param emissionType a forma de emissão (tpEmis, posição 35)
 * @param site o site autorizador (nSiteAutoriz) de NFCom, NF3e, NFAg, NFGas e DC-e, senão {@code
 *     null}
 * @param issuerKind o tipo de emitente (tpEmit) da DC-e, senão {@code null}
 * @param numericCode o código numérico (cNF e equivalentes): 8 dígitos, ou 7 ou 6 em alguns modelos
 * @param checkDigit o dígito verificador (cDV, posição 44)
 */
public record ChaveNfeInfo(
        String uf,
        String ufCode,
        int year,
        int month,
        String issuer,
        IssuerType issuerType,
        String model,
        String modelName,
        String modelType,
        String series,
        String number,
        String emissionType,
        String site,
        String issuerKind,
        String numericCode,
        String checkDigit) {

    /**
     * Todos os componentes, sob a chave em camelCase que o objeto de TypeScript e o {@code spec/}
     * usam, na ordem de declaração, com o tipo de emitente como o seu código.
     *
     * @return um mapa imutável
     */
    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("uf", uf);
        map.put("ufCode", ufCode);
        map.put("year", year);
        map.put("month", month);
        map.put("issuer", issuer);
        map.put("issuerType", issuerType.code());
        map.put("model", model);
        map.put("modelName", modelName);
        map.put("modelType", modelType);
        map.put("series", series);
        map.put("number", number);
        map.put("emissionType", emissionType);
        map.put("site", site);
        map.put("issuerKind", issuerKind);
        map.put("numericCode", numericCode);
        map.put("checkDigit", checkDigit);
        return Collections.unmodifiableMap(map);
    }
}
