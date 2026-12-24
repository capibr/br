package io.github.capibr.bankaccount;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Uma agência e uma conta, como {@link BankAccount#format(String, String, String)} e {@link
 * BankAccount#generate(String)} as dão.
 *
 * @param branch a agência, com o dígito verificador quando a agência do banco tem um
 * @param account a conta com o dígito verificador
 */
public record BranchAndAccount(String branch, String account) {

    /**
     * Os componentes como dados simples, no formato do objeto de TypeScript.
     *
     * @return um mapa imutável com as chaves {@code "branch"} e {@code "account"}
     */
    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("branch", branch);
        map.put("account", account);
        return Collections.unmodifiableMap(map);
    }
}
