package io.github.capibr.chavenfe;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Everything the 44 characters of a valid access key say, as {@link ChaveNfe#parse()} returns it.
 *
 * <p>The components mirror the TypeScript {@code ChaveNfeInfo} interface, the PHP class and the
 * Python dataclass of the same name; {@link #toMap()} gives the camelCase keys the other languages
 * (and {@code spec/}) use.
 *
 * @param uf the state of the issuer, e.g. {@code "SP"} (from cUF, positions 1 and 2)
 * @param ufCode the IBGE code of the state, e.g. {@code "35"} (cUF)
 * @param year year of issue, 2000 plus the two digits of AAMM (positions 3 and 4)
 * @param month month of issue, 1 to 12 (positions 5 and 6)
 * @param issuer the issuer: a 14-character CNPJ, or an 11-digit CPF (positions 7 to 20)
 * @param issuerType {@code CNPJ} or {@code CPF}
 * @param model the model code, e.g. {@code "55"} (mod, positions 21 and 22)
 * @param modelName the model name, e.g. {@code "NF-e"}
 * @param modelType the model as a short identifier, e.g. {@code "nfe"} (also {@code meta().type()})
 * @param series the series, 3 digits (serie, positions 23 to 25)
 * @param number the document number, 9 digits (positions 26 to 34)
 * @param emissionType the form of issue (tpEmis, position 35)
 * @param site the authorizer site (nSiteAutoriz) of NFCom, NF3e, NFAg, NFGas and DC-e, else {@code
 *     null}
 * @param issuerKind the kind of issuer (tpEmit) of the DC-e, else {@code null}
 * @param numericCode the numeric code (cNF and its equivalents): 8 digits, or 7 or 6 in some models
 * @param checkDigit the check digit (cDV, position 44)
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
     * Every component, under the camelCase key the TypeScript object and {@code spec/} use, in
     * declaration order, with the issuer type as its code.
     *
     * @return an unmodifiable map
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
