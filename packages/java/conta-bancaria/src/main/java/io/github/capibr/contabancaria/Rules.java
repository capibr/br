package io.github.capibr.contabancaria;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Function;

/**
 * A regra de dígito verificador de cada banco suportado (interna): {@link ContaBancaria} a lê.
 *
 * <p>Toda regra abaixo vem de um documento publicado pelo próprio banco; veja o README para os
 * documentos e as suas datas. Um banco só entra quando a sua regra está escrita ali.
 */
final class Rules {
    /** Os pesos do Santander para agência (4) + {@code 00} + conta (8), em ordem. */
    private static final int[] SANTANDER_WEIGHTS = {9, 7, 3, 1, 0, 0, 9, 7, 1, 3, 1, 9, 7, 3};

    /** Os bancos suportados, por código COMPE, em ordem crescente. */
    static final Map<String, BankRule> RULES = rules();

    private Rules() {}

    /**
     * O layout e os dígitos verificadores de um banco.
     *
     * @param accountLength dígitos do número da conta, sem o dígito verificador (números mais
     *     curtos são completados com zeros)
     * @param letter a letra que o banco usa como dígito verificador além de 0 a 9, ou {@code ""}
     * @param agencyDv os dígitos verificadores aceitos de uma agência de 4 dígitos, ou {@code null}
     *     quando a agência do banco não tem
     * @param accountDv os dígitos verificadores aceitos de uma conta, dada a agência e a conta
     *     completada com zeros
     */
    record BankRule(
            int accountLength,
            String letter,
            Function<String, List<String>> agencyDv,
            BiFunction<String, String, List<String>> accountDv) {}

    private static Map<String, BankRule> rules() {
        Map<String, BankRule> rules = new LinkedHashMap<>();
        rules.put(
                "001",
                new BankRule(
                        8,
                        "X",
                        agency -> List.of(mod11BancoDoBrasil(agency)),
                        (agency, account) -> List.of(mod11BancoDoBrasil(account))));
        rules.put(
                "033",
                new BankRule(
                        8, null, null, (agency, account) -> List.of(santander(agency, account))));
        rules.put(
                "237",
                new BankRule(
                        7,
                        "P",
                        agency -> mod11Bradesco(agency),
                        (agency, account) -> mod11Bradesco(account)));
        rules.put(
                "341",
                new BankRule(
                        5, null, null, (agency, account) -> List.of(mod10Itau(agency + account))));
        return rules;
    }

    /** O valor do dígito ASCII no {@code index} de {@code digits}. */
    private static int digit(String digits, int index) {
        return digits.charAt(index) - '0';
    }

    /**
     * Módulo 11 do Banco do Brasil: pesos de 9 a 2 a partir do dígito mais à direita (recomeçando
     * em 9 depois de 2), o dígito verificador é o resto da soma por 11, e resto 10 é {@code X}.
     * Usado no prefixo da agência e na conta ("código do cedente").
     */
    static String mod11BancoDoBrasil(String digits) {
        int sum = 0;
        int weight = 9;
        for (int i = digits.length() - 1; i >= 0; i--) {
            sum += digit(digits, i) * weight;
            weight = weight == 2 ? 9 : weight - 1;
        }
        int rest = sum % 11;
        return rest == 10 ? "X" : Integer.toString(rest);
    }

    /**
     * Módulo 11 do Bradesco: pesos de 2 a 7 a partir do dígito mais à direita (recomeçando em 2
     * depois de 7), o dígito verificador é 11 menos o resto da soma por 11; resto 0 dá {@code 0}, e
     * resto 1 dá {@code 0} ou {@code P} (o manual aceita os dois).
     */
    static List<String> mod11Bradesco(String digits) {
        int sum = 0;
        int weight = 2;
        for (int i = digits.length() - 1; i >= 0; i--) {
            sum += digit(digits, i) * weight;
            weight = weight == 7 ? 2 : weight + 1;
        }
        int rest = sum % 11;
        if (rest == 1) {
            return List.of("0", "P");
        }
        return List.of(Integer.toString((11 - rest) % 11));
    }

    /**
     * Módulo 10 do Itaú: pesos 2 e 1 alternados a partir do dígito mais à direita, os algarismos de
     * cada produto são somados, e o dígito verificador é 10 menos o resto da soma por 10 (0 quando
     * o resto é 0).
     */
    static String mod10Itau(String digits) {
        int sum = 0;
        int weight = 2;
        for (int i = digits.length() - 1; i >= 0; i--) {
            int product = digit(digits, i) * weight;
            sum += product / 10 + product % 10;
            weight = 3 - weight;
        }
        return Integer.toString((10 - sum % 10) % 10);
    }

    /**
     * Dígito verificador da conta do Santander: agência, {@code 00} e a conta de 8 dígitos
     * multiplicados por 9,7,3,1,0,0,9,7,1,3,1,9,7,3, guardando a unidade de cada produto; o dígito
     * verificador é 10 menos a unidade do total (0 quando ela é 0).
     */
    static String santander(String agency, String account) {
        String digits = agency + "00" + account;
        int sum = 0;
        for (int i = 0; i < SANTANDER_WEIGHTS.length; i++) {
            sum += (digit(digits, i) * SANTANDER_WEIGHTS[i]) % 10;
        }
        return Integer.toString((10 - sum % 10) % 10);
    }
}
