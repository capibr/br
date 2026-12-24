package io.github.capibr.cfop;

import java.time.LocalDate;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Um Código Fiscal de Operações e Prestações (CFOP) da Tabela de CFOP do Informe Técnico 2023.002
 * do Portal da NF-e, com os indicadores da tabela em nomes em inglês.
 *
 * <p>Espelha a interface {@code CfopInfo} de TypeScript, a classe {@code CfopInfo} de PHP e a
 * dataclass de Python; {@link #toMap()} dá as chaves e os valores (as datas como {@code
 * yyyy-mm-dd}) que as outras linguagens (e o {@code spec/}) usam.
 *
 * @param code o código de quatro dígitos, como {@code "5102"}
 * @param formatted o código com o ponto depois do primeiro dígito, como {@code "5.102"}
 * @param title o título do CFOP, como a tabela o escreve
 * @param description a descrição (nota explicativa) do CFOP, como a tabela a escreve
 * @param startDate o início de vigência
 * @param endDate o último dia de vigência, ou {@code null} quando o código não tem fim
 * @param direction entrada (1, 2 e 3) ou saída (5, 6 e 7)
 * @param scope estadual (1 e 5), interestadual (2 e 6) ou com o exterior (3 e 7)
 * @param allowedInNfe {@code indNFe}: o CFOP é aceito na NF-e
 * @param communication {@code indComunica}: CFOP de prestação de serviço de comunicação
 * @param transport {@code indTransp}: CFOP de prestação de serviço de transporte ou ligado a ela
 * @param goodsReturn {@code indDevol}: CFOP de devolução
 * @param shipmentReturn {@code indRetor}: CFOP de retorno (a volta do que saiu em remessa)
 * @param annulment {@code indAnula}: CFOP de anulação de valor
 * @param shipment {@code indRemes}: CFOP de remessa
 * @param fuel {@code indComb} diferente de 0: CFOP de combustível ou lubrificante
 * @param fuelIndicator o valor de {@code indComb} como a tabela o traz (0, 1 ou 2)
 * @param ibsCbsOnlyTaxpayer {@code indExcIBSCBS}: CFOP marcado para o contribuinte exclusivo do IBS
 *     e da CBS (o que não é contribuinte do ICMS)
 */
public record CfopInfo(
        String code,
        String formatted,
        String title,
        String description,
        LocalDate startDate,
        LocalDate endDate,
        CfopDirection direction,
        CfopScope scope,
        boolean allowedInNfe,
        boolean communication,
        boolean transport,
        boolean goodsReturn,
        boolean shipmentReturn,
        boolean annulment,
        boolean shipment,
        boolean fuel,
        int fuelIndicator,
        boolean ibsCbsOnlyTaxpayer) {

    /**
     * Os componentes como dados simples, no formato do objeto de TypeScript: as datas como {@code
     * yyyy-mm-dd} ({@code endDate} {@code null} quando não há fim) e o sentido e o alcance como o
     * seu código.
     *
     * @return um mapa imutável
     */
    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("code", code);
        map.put("formatted", formatted);
        map.put("title", title);
        map.put("description", description);
        map.put("startDate", startDate.toString());
        map.put("endDate", endDate == null ? null : endDate.toString());
        map.put("direction", direction.code());
        map.put("scope", scope.code());
        map.put("allowedInNfe", allowedInNfe);
        map.put("communication", communication);
        map.put("transport", transport);
        map.put("goodsReturn", goodsReturn);
        map.put("shipmentReturn", shipmentReturn);
        map.put("annulment", annulment);
        map.put("shipment", shipment);
        map.put("fuel", fuel);
        map.put("fuelIndicator", fuelIndicator);
        map.put("ibsCbsOnlyTaxpayer", ibsCbsOnlyTaxpayer);
        return Collections.unmodifiableMap(map);
    }
}
