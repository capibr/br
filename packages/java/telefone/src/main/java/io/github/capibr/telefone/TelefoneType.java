package io.github.capibr.telefone;

/**
 * Kind of a Brazilian phone number, by Anatel's numbering plan. The {@code TelefoneType} of the
 * other languages; {@link #code()} gives its string, the one {@code meta().type()} carries.
 */
public enum TelefoneType {
    /** 8-digit user code starting with 2 to 6 (fixed line and multimedia service). */
    LANDLINE("landline"),

    /** 9-digit user code starting with 7, 8 or 9 (Serviço Móvel Pessoal). */
    MOBILE("mobile"),

    /** 9-digit user code starting with 700 (Serviço Móvel Global por Satélite). */
    SATELLITE("satellite"),

    /** Non-geographic 0300 and 0303. */
    SHARED_COST("shared_cost"),

    /** Non-geographic 0500. */
    DONATION("donation"),

    /** Non-geographic 0800. */
    TOLL_FREE("toll_free"),

    /** Non-geographic 0900. */
    PREMIUM_RATE("premium_rate"),

    /** A designated short code of an emergency service, such as 190 and 192. */
    EMERGENCY("emergency"),

    /** Any other designated short code (Serviço de Utilidade Pública). */
    PUBLIC_UTILITY("public_utility");

    private final String code;

    TelefoneType(String code) {
        this.code = code;
    }

    /**
     * The kind as the other languages and {@code meta().type()} write it, e.g. {@code "toll_free"}.
     *
     * @return the lower-case code
     */
    public String code() {
        return code;
    }

    /** Returns {@link #code()}. */
    @Override
    public String toString() {
        return code;
    }
}
