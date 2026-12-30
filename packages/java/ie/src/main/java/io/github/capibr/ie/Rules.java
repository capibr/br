package io.github.capibr.ie;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiPredicate;

/**
 * A regra de IE de cada estado (interna).
 *
 * <p>{@link Ie} confere o tamanho, o prefixo e se os dígitos não são todos iguais antes de chamar a
 * verificação da regra, então a verificação recebe só dígitos de um tamanho aceito. Ela também
 * recebe a entrada bruta, de que São Paulo precisa para distinguir um produtor rural ({@code P} na
 * frente) de uma IE comercial.
 */
final class Rules {
    /**
     * MG, primeiro dígito verificador: pesos 1 e 2 alternados depois de inserir um 0 após o
     * terceiro dígito.
     */
    private static final int[] MG_WEIGHTS = {1, 2, 1, 1, 2, 1, 2, 1, 2, 1, 2};

    /**
     * PE, formato de 14 dígitos (antigo CACEPE): pesos de 1 a 9 a partir da direita, começando em
     * 2.
     */
    private static final int[] PE_OLD_WEIGHTS = {5, 4, 3, 2, 1, 9, 8, 7, 6, 5, 4, 3, 2};

    /** RR: pesos de 1 a 8. */
    private static final int[] RR_WEIGHTS = {1, 2, 3, 4, 5, 6, 7, 8};

    /** SP, primeiro dígito verificador: pesos sobre os 8 primeiros dígitos. */
    private static final int[] SP_WEIGHTS = {1, 3, 4, 5, 6, 7, 8, 10};

    /** A regra de cada estado. */
    static final Map<StateEnum, Rule> RULES = rules();

    private Rules() {}

    /**
     * Como um estado escreve a sua IE: os tamanhos aceitos, os dígitos iniciais fixos e a
     * verificação, que recebe os dígitos e a entrada bruta.
     */
    record Rule(List<Integer> lengths, String prefix, BiPredicate<String, String> check) {}

    private static Map<StateEnum, Rule> rules() {
        Map<StateEnum, Rule> map = new EnumMap<>(StateEnum.class);
        map.put(StateEnum.RO, new Rule(List.of(9, 14), "", Rules::ro));
        map.put(StateEnum.AC, new Rule(List.of(13), "01", Rules::acDf));
        map.put(StateEnum.AM, new Rule(List.of(9), "04", Rules::singleMod11));
        map.put(StateEnum.RR, new Rule(List.of(9), "", Rules::rr));
        map.put(StateEnum.PA, new Rule(List.of(9), "15", Rules::singleMod11));
        map.put(StateEnum.AP, new Rule(List.of(9), "03", Rules::ap));
        map.put(StateEnum.TO, new Rule(List.of(9, 11), "", Rules::to));
        map.put(StateEnum.MA, new Rule(List.of(9), "12", Rules::singleMod11));
        map.put(StateEnum.PI, new Rule(List.of(9), "", Rules::singleMod11));
        map.put(StateEnum.CE, new Rule(List.of(9), "", Rules::singleMod11));
        map.put(StateEnum.RN, new Rule(List.of(9, 10), "20", Rules::singleMod11));
        map.put(StateEnum.PB, new Rule(List.of(9), "", Rules::singleMod11));
        map.put(StateEnum.PE, new Rule(List.of(9, 14), "", Rules::pe));
        map.put(StateEnum.AL, new Rule(List.of(9), "24", Rules::al));
        map.put(StateEnum.SE, new Rule(List.of(9), "", Rules::singleMod11));
        map.put(StateEnum.BA, new Rule(List.of(8, 9), "", Rules::ba));
        map.put(StateEnum.MG, new Rule(List.of(13), "", Rules::mg));
        map.put(StateEnum.ES, new Rule(List.of(9), "", Rules::singleMod11));
        map.put(StateEnum.RJ, new Rule(List.of(8), "", Rules::rj));
        map.put(StateEnum.SP, new Rule(List.of(12), "", Rules::sp));
        map.put(StateEnum.PR, new Rule(List.of(10), "", Rules::pr));
        map.put(StateEnum.SC, new Rule(List.of(9), "", Rules::singleMod11));
        map.put(StateEnum.RS, new Rule(List.of(10), "", Rules::rs));
        map.put(StateEnum.MS, new Rule(List.of(9), "28", Rules::singleMod11));
        map.put(StateEnum.MT, new Rule(List.of(11), "", Rules::mt));
        map.put(StateEnum.GO, new Rule(List.of(9), "", Rules::go));
        map.put(StateEnum.DF, new Rule(List.of(13), "07", Rules::acDf));
        return map;
    }

    /** Soma de cada dígito inicial de {@code digits} vezes o seu peso (um peso por dígito). */
    static int weightedSum(String digits, int[] weights) {
        int sum = 0;
        for (int i = 0; i < weights.length; i++) {
            sum += (digits.charAt(i) - '0') * weights[i];
        }
        return sum;
    }

