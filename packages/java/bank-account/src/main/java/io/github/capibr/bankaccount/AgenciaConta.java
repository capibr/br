package io.github.capibr.contabancaria;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Uma agência e uma conta, como {@link ContaBancaria#format(String, String, String)} e {@link
 * ContaBancaria#generate(String)} as dão.
 *
 * @param agencia a agência, com o dígito verificador quando a agência do banco tem um
 * @param conta a conta com o dígito verificador
 */
public record AgenciaConta(String agencia, String conta) {

    /**
     * Os componentes como dados simples, no formato do objeto de TypeScript.
     *
     * @return um mapa imutável com as chaves {@code "agencia"} e {@code "conta"}
     */
    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("agencia", agencia);
        map.put("conta", conta);
        return Collections.unmodifiableMap(map);
    }
}
