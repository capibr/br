package io.github.capibr.rg;

import io.github.capibr.core.AbstractValidatableDocument;
import io.github.capibr.core.DocumentMeta;
import io.github.capibr.core.RandomSource;
import io.github.capibr.core.ReasonCode;
import io.github.capibr.core.ValidationResult;
import io.github.capibr.cpf.Cpf;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Valida o número do RG (carteira de identidade) e da Carteira de Identidade Nacional (CIN), cujo
 * número é o CPF.
 *
 * <p>Cada estado numera os seus RGs (a Lei 7.116/1983 deixa o número a cargo do órgão emissor), e
 * nenhum estado publica uma regra de dígito verificador que se possa confirmar numa fonte oficial.
 * Por isso, um RG é conferido só pelo formato: dígitos, opcionalmente terminando em {@code X}, de 5
 * a 14 caracteres depois de descartados os separadores. Com {@link RgOptions#cin()}, o número é um
 * CPF e os seus dígitos verificadores são conferidos.
 */
public final class Rg extends AbstractValidatableDocument {
    /** As 27 unidades federativas. */
    private static final List<String> UFS =
            List.of(
                    "AC", "AL", "AM", "AP", "BA", "CE", "DF", "ES", "GO", "MA", "MG", "MS", "MT",
                    "PA", "PB", "PE", "PI", "PR", "RJ", "RN", "RO", "RR", "RS", "SC", "SE", "SP",
                    "TO");

    /** Espaços em branco ASCII, que o estado descarta. */
    private static final Pattern WHITESPACE = Pattern.compile("[\\t\\n\\x0B\\f\\r ]");

    /** O que um RG descarta: espaços em branco ASCII, pontos, hifens e barras. */
    private static final Pattern SEPARATORS = Pattern.compile("[\\t\\n\\x0B\\f\\r ./-]");

    /** Um caractere que não é dígito ASCII, que a CIN descarta. */
    private static final Pattern NON_DIGIT = Pattern.compile("[^0-9]");

    /** O formato de um RG: dígitos, opcionalmente terminando em X. */
    private static final Pattern SHAPE = Pattern.compile("[0-9]*X?");

    /** As letras ASCII de a a z. */
    private static final String LOWER = "abcdefghijklmnopqrstuvwxyz";

    /** A maiúscula de cada letra de {@link #LOWER}. */
    private static final String UPPER = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";

    private final String uf;
    private final boolean ufUnknown;
    private final boolean cin;

    /**
     * Recebe um RG sem estado informado.
     *
     * @param value o número como digitado; {@code null} é informado como {@code invalid_format}
     */
    public Rg(String value) {
        this(value, RgOptions.defaults());
    }

    /**
     * Recebe um número de identidade lido como {@code options} indica.
     *
     * @param value o número como digitado; {@code null} é informado como {@code invalid_format}
     * @param options o estado emissor e se o número é de CIN
     */
    public Rg(String value, RgOptions options) {
        super(value);
        Objects.requireNonNull(options, "options");
        String state =
                options.uf() == null
                        ? null
                        : upper(WHITESPACE.matcher(options.uf()).replaceAll(""));
        this.ufUnknown = state != null && !UFS.contains(state);
        // Um estado desconhecido torna o número inválido, então ele nunca chega ao meta().
        this.uf = state;
        this.cin = options.cin();
    }

    /**
     * Verdadeiro quando {@code value} é um RG válido, com ou sem máscara.
     *
     * @param value o número como digitado
     * @return se é válido
     */
    public static boolean isValid(String value) {
        return new Rg(value).isValid();
    }

    /**
     * Verdadeiro quando {@code value} é um RG válido (ou uma CIN, com {@code options.cin()}), com
     * ou sem máscara.
     *
     * @param value o número como digitado
     * @param options o estado emissor e se o número é de CIN
     * @return se é válido
     */
    public static boolean isValid(String value, RgOptions options) {
        return new Rg(value, options).isValid();
    }

    /**
     * Valida {@code value} como RG e devolve o resultado completo.
     *
     * @param value o número como digitado
     * @return o resultado
     */
    public static ValidationResult validate(String value) {
        return new Rg(value).validate();
    }

    /**
     * Valida {@code value} e devolve o resultado completo; {@code meta()} traz o estado informado e
     * o tipo ({@code "rg"} ou {@code "cin"}).
     *
     * @param value o número como digitado
     * @param options o estado emissor e se o número é de CIN
     * @return o resultado
     */
    public static ValidationResult validate(String value, RgOptions options) {
        return new Rg(value, options).validate();
    }

    /**
     * Tipo, estado e se os dígitos verificadores foram conferidos, para um RG válido.
     *
     * @param value o número como digitado
     * @return as informações, ou vazio quando o número não é válido
     */
    public static Optional<RgInfo> info(String value) {
        return new Rg(value).info();
    }

    /**
     * Tipo, estado e se os dígitos verificadores foram conferidos, para um número válido.
     *
     * @param value o número como digitado
     * @param options o estado emissor e se o número é de CIN
     * @return as informações, ou vazio quando o número não é válido
     */
    public static Optional<RgInfo> info(String value, RgOptions options) {
        return new Rg(value, options).info();
    }

    /**
     * O RG não tem máscara nacional: devolve o número sem separadores.
     *
     * @param value o número como digitado
     * @return o número sem separadores
     */
    public static String format(String value) {
        return new Rg(value).format();
    }

    /**
     * A CIN recebe a máscara do CPF ({@code 000.000.000-00}); o RG é devolvido sem separadores.
     *
     * @param value o número como digitado
     * @param options se o número é de CIN
     * @return o valor formatado
     */
    public static String format(String value, RgOptions options) {
        return new Rg(value, options).format();
    }

    /**
     * Remove os separadores de um RG (espaços em branco ASCII, pontos, hifens e barras) e passa as
     * suas letras ASCII para maiúscula.
     *
     * @param value o número como digitado
     * @return o número sem separadores
     */
    public static String strip(String value) {
        return new Rg(value).strip();
    }

    /**
     * Remove os separadores: a CIN fica só com os dígitos; o RG mantém dígitos, letras e qualquer
     * outro caractere, para que a validação o informe como {@code invalid_format}.
     *
     * @param value o número como digitado
     * @param options se o número é de CIN
     * @return o número sem separadores
     */
    public static String strip(String value, RgOptions options) {
        return new Rg(value, options).strip();
    }

    /**
     * Gera um RG para dados de teste: 9 dígitos sorteados (o formato de um RG; nenhum dígito
     * verificador estadual é calculado, já que nenhum pôde ser confirmado).
     *
     * @return 9 dígitos
     */
    public static String generate() {
        return RandomSource.randomDigits(9);
    }

    /**
     * Gera uma CIN para dados de teste: um CPF válido, sem máscara.
     *
     * @return um CPF
     */
    public static String generateCin() {
        return Cpf.generate();
    }

    /**
     * Gera uma CIN para dados de teste: um CPF válido. É o {@code generate({cin: true, formatted})}
     * das outras linguagens.
     *
     * @param formatted se aplica a máscara do CPF (000.000.000-00)
     * @return um CPF
     */
    public static String generateCin(boolean formatted) {
        return Cpf.generate(formatted);
    }

    /**
     * Tipo, estado e se os dígitos verificadores foram conferidos; vazio quando o número não é
     * válido ou foi aceito só pela lista de permissão.
     *
     * @return as informações, ou vazio
     */
    public Optional<RgInfo> info() {
        DocumentMeta meta = validate().meta();
        return meta == null
                ? Optional.empty()
                : Optional.of(new RgInfo(cin ? RgType.CIN : RgType.RG, meta.uf(), cin));
    }

    @Override
    public Rg denyList(Iterable<String> values) {
        super.denyList(values);
        return this;
    }

    @Override
    public Rg denyList(String... values) {
        super.denyList(values);
        return this;
    }

    @Override
    public Rg allowList(Iterable<String> values) {
        super.allowList(values);
        return this;
    }

    @Override
    public Rg allowList(String... values) {
        super.allowList(values);
        return this;
    }

    @Override
    protected String documentName() {
        return "rg";
    }

    /**
     * A CIN fica só com os dígitos do CPF. O RG descarta espaços em branco ASCII, pontos, hifens e
     * barras e passa as letras ASCII para maiúscula; qualquer outro caractere é mantido, para que a
     * validação o informe como invalid_format.
     */
    @Override
    protected String sanitize(String value) {
        return cin
                ? NON_DIGIT.matcher(value).replaceAll("")
                : upper(SEPARATORS.matcher(value).replaceAll(""));
    }

    @Override
    protected Optional<ReasonCode> doValidate() {
        ReasonCode reason = cin ? Cpf.validate(raw()).reason() : shapeReason();
        if (reason != null) {
            return Optional.of(reason);
        }
        return ufUnknown ? Optional.of(ReasonCode.UNKNOWN_UF) : Optional.empty();
    }

    /** O estado informado e o tipo de número. */
    @Override
    protected DocumentMeta extractMeta(String normalized) {
        return DocumentMeta.builder().uf(uf).type(cin ? "cin" : "rg").build();
    }

    /** A CIN recebe a máscara do CPF (000.000.000-00); o RG não tem máscara nacional. */
    @Override
    protected String mask(String stripped) {
        return cin ? Cpf.format(stripped) : stripped;
    }

    /** Dígitos, opcionalmente terminando em X, de 5 a 14 caracteres. */
    private ReasonCode shapeReason() {
        String value = strip();
        if (!SHAPE.matcher(value).matches()) {
            return ReasonCode.INVALID_FORMAT;
        }
        return value.length() < 5 || value.length() > 14 ? ReasonCode.WRONG_LENGTH : null;
    }

    /** Passa para maiúscula só as letras ASCII de a a z, como o strtoupper() de PHP faz. */
    private static String upper(String value) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            int letter = LOWER.indexOf(c);
            out.append(letter >= 0 ? UPPER.charAt(letter) : c);
        }
        return out.toString();
    }
}
