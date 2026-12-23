package io.github.capibr.pix;

/**
 * The five PIX key types (Banco Central DICT). The {@code PixKeyType} of the other languages;
 * {@link #code()} gives its string ({@code "cpf"} and so on), the one {@code meta().keyType()}
 * carries.
 */
public enum PixKeyType {
    /** A CPF, eleven digits without the mask. */
    CPF("cpf"),

    /** A CNPJ, fourteen digits without the mask. */
    CNPJ("cnpj"),

    /** An e-mail address, up to 77 bytes. */
    EMAIL("email"),

    /** A phone number in E.164 ({@code +5511987654321}). */
    PHONE("phone"),

    /** A random key (EVP): a UUID in 8-4-4-4-12 hexadecimal groups. */
    EVP("evp");

    private final String code;

    PixKeyType(String code) {
        this.code = code;
    }

    /**
     * The key type as the other languages and {@code meta().keyType()} write it, e.g. {@code
     * "email"}.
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