    /** Como {@link #weightedSum}, mas soma os algarismos de cada produto (12 conta 1 + 2): MG. */
    static int weightedDigitSum(String digits, int[] weights) {
        int sum = 0;
        for (int i = 0; i < weights.length; i++) {
            int product = (digits.charAt(i) - '0') * weights[i];
            sum += product / 10 + product % 10;
        }
        return sum;
    }

    /** Pesos de {@code count + 1} até 2, um por dígito (8 dígitos: 9, 8, 7, 6, 5, 4, 3, 2). */
    static int[] descending(int count) {
        int[] weights = new int[count];
        for (int i = 0; i < count; i++) {
            weights[i] = count + 1 - i;
        }
        return weights;
    }

    /**
     * Pesos de 2 até {@code maximum} lidos da direita, recomeçando em 2, um por dígito (11 dígitos
     * até 9: 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2).
     */
    static int[] cyclic(int count, int maximum) {
        int[] weights = new int[count];
        for (int i = 0; i < count; i++) {
            weights[i] = 2 + (count - 1 - i) % (maximum - 1);
        }
        return weights;
    }

    /** Módulo 11: resto 0 ou 1 dá 0; qualquer outro dá 11 menos o resto. */
    static int mod11(int total) {
        int rest = total % 11;
        return rest < 2 ? 0 : 11 - rest;
    }

    /** 11 menos o resto por 11, descartando a dezena (10 dá 0, 11 dá 1). */
    static int mod11DropTen(int total) {
        return (11 - total % 11) % 10;
    }

    /** Módulo 10: 10 menos o resto, e 0 quando o resto é 0. */
    static int mod10(int total) {
        return (10 - total % 10) % 10;
    }

    /** Verdadeiro quando {@code digits} termina com os dígitos verificadores dados, na ordem. */
    static boolean endsWith(String digits, int... checkDigits) {
        StringBuilder suffix = new StringBuilder();
        for (int digit : checkDigits) {
            suffix.append(digit);
        }
        return digits.endsWith(suffix.toString());
    }

    /**
     * Um dígito verificador de módulo 11 no fim, sobre os dígitos anteriores, com {@code weights}.
     */
    static boolean lastMod11(String digits, int[] weights) {
        return endsWith(digits, mod11(weightedSum(digits, weights)));
    }

    /** Um dígito verificador de módulo 11 no fim, com pesos decrescentes até 2. */
    static boolean singleMod11(String digits, String raw) {
        return lastMod11(digits, descending(digits.length() - 1));
    }

    /** AC e DF: dois dígitos verificadores de módulo 11, pesos de 2 a 9 a partir da direita. */
    static boolean acDf(String digits, String raw) {
        return endsWith(
                digits,
                mod11(weightedSum(digits, cyclic(11, 9))),
                mod11(weightedSum(digits, cyclic(12, 9))));
    }

    /** AL: a soma ponderada vezes 10, módulo 11, em que 10 dá 0. */
    static boolean al(String digits, String raw) {
        return endsWith(digits, weightedSum(digits, descending(8)) * 10 % 11 % 10);
    }

    /**
     * AP: módulo 11 com duas constantes que dependem da faixa dos 8 primeiros dígitos. De 03000001
     * a 03017000, soma 5 ao total; de 03017001 a 03019022, soma 9 e transforma um resultado 11 em
     * 1. Fora dessas faixas nada é somado e 11 dá 0.
     */
    static boolean ap(String digits, String raw) {
        String base = digits.substring(0, 8);
        boolean first = between(base, "03000001", "03017000");
        boolean second = between(base, "03017001", "03019022");
        int extra = first ? 5 : second ? 9 : 0;
        int dv = 11 - (weightedSum(digits, descending(8)) + extra) % 11;
        return endsWith(digits, dv == 11 ? (second ? 1 : 0) : dv % 10);
    }

    /**
     * BA: 8 ou 9 dígitos, dois dígitos verificadores; o segundo é calculado primeiro. O primeiro
     * dígito verificador é calculado sobre o corpo mais o segundo. O primeiro dígito (IE de 8
     * dígitos) ou o segundo (IE de 9 dígitos) escolhe o módulo: 6, 7 ou 9 é módulo 11, qualquer
     * outro é módulo 10. Fonte: SINTEGRA, roteiro de crítica da IE da Bahia.
     */
    static boolean ba(String digits, String raw) {
        int length = digits.length();
        boolean eleven = "679".indexOf(digits.charAt(length - 8)) >= 0;
        int dv2 = module(eleven, weightedSum(digits, descending(length - 2)));
        int dv1 =
                module(
                        eleven,
                        weightedSum(digits.substring(0, length - 2) + dv2, descending(length - 1)));
        return endsWith(digits, dv1, dv2);
    }

    /** GO: módulo 11, exceto que resto 1 dá 1 de 10103105 a 10119997. */
    static boolean go(String digits, String raw) {
        int total = weightedSum(digits, descending(8));
        boolean special =
                total % 11 == 1 && between(digits.substring(0, 8), "10103105", "10119997");
        return endsWith(digits, special ? 1 : mod11(total));
    }

