package io.github.capibr.cep;

import io.github.capibr.core.AbstractValidatableDocument;
import io.github.capibr.core.RandomSource;
import io.github.capibr.core.ReasonCode;
import io.github.capibr.core.ValidationResult;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Valida números de CEP (Código de Endereçamento Postal).
 *
 * <p>Só formato: um CEP é válido quando restam exatamente 8 dígitos depois de removido todo outro
 * caractere. Não há dígito verificador. Use como objeto ({@code new Cep(value).validate()}, com
 * listas de permissão e de bloqueio) ou pelos métodos estáticos, que espelham os auxiliares de
 * TypeScript.
 */
public final class Cep extends AbstractValidatableDocument {
    private static final Pattern MASK = Pattern.compile("([0-9]{5})([0-9]{3})");

    /**
     * Recebe um valor a validar, com ou sem máscara.
     *
     * @param value o CEP como digitado; {@code null} é informado como {@code invalid_format}
     */
    public Cep(String value) {
        super(value);
    }

    /**
     * Verdadeiro quando {@code value} é um CEP válido, com ou sem máscara.
     *
     * @param value o CEP como digitado
     * @return se é válido
     */
    public static boolean isValid(String value) {
        return new Cep(value).isValid();
    }

    /**
     * Valida {@code value} e devolve o resultado completo (valid, reason, normalized, meta).
     *
     * @param value o CEP como digitado
     * @return o resultado
     */
    public static ValidationResult validate(String value) {
        return new Cep(value).validate();
    }

    /**
     * Aplica a máscara 00000-000 (um valor que não cabe nela é devolvido limpo).
     *
     * @param value o CEP como digitado
     * @return o valor com máscara
     */
    public static String format(String value) {
        return new Cep(value).format();
    }

    /**
     * Remove todo caractere que não seja dígito ASCII.
     *
     * @param value o CEP como digitado
     * @return os dígitos
     */
    public static String strip(String value) {
        return new Cep(value).strip();
    }

    /**
     * Gera um CEP válido, sem máscara.
     *
     * @return oito dígitos que passam em {@link #validate(String)}
     */
    public static String generate() {
        return generate(false);
    }

    /**
     * Gera um CEP válido, para dados de teste: oito dígitos sorteados com {@link
     * RandomSource#randomInt(int, int)}. Quaisquer oito dígitos passam, então o CEP pode não
     * existir.
     *
     * @param formatted se devolve a forma com máscara (00000-000)
     * @return um CEP que passa em {@link #validate(String)}
     */
    public static String generate(boolean formatted) {
        String value = RandomSource.randomDigits(8);
        return formatted ? format(value) : value;
    }

    @Override
    public Cep denyList(Iterable<String> values) {
        super.denyList(values);
        return this;
    }

    @Override
    public Cep denyList(String... values) {
        super.denyList(values);
        return this;
    }

    @Override
    public Cep allowList(Iterable<String> values) {
        super.allowList(values);
        return this;
    }

    @Override
    public Cep allowList(String... values) {
        super.allowList(values);
        return this;
    }

    @Override
    protected String documentName() {
        return "cep";
    }

    @Override
    protected Optional<ReasonCode> doValidate() {
        // Um CEP tem exatamente 8 dígitos. É só uma verificação de formato: as regras de faixa e de
        // localidade ficam com a aplicação, já que os Correios (ECT) podem atribuir novas faixas
        // depois desta versão.
        return strip().length() == 8 ? Optional.empty() : Optional.of(ReasonCode.WRONG_LENGTH);
    }

    /** Máscara canônica do CEP: 00000-000. */
    @Override
    protected String mask(String stripped) {
        Matcher m = MASK.matcher(stripped);
        return m.matches() ? m.group(1) + "-" + m.group(2) : stripped;
    }
}
