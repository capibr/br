package io.github.capibr.cns;

import io.github.capibr.core.AbstractValidatableDocument;
import io.github.capibr.core.DocumentMeta;
import io.github.capibr.core.RandomSource;
import io.github.capibr.core.ReasonCode;
import io.github.capibr.core.ValidationResult;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Valida números de CNS (Cartão Nacional de Saúde).
 *
 * <p>Segue a rotina do Ministério da Saúde: um cartão que começa com 1 ou 2 é definitivo e derivado
 * de um número de PIS; um cartão que começa com 7, 8 ou 9 é provisório e só precisa que a sua soma
 * ponderada seja divisível por 11. {@code meta().type()} diz qual: {@code "definitive"} ou {@code
 * "provisional"}.
 */
public final class Cns extends AbstractValidatableDocument {
    private static final Pattern MASK = Pattern.compile("([0-9]{3})([0-9]{4})([0-9]{4})([0-9]{4})");

    /**
     * Recebe um valor a validar, com ou sem separadores.
     *
     * @param value o CNS como digitado; {@code null} é informado como {@code invalid_format}
     */
    public Cns(String value) {
        super(value);
    }

    /**
     * Verdadeiro quando {@code value} é um CNS válido, com ou sem separadores.
     *
     * @param value o CNS como digitado
     * @return se é válido
     */
    public static boolean isValid(String value) {
        return new Cns(value).isValid();
    }

    /**
     * Valida {@code value} e devolve o resultado completo (valid, reason, normalized, meta).
     *
     * @param value o CNS como digitado
     * @return o resultado
     */
    public static ValidationResult validate(String value) {
        return new Cns(value).validate();
    }

    /**
     * Aplica a máscara 000 0000 0000 0000 (um valor que não cabe nela é devolvido limpo).
     *
     * @param value o CNS como digitado
     * @return o valor formatado
     */
    public static String format(String value) {
        return new Cns(value).format();
    }

    /**
     * Remove todo caractere que não seja dígito ASCII.
     *
     * @param value o CNS como digitado
     * @return o valor limpo
     */
    public static String strip(String value) {
        return new Cns(value).strip();
    }

    /**
     * Gera um CNS válido (tipo provisório, começando com 7, 8 ou 9), sem máscara.
     *
     * @return quinze dígitos que passam em {@link #validate(String)}
     */
    public static String generate() {
        return generate(false);
    }

    /**
     * Gera um CNS válido (tipo provisório, começando com 7, 8 ou 9), para dados de teste.
     *
     * <p>Os cartões provisórios só exigem que a soma ponderada (pesos de 15 a 1) seja divisível por
     * 11, então os 14 primeiros dígitos são sorteados e o último é calculado; quando nenhum dígito
     * fecha a soma, sorteia de novo.
     *
     * @param formatted se devolve a forma com máscara (000 0000 0000 0000)
     * @return um CNS que passa em {@link #validate(String)}
     */
    public static String generate(boolean formatted) {
        String head = drawHead();
        // O 15º peso é 1, então o último dígito precisa tornar o total divisível por 11.
        int last = (11 - weightedSum(head) % 11) % 11;
        while (last == 10) {
            // Não existe último dígito 10: sorteia de novo.
            head = drawHead();
            last = (11 - weightedSum(head) % 11) % 11;
        }
        String value = head + last;
        return formatted ? format(value) : value;
    }

    @Override
    public Cns denyList(Iterable<String> values) {
        super.denyList(values);
        return this;
    }

    @Override
    public Cns denyList(String... values) {
        super.denyList(values);
        return this;
    }

    @Override
    public Cns allowList(Iterable<String> values) {
        super.allowList(values);
        return this;
    }

    @Override
    public Cns allowList(String... values) {
        super.allowList(values);
        return this;
    }

    @Override
    protected String documentName() {
        return "cns";
    }

    @Override
    protected Optional<ReasonCode> doValidate() {
        String digits = strip();

        if (digits.length() != 15) {
            return Optional.of(ReasonCode.WRONG_LENGTH);
        }

        char first = digits.charAt(0);

        // Definitivo (1 ou 2): montado a partir do PIS nos 11 primeiros dígitos (pesos de 15 a 5).
        // DV = 11 - resto, com as regras do Ministério da Saúde:
        // - DV 11 vira 0, sufixo '000';
        // - DV 10: soma 2 ao total, DV = 11 - novo resto, sufixo '001';
        // - nos outros casos, sufixo '000'.
        if (first == '1' || first == '2') {
            String pis = digits.substring(0, 11);
            int total = weightedSum(pis);
            int dv = 11 - total % 11;
            String expected;
            if (dv == 11) {
                expected = pis + "0000";
            } else if (dv == 10) {
                expected = pis + "001" + (11 - (total + 2) % 11);
            } else {
                expected = pis + "000" + dv;
            }
            return digits.equals(expected)
                    ? Optional.empty()
                    : Optional.of(ReasonCode.BAD_CHECK_DIGIT);
        }

        // Provisório (7, 8 ou 9): a soma ponderada (pesos de 15 a 1) precisa ser divisível por 11.
        if (first >= '7') {
            return weightedSum(digits) % 11 == 0
                    ? Optional.empty()
                    : Optional.of(ReasonCode.BAD_CHECK_DIGIT);
        }

        // Qualquer outro dígito inicial (0, 3, 4, 5 ou 6) não é faixa de CNS.
        return Optional.of(ReasonCode.INVALID_FORMAT);
    }

    /** Tipo do CNS pelo dígito inicial: 1 e 2 definitivo; 7, 8 e 9 provisório. */
    @Override
    protected DocumentMeta extractMeta(String normalized) {
        return DocumentMeta.builder()
                .type(normalized.charAt(0) < '7' ? "definitive" : "provisional")
                .build();
    }

    /** Máscara canônica do CNS: 000 0000 0000 0000. */
    @Override
    protected String mask(String stripped) {
        Matcher m = MASK.matcher(stripped);
        return m.matches()
                ? m.group(1) + " " + m.group(2) + " " + m.group(3) + " " + m.group(4)
                : stripped;
    }

    /**
     * Os 14 primeiros dígitos de um cartão provisório: um 7, 8 ou 9 inicial e depois 13 dígitos
     * sorteados.
     */
    private static String drawHead() {
        return RandomSource.randomDigits(14, String.valueOf(RandomSource.randomInt(7, 9)));
    }

    /** Soma de cada dígito de {@code digits} vezes o seu peso, de 15 para baixo. */
    private static int weightedSum(String digits) {
        int sum = 0;
        for (int i = 0; i < digits.length(); i++) {
            sum += (digits.charAt(i) - '0') * (15 - i);
        }
        return sum;
    }
}
