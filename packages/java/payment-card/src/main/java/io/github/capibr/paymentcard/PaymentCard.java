package io.github.capibr.paymentcard;

import io.github.capibr.core.AbstractValidatableDocument;
import io.github.capibr.core.DocumentMeta;
import io.github.capibr.core.RandomSource;
import io.github.capibr.core.ReasonCode;
import io.github.capibr.core.ValidationResult;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Valida números de cartão de pagamento (PAN) com o algoritmo de Luhn (módulo 10, ISO/IEC 7812).
 *
 * <p>A validação confere só a integridade: prova que o número é bem formado e passa no dígito
 * verificador, não que o cartão existe, está ativo ou foi emitido. {@code meta().brand()} é uma
 * heurística de melhor esforço pelo BIN, que pode ficar desatualizada quando os emissores mudam as
 * faixas; não a use para autorização.
 */
public final class PaymentCard extends AbstractValidatableDocument {
    /**
     * Detecção da bandeira pelo BIN, avaliada em ordem, cada padrão casado no início do número.
     *
     * <p>Elo e Hipercard vêm antes de Visa, Mastercard e Amex porque as faixas delas começam com 4,
     * 5 ou 6 e seriam encobertas. Os padrões só veem um número já validado (8 dígitos ou mais),
     * então uma faixa é escrita com o mínimo de dígitos que a distingue: '509' representa
     * 509000-509999 e '2[3-6]' representa 2300-2699.
     */
    private static final List<BrandRule> BRAND_RULES =
            List.of(
                    new BrandRule(
                            CardBrand.ELO,
                            "401178|401179|431274|438935|451416|457393|457631|457632|504175",
                            "627780|636297|636368",
                            "506699|5067[0-6][0-9]|50677[0-8]",
                            "509",
                            "65003[1-3]|65003[5-9]|6500[45][0-9]",
                            "65040[5-9]|6504[1-3][0-9]|65048[5-9]|65049[0-9]|6505[0-2][0-9]|65053[0-8]",
                            "65054[1-9]|6505[5-8][0-9]|65059[0-8]|6507[0-6][0-9]|65077[0-8]|65081[0-9]"
                                    + "|6508[2-8][0-9]",
                            "65165[2-9]|6516[6-7][0-9]|65500[0-9]|6550[1-4][0-9]|65505[0-8]"),
                    new BrandRule(
                            CardBrand.HIPERCARD,
                            "384100|384140|384160|606282|637095|637568|637599|637609|637612"),
                    new BrandRule(CardBrand.AMEX, "3[47]"),
                    new BrandRule(CardBrand.VISA, "4"),
                    new BrandRule(
                            CardBrand.MASTERCARD,
                            "5[1-5]|222[1-9]|22[3-9][0-9]|2[3-6]|27[01][0-9]|2720"));

    /** O valor dobrado de Luhn de cada dígito: 2 x d, menos 9 quando passa de 9. */
    private static final int[] DOUBLED = {0, 2, 4, 6, 8, 1, 3, 5, 7, 9};

    /**
     * Layout de geração por bandeira: os prefixos de BIN e o tamanho total. Os prefixos são
     * escolhidos para que as regras de BIN sempre detectem a bandeira pretendida (nenhum prefixo
     * Visa cai numa faixa Elo, e nenhum prefixo é um só dígito repetido).
     */
    private static final Map<CardBrand, Layout> LAYOUTS = layouts();

    /** American Express (34, 37, 15 dígitos) e Diners Club (30, 36, 38, 14 dígitos): 4-6-resto. */
    private static final Pattern FOUR_SIX = Pattern.compile("3[47][0-9]{13}|3[068][0-9]{12}");

    /** Qualquer outro de 12 a 19 dígitos: grupos de quatro. */
    private static final Pattern GROUPS_OF_FOUR = Pattern.compile("[0-9]{12,19}");

    /**
     * Recebe um valor a validar, com ou sem separadores.
     *
     * @param value o número do cartão como digitado; {@code null} é informado como {@code
     *     invalid_format}
     */
    public PaymentCard(String value) {
        super(value);
    }

