package io.github.capibr.banks;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Os participantes do STR, pela lista do Banco Central (ParticipantesSTR.csv): busca pelo código de
 * três dígitos e pelo ISPB.
 *
 * <p>Um código é lido como número ({@code 1}) ou como string de 1 a 3 dígitos ASCII; um ISPB, como
 * número ou string de 1 a 8 dígitos ASCII. Nos dois, os espaços em branco ASCII saem de qualquer
 * posição e o valor é completado com zeros à esquerda. Um participante sem código (Selic, CIP, B3)
 * só é achado pelo ISPB.
 */
public final class Banks {
    /** O espaço em branco ASCII, que sai de qualquer posição de um código ou ISPB digitado. */
    private static final Pattern WHITESPACE = Pattern.compile("[\\t\\n\\x0B\\f\\r ]");

    /** Um código: de 1 a 3 dígitos ASCII. */
    private static final Pattern CODE = Pattern.compile("[0-9]{1,3}");

    /** Um ISPB: de 1 a 8 dígitos ASCII. */
    private static final Pattern ISPB = Pattern.compile("[0-9]{1,8}");

    /** Os participantes com código de três dígitos, pelo código. */
    private static final Map<String, Bank> BY_CODE = byCode();

    /** Todos os participantes, pelo ISPB. */
    private static final Map<String, Bank> BY_ISPB = byIspb();

    private Banks() {}

    /**
     * O participante com o código de três dígitos dado como string.
     *
     * @param code o código, por exemplo {@code "001"} ou {@code " 341 "}
     * @return o participante, ou vazio quando o valor não tem forma de código (ou é {@code null})
     *     ou nenhum participante o tem
     */
    public static Optional<Bank> findByCode(String code) {
        return find(BY_CODE, code, CODE, 3);
    }

    /**
     * O participante com o código de três dígitos dado como número.
     *
     * @param code o código, por exemplo {@code 1} ou {@code 341}
     * @return o participante, ou vazio quando nenhum participante tem o código
     */
    public static Optional<Bank> findByCode(int code) {
        return findByCode(Integer.toString(code));
    }

    /**
     * O participante com o ISPB dado como string.
     *
     * @param ispb o ISPB, por exemplo {@code "00000000"} ou {@code "60701190"}
     * @return o participante, ou vazio quando o valor não tem forma de ISPB (ou é {@code null}) ou
     *     nenhum participante o tem
     */
    public static Optional<Bank> findByIspb(String ispb) {
        return find(BY_ISPB, ispb, ISPB, 8);
    }

    /**
     * O participante com o ISPB dado como número.
     *
     * @param ispb o ISPB, por exemplo {@code 60701190}
     * @return o participante, ou vazio quando nenhum participante tem o ISPB
     */
    public static Optional<Bank> findByIspb(int ispb) {
        return findByIspb(Integer.toString(ispb));
    }

    /**
     * Todos os participantes da lista, em ordem crescente de ISPB.
     *
     * @return os participantes, numa lista imutável
     */
    public static List<Bank> all() {
        return Table.BANKS;
    }

    private static Map<String, Bank> byCode() {
        Map<String, Bank> map = new HashMap<>();
        for (Bank bank : Table.BANKS) {
            if (bank.code() != null) {
                map.put(bank.code(), bank);
            }
        }
        // Map.copyOf recusa a chave null: um participante sem código não entra no mapa.
        return Map.copyOf(map);
    }

    private static Map<String, Bank> byIspb() {
        Map<String, Bank> map = new HashMap<>();
        for (Bank bank : Table.BANKS) {
            map.put(bank.ispb(), bank);
        }
        return Map.copyOf(map);
    }

    /**
     * Lê o valor como digitado (sem os espaços em branco ASCII), completa-o com zeros à esquerda
     * até {@code length} dígitos e o procura em {@code index}.
     */
    private static Optional<Bank> find(
            Map<String, Bank> index, String value, Pattern pattern, int length) {
        if (value == null) {
            return Optional.empty();
        }
        Matcher match = pattern.matcher(WHITESPACE.matcher(value).replaceAll(""));
        if (!match.matches()) {
            return Optional.empty();
        }
        String digits = match.group();
        return Optional.ofNullable(index.get("0".repeat(length - digits.length()) + digits));
    }
}
