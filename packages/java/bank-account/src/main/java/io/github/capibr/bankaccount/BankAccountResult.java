package io.github.capibr.bankaccount;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Resultado completo de {@link BankAccount#validate(String, String, String)}. Espelha o {@code
 * BankAccountResult} de TypeScript e a classe de PHP e a dataclass de Python de mesmo nome; {@link
 * #toMap()} dá as chaves que as outras linguagens (e o {@code spec/}) usam.
 *
 * @param valid se a agência e a conta são válidas, dígitos verificadores incluídos
 * @param reason por que não, ou {@code null} quando válidas
 * @param field a entrada a que o motivo se refere, ou {@code null} quando válidas
 * @param bank o código COMPE de três dígitos do banco ({@code "001"}), ou {@code null} quando o
 *     código não tem esse formato
 * @param branch a agência como {@link BankAccount#strip(String)} a dá
 * @param account a conta como {@link BankAccount#strip(String)} a dá
 */
public record BankAccountResult(
        boolean valid,
        BankAccountReason reason,
        BankAccountField field,
        String bank,
        String branch,
        String account) {

    /**
     * Os componentes como dados simples, no formato do objeto de TypeScript, com o motivo e o campo
     * como os seus códigos.
     *
     * @return um mapa imutável
     */
    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("valid", valid);
        map.put("reason", reason == null ? null : reason.code());
        map.put("field", field == null ? null : field.code());
        map.put("bank", bank);
        map.put("branch", branch);
        map.put("account", account);
        return Collections.unmodifiableMap(map);
    }
}