    /**
     * MG: módulo 10 sobre os algarismos dos produtos, depois módulo 11. O primeiro dígito
     * verificador é o módulo 10 sobre os algarismos dos produtos, com pesos 1 e 2 alternados sobre
     * os 11 primeiros dígitos depois de inserir um 0 após o terceiro (então os pesos ficam 1, 2, 1
     * e depois 1, 2, 1, 2, ...). O segundo é módulo 11 sobre os 12 primeiros dígitos, pesos de 2 a
     * 11 a partir da direita.
     */
    static boolean mg(String digits, String raw) {
        return endsWith(
                digits,
                mod10(weightedDigitSum(digits, MG_WEIGHTS)),
                mod11(weightedSum(digits, cyclic(12, 11))));
    }

    /**
     * PE: 9 dígitos (eFisco) com dois dígitos verificadores de módulo 11, ou os antigos 14 dígitos
     * com um só, em que um resultado acima de 9 descarta a dezena. Fonte: SINTEGRA, roteiro de
     * crítica da IE de Pernambuco.
     */
    static boolean pe(String digits, String raw) {
        if (digits.length() == 14) {
            return endsWith(digits, mod11DropTen(weightedSum(digits, PE_OLD_WEIGHTS)));
        }
        return endsWith(
                digits,
                mod11(weightedSum(digits, descending(7))),
                mod11(weightedSum(digits, descending(8))));
    }

    /** PR: dois dígitos verificadores de módulo 11, pesos de 2 a 7 a partir da direita. */
    static boolean pr(String digits, String raw) {
        return endsWith(
                digits,
                mod11(weightedSum(digits, cyclic(8, 7))),
                mod11(weightedSum(digits, cyclic(9, 7))));
    }

    /**
     * RO: 14 dígitos ou os antigos 9, com um dígito verificador de 11 menos o resto por 11, e um
     * resultado 10 ou 11 descarta a dezena; nos 9 dígitos, o verificador cobre só do 4º ao 8º
     * dígito.
     */
    static boolean ro(String digits, String raw) {
        if (digits.length() == 14) {
            return endsWith(digits, mod11DropTen(weightedSum(digits, cyclic(13, 9))));
        }
        return endsWith(digits, mod11DropTen(weightedSum(digits.substring(3), descending(5))));
    }

    /** RR: a soma ponderada (pesos de 1 a 8) módulo 9. */
    static boolean rr(String digits, String raw) {
        return endsWith(digits, weightedSum(digits, RR_WEIGHTS) % 9);
    }

    /** SP: o resto da soma por 11 é o dígito verificador, e 10 dá 0. */
    static int spDigit(int total) {
        return total % 11 % 10;
    }

    /**
     * SP: 12 dígitos, com um ou dois dígitos verificadores. O nono é dígito verificador sobre os 8
     * primeiros; uma IE comercial tem um segundo no fim, sobre os 11 primeiros. A IE de produtor
     * rural começa com {@code P} (maiúsculo ou minúsculo, depois dos caracteres que o trim() de PHP
     * remove) e tem só o primeiro.
     */
    static boolean sp(String digits, String raw) {
        boolean first = digits.charAt(8) - '0' == spDigit(weightedSum(digits, SP_WEIGHTS));
        String trimmed = StateEnum.trim(raw);
        if (trimmed.startsWith("P") || trimmed.startsWith("p")) {
            return first;
        }
        return first && endsWith(digits, spDigit(weightedSum(digits, cyclic(11, 10))));
    }

    /**
     * TO: 9 dígitos com um dígito verificador de módulo 11, ou 11 dígitos com código de tipo: o
     * terceiro e o quarto dígitos são um código de tipo (01, 02, 03 ou 99) deixado fora do cálculo.
     */
    static boolean to(String digits, String raw) {
        if (digits.length() == 9) {
            return singleMod11(digits, raw);
        }
        return List.of("01", "02", "03", "99").contains(digits.substring(2, 4))
                && lastMod11(digits.substring(0, 2) + digits.substring(4), descending(8));
    }

    /** RJ: um dígito verificador de módulo 11, pesos de 2 a 7 a partir da direita. */
    static boolean rj(String digits, String raw) {
        return lastMod11(digits, cyclic(7, 7));
    }

    /** RS: módulo 11 sobre os 9 primeiros dígitos, pesos 2, 9, 8, 7, 6, 5, 4, 3, 2. */
    static boolean rs(String digits, String raw) {
        return lastMod11(digits, cyclic(9, 9));
    }

    /** MT: um dígito verificador de módulo 11, pesos de 2 a 9 a partir da direita. */
    static boolean mt(String digits, String raw) {
        return lastMod11(digits, cyclic(10, 9));
    }

    /** Módulo 11 quando {@code eleven}, módulo 10 nos outros casos (BA). */
    private static int module(boolean eleven, int total) {
        return eleven ? mod11(total) : mod10(total);
    }

    /** Verdadeiro quando {@code value} está entre {@code low} e {@code high}, os dois incluídos. */
    private static boolean between(String value, String low, String high) {
        return value.compareTo(low) >= 0 && value.compareTo(high) <= 0;
    }
}
