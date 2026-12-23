package io.github.capibr.contabancaria;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Resultado completo de {@link ContaBancaria#validate(String, String, String)}. Espelha o {@code
 * ContaBancariaResult} de TypeScript e a classe de PHP e a dataclass de Python de mesmo nome;
 * {@link #toMap()} dá as chaves que as outras linguagens (e o {@code spec/}) usam.
 *
 * @param valid se a agência e a conta são válidas, dígitos verificadores incluídos
 * @param reason por que não, ou {@code null} quando válidas
 * @param field a entrada a que o motivo se refere, ou {@code null} quando válidas
 * @param bank o código COMPE de três dígitos do banco ({@code "001"}), ou {@code null} quando o
 *     código não tem esse formato
 * @param agencia a agência como {@link ContaBancaria#strip(String)} a dá
 * @param conta a conta como {@link ContaBancaria#strip(String)} a dá
 */
public record ContaBancariaResult(
        boolean valid,
        ContaBancariaReason reason,
        ContaBancariaField field,
        String bank,
        String agencia,
        String conta) {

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
        map.put("agencia", agencia);
        map.put("conta", conta);
        return Collections.unmodifiableMap(map);
    }
}
