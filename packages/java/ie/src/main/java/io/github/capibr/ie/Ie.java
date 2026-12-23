package io.github.capibr.ie;

import io.github.capibr.core.AbstractValidatableDocument;
import io.github.capibr.core.DocumentMeta;
import io.github.capibr.core.RandomSource;
import io.github.capibr.core.ReasonCode;
import io.github.capibr.core.ValidationResult;
import java.util.Optional;

/**
 * Valida números de IE (Inscrição Estadual), com a regra de cada um dos 27 estados.
 *
 * <p>O estado escolhe a regra: a quantidade de dígitos, os dígitos iniciais fixos que alguns
 * estados exigem e os dígitos verificadores. Um número que falha em qualquer um deles é {@code
 * bad_check_digit}; um estado que não é UF brasileira lança {@link InvalidStateRuleException}
 * (motivo {@code unknown_uf}).
 *
 * <p>O estado é a constante de {@link StateEnum}, o código do IBGE ({@code 35}) ou uma string com o
 * código ({@code "35"}) ou com a sigla da UF em maiúsculas ou minúsculas ({@code "SP"}, {@code
 * "sp"}), o {@code StateInput} das outras linguagens. {@code meta().uf()} devolve a sigla.
 */
public final class Ie extends AbstractValidatableDocument {
    private final StateEnum state;

    /**
     * Recebe um valor a validar como IE de {@code state}.
     *
     * @param value a IE, com ou sem máscara (a IE de produtor rural de São Paulo mantém o {@code P}
     *     inicial); {@code null} é informado como {@code invalid_format}
     * @param state o estado
     * @throws InvalidStateRuleException quando {@code state} é {@code null}
     */
    public Ie(String value, StateEnum state) {
        super(value);
        if (state == null) {
            throw new InvalidStateRuleException("ie", strip());
        }
        this.state = state;
    }

    /**
     * Recebe um valor a validar como IE do estado com o código do IBGE {@code state}.
     *
     * @param value a IE, com ou sem máscara
     * @param state o código do IBGE ({@code 35})
     * @throws InvalidStateRuleException quando nenhum estado tem esse código
     */
    public Ie(String value, int state) {
        this(value, StateEnum.resolve(state).orElse(null));
    }

    /**
     * Recebe um valor a validar como IE do estado que {@code state} indica.
     *
     * @param value a IE, com ou sem máscara
     * @param state o código do IBGE ({@code "35"}) ou a sigla da UF em maiúsculas ou minúsculas
     *     ({@code "SP"}, {@code "sp"}), com espaços em branco nas pontas permitidos
     * @throws InvalidStateRuleException quando {@code state} não indica nenhuma UF brasileira
     */
    public Ie(String value, String state) {
        this(value, StateEnum.resolve(state).orElse(null));
    }

    /**
     * Verdadeiro quando {@code value} é uma IE válida de {@code state}, com ou sem máscara.
     *
     * @param value a IE como digitada
     * @param state o estado
     * @return se é válida
     * @throws InvalidStateRuleException quando {@code state} é {@code null}
     */
    public static boolean isValid(String value, StateEnum state) {
        return new Ie(value, state).isValid();
    }

    /**
     * Verdadeiro quando {@code value} é uma IE válida do estado com o código do IBGE {@code state}.
     *
     * @param value a IE como digitada
     * @param state o código do IBGE
     * @return se é válida
     * @throws InvalidStateRuleException quando nenhum estado tem esse código
     */
    public static boolean isValid(String value, int state) {
        return new Ie(value, state).isValid();
    }

    /**
     * Verdadeiro quando {@code value} é uma IE válida do estado que {@code state} indica.
     *
     * @param value a IE como digitada
     * @param state o código do IBGE ou a sigla da UF
     * @return se é válida
     * @throws InvalidStateRuleException quando {@code state} não indica nenhuma UF brasileira
     */
    public static boolean isValid(String value, String state) {
        return new Ie(value, state).isValid();
    }

    /**
     * Valida {@code value} como IE de {@code state} e devolve o resultado completo.
     *
     * @param value a IE como digitada
     * @param state o estado
     * @return o resultado
     * @throws InvalidStateRuleException quando {@code state} é {@code null}
     */
    public static ValidationResult validate(String value, StateEnum state) {
        return new Ie(value, state).validate();
    }

    /**
     * Valida {@code value} como IE do estado com o código do IBGE {@code state}.
     *
     * @param value a IE como digitada
     * @param state o código do IBGE
     * @return o resultado
     * @throws InvalidStateRuleException quando nenhum estado tem esse código
     */
    public static ValidationResult validate(String value, int state) {
        return new Ie(value, state).validate();
    }

