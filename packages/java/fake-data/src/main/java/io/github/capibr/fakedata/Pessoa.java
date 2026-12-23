package io.github.capibr.fakedata;

import java.time.LocalDate;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Uma pessoa fictícia cujos documentos combinam entre si e com o estado. Todo documento passa na
 * validação do seu próprio pacote; {@link #toMap()} dá as chaves e os valores que as outras
 * linguagens (e o {@code spec/}) usam.
 *
 * @param name nome e dois sobrenomes
 * @param sex o sexo
 * @param birthDate a data de nascimento
 * @param age idade em anos completos na data de referência
 * @param cpf o CPF
 * @param rg só o formato de um RG: nenhum estado publica um dígito verificador que se possa
 *     confirmar
 * @param cnh a CNH
 * @param tituloEleitor o título de eleitor, com o código de {@code uf} nas posições 9 e 10
 * @param pis o PIS
 * @param cns o CNS
 * @param uf o estado de residência
 * @param cep um CEP dentro das faixas de {@code uf}
 * @param phone um telefone fixo com um código de área de {@code uf}
 * @param mobile um celular com o mesmo código de área
 * @param email montado a partir do nome, num domínio reservado para testes ({@code example.com},
 *     {@code .net}, {@code .org})
 * @param pix uma chave PIX montada com os mesmos dados, ou {@code null} quando nenhuma foi pedida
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
     * Todos os componentes, sob a chave em camelCase que o objeto de TypeScript e o {@code spec/}
     * usam, na ordem de declaração: o sexo como o seu código, a data de nascimento como {@code
     * YYYY-MM-DD} e a chave PIX como o seu próprio mapa (ou {@code null}).
     *
     * @return um mapa imutável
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
