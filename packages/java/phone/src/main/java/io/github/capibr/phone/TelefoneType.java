package io.github.capibr.telefone;

/**
 * Tipo de um número de telefone brasileiro, pelo plano de numeração da Anatel. É o {@code
 * TelefoneType} das outras linguagens; {@link #code()} dá a sua string, a mesma que {@code
 * meta().type()} traz.
 */
public enum TelefoneType {
    /** Código de usuário de 8 dígitos começando com 2 a 6 (telefonia fixa e serviço multimídia). */
    LANDLINE("landline"),

    /** Código de usuário de 9 dígitos começando com 7, 8 ou 9 (Serviço Móvel Pessoal). */
    MOBILE("mobile"),

    /** Código de usuário de 9 dígitos começando com 700 (Serviço Móvel Global por Satélite). */
    SATELLITE("satellite"),

    /** Não geográfico 0300 e 0303. */
    SHARED_COST("shared_cost"),

    /** Não geográfico 0500. */
    DONATION("donation"),

    /** Não geográfico 0800. */
    TOLL_FREE("toll_free"),

    /** Não geográfico 0900. */
    PREMIUM_RATE("premium_rate"),

    /** Um código curto designado de serviço de emergência, como 190 e 192. */
    EMERGENCY("emergency"),

    /** Qualquer outro código curto designado (Serviço de Utilidade Pública). */
    PUBLIC_UTILITY("public_utility");

    private final String code;

    TelefoneType(String code) {
        this.code = code;
    }

    /**
     * O tipo como as outras linguagens e {@code meta().type()} o escrevem, por exemplo {@code
     * "toll_free"}.
     *
     * @return o código em minúsculas
     */
    public String code() {
        return code;
    }

    /** Devolve {@link #code()}. */
    @Override
    public String toString() {
        return code;
    }
}