    /**
     * Valida {@code value} como IE do estado que {@code state} indica.
     *
     * @param value a IE como digitada
     * @param state o código do IBGE ou a sigla da UF
     * @return o resultado
     * @throws InvalidStateRuleException quando {@code state} não indica nenhuma UF brasileira
     */
    public static ValidationResult validate(String value, String state) {
        return new Ie(value, state).validate();
    }

    /**
     * Devolve a IE sem separadores (ainda não há máscara de IE); o estado continua sendo conferido.
     *
     * @param value a IE como digitada
     * @param state o estado
     * @return os dígitos
     * @throws InvalidStateRuleException quando {@code state} é {@code null}
     */
    public static String format(String value, StateEnum state) {
        return new Ie(value, state).format();
    }

    /**
     * Devolve a IE sem separadores; o código do IBGE continua sendo conferido.
     *
     * @param value a IE como digitada
     * @param state o código do IBGE
     * @return os dígitos
     * @throws InvalidStateRuleException quando nenhum estado tem esse código
     */
    public static String format(String value, int state) {
        return new Ie(value, state).format();
    }

    /**
     * Devolve a IE sem separadores; o estado continua sendo conferido.
     *
     * @param value a IE como digitada
     * @param state o código do IBGE ou a sigla da UF
     * @return os dígitos
     * @throws InvalidStateRuleException quando {@code state} não indica nenhuma UF brasileira
     */
    public static String format(String value, String state) {
        return new Ie(value, state).format();
    }

    /**
     * Remove todo caractere que não seja dígito ASCII (o estado não tem papel aqui, então não é
     * pedido).
     *
     * @param value a IE como digitada
     * @return os dígitos, ou {@code ""} para {@code null}
     */
    public static String strip(String value) {
        return new Ie(value, StateEnum.SP).strip();
    }

    /**
     * Gera uma IE válida de {@code state}, sem máscara, para dados de teste: sorteia um dos
     * tamanhos do estado e depois os dígitos que vêm após os iniciais fixos, até que o número passe
     * na validação. Feito para dados de teste, não para um caminho crítico de desempenho.
     *
     * @param state o estado
     * @return uma IE que passa em {@link #validate(String, StateEnum)}
     * @throws InvalidStateRuleException quando {@code state} é {@code null}
     */
    public static String generate(StateEnum state) {
        if (state == null) {
            throw new InvalidStateRuleException();
        }
        Rules.Rule rule = Rules.RULES.get(state);
        String candidate = draw(rule);
        while (!isValid(candidate, state)) {
            candidate = draw(rule);
        }
        return candidate;
    }

    /**
     * Gera uma IE válida do estado com o código do IBGE {@code state}, sem máscara.
     *
     * @param state o código do IBGE
     * @return uma IE que passa na validação desse estado
     * @throws InvalidStateRuleException quando nenhum estado tem esse código
     */
    public static String generate(int state) {
        return generate(StateEnum.resolve(state).orElse(null));
    }

    /**
     * Gera uma IE válida do estado que {@code state} indica, sem máscara.
     *
     * @param state o código do IBGE ou a sigla da UF
     * @return uma IE que passa na validação desse estado
     * @throws InvalidStateRuleException quando {@code state} não indica nenhuma UF brasileira
     */
    public static String generate(String state) {
        return generate(StateEnum.resolve(state).orElse(null));
    }

    /**
     * O estado cuja regra valida esta IE.
     *
     * @return o estado
     */
    public StateEnum state() {
        return state;
    }

    @Override
    public Ie denyList(Iterable<String> values) {
        super.denyList(values);
        return this;
    }

    @Override
    public Ie denyList(String... values) {
        super.denyList(values);
        return this;
    }

    @Override
    public Ie allowList(Iterable<String> values) {
        super.allowList(values);
        return this;
    }

    @Override
    public Ie allowList(String... values) {
        super.allowList(values);
        return this;
    }

    @Override
    protected String documentName() {
        return "ie";
    }

    @Override
    protected Optional<ReasonCode> doValidate() {
        String digits = strip();
        Rules.Rule rule = Rules.RULES.get(state);
        boolean valid =
                rule.lengths().contains(digits.length())
                        && digits.startsWith(rule.prefix())
                        && digits.chars().distinct().count() > 1
                        && rule.check().test(digits, raw());
        return valid ? Optional.empty() : Optional.of(ReasonCode.BAD_CHECK_DIGIT);
    }

    /** A UF é conhecida de antemão (ela escolhe a regra), então volta como metadado. */
    @Override
    protected DocumentMeta extractMeta(String normalized) {
        return DocumentMeta.builder().uf(state.name()).build();
    }

    /** Um dos tamanhos da regra e depois os dígitos que vêm após o prefixo fixo. */
    private static String draw(Rules.Rule rule) {
        int length = rule.lengths().get(RandomSource.randomInt(0, rule.lengths().size() - 1));
        return RandomSource.randomDigits(length, rule.prefix());
    }
}
