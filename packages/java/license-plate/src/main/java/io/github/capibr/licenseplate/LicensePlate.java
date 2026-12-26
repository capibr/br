package io.github.capibr.licenseplate;

import io.github.capibr.core.AbstractValidatableDocument;
import io.github.capibr.core.DocumentMeta;
import io.github.capibr.core.RandomSource;
import io.github.capibr.core.ReasonCode;
import io.github.capibr.core.ValidationResult;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Valida placas de veículos brasileiras nos dois layouts em uso.
 *
 * <ul>
 *   <li>Mercosul: três letras, um dígito, uma letra e dois dígitos (LLLNLNN, como em BRA1A23),
 *       escrita sem separador.
 *   <li>Antiga (a placa cinza, ainda válida até o veículo trocar de placa): três letras e quatro
 *       dígitos (LLLNNNN), escrita com hífen (ABC-1234).
 * </ul>
 *
 * <p>{@code meta().pattern()} diz qual delas uma placa válida usa: {@code "mercosul"} ou {@code
 * "old"}.
 */
public final class LicensePlate extends AbstractValidatableDocument {
    /** Letras de que uma placa é sorteada, na ordem em que o gerador as sorteia. */
    static final String LETTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";

    /** Layout Mercosul, LLLNLNN (como em BRA1A23). */
    private static final Pattern MERCOSUL = Pattern.compile("[A-Z]{3}[0-9][A-Z][0-9]{2}");

    /** Layout antigo, LLLNNNN (como em ABC1234, escrita ABC-1234). */
    private static final Pattern OLD = Pattern.compile("([A-Z]{3})([0-9]{4})");

    /**
     * Recebe um valor a validar, com ou sem hífen, em maiúsculas ou minúsculas.
     *
     * @param value a placa como digitada; {@code null} é informado como {@code invalid_format}
     */
    public LicensePlate(String value) {
        super(value);
    }

    /**
     * Verdadeiro quando {@code value} é uma placa válida (Mercosul ou antiga), com ou sem hífen.
     *
     * @param value a placa como digitada
     * @return se é válida
     */
    public static boolean isValid(String value) {
        return new LicensePlate(value).isValid();
    }

    /**
     * Valida {@code value} e devolve o resultado completo; {@code meta().pattern()} traz o layout.
     *
     * @param value a placa como digitada
     * @return o resultado
     */
    public static ValidationResult validate(String value) {
        return new LicensePlate(value).validate();
    }

    /**
     * Escreve uma placa antiga com o seu hífen (ABC-1234); qualquer outro valor é devolvido limpo.
     *
     * @param value a placa como digitada
     * @return o valor formatado
     */
    public static String format(String value) {
        return new LicensePlate(value).format();
    }

    /**
     * Passa as letras ASCII para maiúscula e remove todo caractere que não seja A-Z ou 0-9.
     *
     * @param value a placa como digitada
     * @return o valor limpo
     */
    public static String strip(String value) {
        return new LicensePlate(value).strip();
    }

    /**
     * Gera uma placa Mercosul válida (LLLNLNN), para dados de teste. A placa Mercosul não tem
     * separador, então não há forma formatada: TypeScript e PHP aceitam uma opção {@code formatted}
     * que não muda nada para ela.
     *
     * @return uma placa que passa em {@link #validate(String)}
     */
    public static String generate() {
        return draw(false);
    }

    /**
     * Gera uma placa válida no layout antigo (LLLNNNN), sem hífen. É o {@code generate(formatted,
     * old: true)} das outras linguagens, com os mesmos sorteios.
     *
     * @return uma placa que passa em {@link #validate(String)}
     */
    public static String generateOld() {
        return generateOld(false);
    }

    /**
     * Gera uma placa válida no layout antigo (LLLNNNN): três letras e depois quatro dígitos, um
     * {@link RandomSource#randomInt(int, int)} cada.
     *
     * @param formatted se a escreve com o seu hífen (ABC-1234)
     * @return uma placa que passa em {@link #validate(String)}
     */
    public static String generateOld(boolean formatted) {
        String plate = draw(true);
        return formatted ? format(plate) : plate;
    }

    @Override
    public LicensePlate denyList(Iterable<String> values) {
        super.denyList(values);
        return this;
    }

    @Override
    public LicensePlate denyList(String... values) {
        super.denyList(values);
        return this;
    }

    @Override
    public LicensePlate allowList(Iterable<String> values) {
        super.allowList(values);
        return this;
    }

    @Override
    public LicensePlate allowList(String... values) {
        super.allowList(values);
        return this;
    }

    @Override
    protected String documentName() {
        return "license-plate";
    }

    /**
     * Passa as letras ASCII para maiúscula e remove todo caractere que não seja A-Z ou 0-9.
     *
     * <p>A placa mantém as letras, então não pode ser reduzida só a dígitos. {@link
     * String#toUpperCase()} também mudaria letras como 'ß' e o i sem ponto, que as outras
     * linguagens deixam como estão (e depois removem).
     */
    @Override
    protected String sanitize(String value) {
        StringBuilder out = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c >= 'a' && c <= 'z') {
                out.append((char) (c - 32));
            } else if ((c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9')) {
                out.append(c);
            }
        }
        return out.toString();
    }

    @Override
    protected Optional<ReasonCode> doValidate() {
        String value = strip();

        if (value.length() != 7) {
            return Optional.of(ReasonCode.WRONG_LENGTH);
        }

        // Layout Mercosul (LLLNLNN) ou antigo (LLLNNNN).
        return MERCOSUL.matcher(value).matches() || OLD.matcher(value).matches()
                ? Optional.empty()
                : Optional.of(ReasonCode.INVALID_FORMAT);
    }

    /**
     * Layout de uma placa válida em {@code meta().pattern()}: {@code "old"} ou {@code "mercosul"}.
     */
    @Override
    protected DocumentMeta extractMeta(String normalized) {
        return DocumentMeta.builder()
                .pattern(OLD.matcher(normalized).matches() ? "old" : "mercosul")
                .build();
    }

    /** A placa antiga é escrita com hífen (ABC-1234); a placa Mercosul não tem. */
    @Override
    protected String mask(String stripped) {
        Matcher m = OLD.matcher(stripped);
        return m.matches() ? m.group(1) + "-" + m.group(2) : stripped;
    }

    /** Três letras, um dígito, um dígito (antiga) ou uma letra (Mercosul) e depois dois dígitos. */
    private static String draw(boolean old) {
        return ""
                + letter()
                + letter()
                + letter()
                + digit()
                + (old ? digit() : letter())
                + digit()
                + digit();
    }

    /** Uma letra de A a Z. */
    private static char letter() {
        return LETTERS.charAt(RandomSource.randomInt(0, 25));
    }

    /** Um dígito de 0 a 9. */
    private static char digit() {
        return (char) ('0' + RandomSource.randomInt(0, 9));
    }
}
