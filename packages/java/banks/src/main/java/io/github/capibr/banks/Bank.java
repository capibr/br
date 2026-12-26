package io.github.capibr.banks;

import java.time.LocalDate;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Um participante do STR (Sistema de Transferência de Reservas), pela lista do Banco Central.
 *
 * <p>Espelha a interface {@code Bank} de TypeScript, a classe {@code Bank} de PHP e a dataclass de
 * Python; {@link #toMap()} dá as chaves e a data {@code AAAA-MM-DD} que as outras linguagens (e o
 * {@code spec/}) usam.
 *
 * @param ispb o ISPB de 8 dígitos, o identificador do participante no sistema de pagamentos ({@code
 *     "00000000"})
 * @param shortName o nome reduzido, como a lista o traz ({@code "BCO DO BRASIL S.A."})
 * @param code o código de três dígitos (o antigo código COMPE, {@code "001"}), ou {@code null} para
 *     um participante sem ele: os sistemas do Banco Central e as câmaras (Selic, CIP, B3), que a
 *     lista marca com {@code n/a} ou {@code 0}
 * @param compe verdadeiro quando o participante está na Compe
 * @param mainAccess o acesso principal ao STR: {@code "RSFN"} ou {@code "Internet"}
 * @param fullName o nome completo, como a lista o traz
 * @param startDate o início da operação
 */
public record Bank(
        String ispb,
        String shortName,
        String code,
        boolean compe,
        String mainAccess,
        String fullName,
        LocalDate startDate) {
    /**
     * Confere os componentes obrigatórios.
     *
     * @throws NullPointerException quando um componente que não é {@code code} é {@code null}
     */
    public Bank {
        Objects.requireNonNull(ispb, "ispb");
        Objects.requireNonNull(shortName, "shortName");
        Objects.requireNonNull(mainAccess, "mainAccess");
        Objects.requireNonNull(fullName, "fullName");
        Objects.requireNonNull(startDate, "startDate");
    }

    /**
     * Os componentes como dados simples, no formato do objeto de TypeScript: {@code ispb}, {@code
     * shortName}, {@code code}, {@code compe}, {@code mainAccess}, {@code fullName} e {@code
     * startDate} (como {@code AAAA-MM-DD}).
     *
     * @return um mapa imutável, com {@code code} {@code null} num participante sem código
     */
    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("ispb", ispb);
        map.put("shortName", shortName);
        map.put("code", code);
        map.put("compe", compe);
        map.put("mainAccess", mainAccess);
        map.put("fullName", fullName);
        map.put("startDate", startDate.toString());
        return Collections.unmodifiableMap(map);
    }
}