    /**
     * Verdadeiro quando {@code value} tem de 8 a 19 dígitos e passa em Luhn, com ou sem
     * separadores.
     *
     * @param value o número do cartão como digitado
     * @return se é válido
     */
    public static boolean isValid(String value) {
        return new PaymentCard(value).isValid();
    }

    /**
     * Valida {@code value} e devolve o resultado completo; {@code meta().brand()} traz a bandeira,
     * quando conhecida.
     *
     * @param value o número do cartão como digitado
     * @return o resultado
     */
    public static ValidationResult validate(String value) {
        return new PaymentCard(value).validate();
    }

    /**
     * Agrupa os dígitos como vêm impressos no cartão (um valor com menos de 12 ou mais de 19
     * dígitos é devolvido limpo).
     *
     * @param value o número do cartão como digitado
     * @return o valor formatado
     */
    public static String format(String value) {
        return new PaymentCard(value).format();
    }

    /**
     * Remove todo caractere que não seja dígito ASCII.
     *
     * @param value o número do cartão como digitado
     * @return os dígitos
     */
    public static String strip(String value) {
        return new PaymentCard(value).strip();
    }

    /**
     * Gera um número de cartão de teste Visa, sem agrupamento.
     *
     * @return um número que passa em {@link #validate(String)} com a bandeira {@code "visa"}
     */
    public static String generate() {
        return generate(CardBrand.VISA, false);
    }

    /**
     * Gera um número de cartão de teste da bandeira {@code brand}, sem agrupamento.
     *
     * @param brand a bandeira que as regras de BIN devem detectar
     * @return um número que passa em {@link #validate(String)} com essa bandeira
     */
    public static String generate(CardBrand brand) {
        return generate(brand, false);
    }

    /**
     * Gera um número de cartão de teste que passa em Luhn e cujo BIN é detectado como {@code
     * brand}. Só para dados de teste: não é um cartão real. Sorteia o prefixo de BIN da bandeira e
     * depois os dígitos até o dígito verificador, como as outras linguagens fazem.
     *
     * @param brand a bandeira que as regras de BIN devem detectar
     * @param formatted se agrupa os dígitos como vêm impressos no cartão
     * @return um número que passa em {@link #validate(String)} com essa bandeira
     * @throws IllegalArgumentException quando {@code brand} é {@code null}
     */
    public static String generate(CardBrand brand, boolean formatted) {
        if (brand == null) {
            throw new IllegalArgumentException("Unknown card brand: null");
        }
        Layout layout = LAYOUTS.get(brand);
        String body =
                RandomSource.randomDigits(
                        layout.length() - 1,
                        layout.prefixes()
                                .get(RandomSource.randomInt(0, layout.prefixes().size() - 1)));
        String value = body + luhnDigit(body);
        return formatted ? format(value) : value;
    }

    @Override
    public PaymentCard denyList(Iterable<String> values) {
        super.denyList(values);
        return this;
    }

    @Override
    public PaymentCard denyList(String... values) {
        super.denyList(values);
        return this;
    }

    @Override
    public PaymentCard allowList(Iterable<String> values) {
        super.allowList(values);
        return this;
    }

    @Override
    public PaymentCard allowList(String... values) {
        super.allowList(values);
        return this;
    }

    @Override
    protected String documentName() {
        return "payment-card";
    }

    @Override
    protected Optional<ReasonCode> doValidate() {
        String digits = strip();

        // A ISO/IEC 7812 permite de 8 a 19 dígitos.
        if (digits.length() < 8 || digits.length() > 19) {
            return Optional.of(ReasonCode.WRONG_LENGTH);
        }

        // Um só dígito repetido (só zeros, por exemplo) pode passar em Luhn, mas nunca é um PAN
        // real, como nos outros validadores de documento.
        if (digits.chars().distinct().count() == 1) {
            return Optional.of(ReasonCode.KNOWN_INVALID);
        }

        return luhnSum(digits) % 10 == 0
                ? Optional.empty()
                : Optional.of(ReasonCode.BAD_CHECK_DIGIT);
    }

    /**
     * Agrupa os dígitos como vêm impressos no cartão: 4-6-5 para um American Express de 15 dígitos
     * (34, 37), 4-6-4 para um Diners Club de 14 dígitos (30, 36, 38) e grupos de quatro para
     * qualquer outro de 12 a 19 dígitos. Valores mais curtos ou mais longos são devolvidos sem
     * alteração.
     */
    @Override
    protected String mask(String stripped) {
        if (FOUR_SIX.matcher(stripped).matches()) {
            return stripped.substring(0, 4)
                    + " "
                    + stripped.substring(4, 10)
                    + " "
                    + stripped.substring(10);
        }
        if (GROUPS_OF_FOUR.matcher(stripped).matches()) {
            StringBuilder out = new StringBuilder(stripped.substring(0, 4));
            for (int i = 4; i < stripped.length(); i += 4) {
                out.append(' ').append(stripped, i, Math.min(i + 4, stripped.length()));
            }
            return out.toString();
        }
        return stripped;
    }

    /**
     * Bandeira do cartão inferida pelo BIN, em melhor esforço; {@code brand} fica null quando
     * nenhuma regra casa.
     */
    @Override
    protected DocumentMeta extractMeta(String normalized) {
        for (BrandRule rule : BRAND_RULES) {
            if (rule.matches(normalized)) {
                return DocumentMeta.builder().brand(rule.brand().code()).build();
            }
        }
        return DocumentMeta.builder().build();
    }

    /**
     * O dígito verificador que faz {@code body} seguido dele passar em Luhn. Um 0 no fim faz as
     * vezes do dígito verificador: não soma nada e desloca a duplicação para os dígitos de {@code
     * body} como o dígito verificador fará.
     */
    private static int luhnDigit(String body) {
        return (10 - luhnSum(body + "0") % 10) % 10;
    }

    /**
     * Soma ponderada de Luhn a partir do dígito mais à direita, dobrando um dígito sim, outro não:
     * o dígito mais à direita (o verificador) fica como está, o anterior é dobrado e assim por
     * diante; um dígito dobrado acima de 9 perde 9 (veja {@link #DOUBLED}).
     */
    private static int luhnSum(String digits) {
        int sum = 0;
        for (int i = 0; i < digits.length(); i++) {
            int digit = digits.charAt(digits.length() - 1 - i) - '0';
            sum += i % 2 == 1 ? DOUBLED[digit] : digit;
        }
        return sum;
    }

    private static Map<CardBrand, Layout> layouts() {
        Map<CardBrand, Layout> map = new EnumMap<>(CardBrand.class);
        map.put(CardBrand.VISA, new Layout(List.of("47", "48", "49"), 16));
        map.put(CardBrand.MASTERCARD, new Layout(List.of("51", "52", "53", "54"), 16));
        map.put(CardBrand.AMEX, new Layout(List.of("34", "37"), 15));
        map.put(CardBrand.ELO, new Layout(List.of("636368", "504175", "627780"), 16));
        map.put(CardBrand.HIPERCARD, new Layout(List.of("606282", "637095"), 16));
        return map;
    }

    /** Os prefixos de BIN com que uma bandeira é gerada e o tamanho total. */
    private record Layout(List<String> prefixes, int length) {}

    /** As faixas de BIN de uma bandeira, cada padrão casado no início do número. */
    private record BrandRule(CardBrand brand, List<Pattern> patterns) {
        BrandRule(CardBrand brand, String... patterns) {
            this(brand, java.util.Arrays.stream(patterns).map(Pattern::compile).toList());
        }

        boolean matches(String number) {
            for (Pattern pattern : patterns) {
                Matcher m = pattern.matcher(number);
                if (m.lookingAt()) {
                    return true;
                }
            }
            return false;
        }
    }
}
