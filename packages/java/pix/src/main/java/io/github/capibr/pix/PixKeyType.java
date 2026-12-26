package io.github.capibr.pix;

/**
 * Os cinco tipos de chave PIX (DICT do Banco Central). É o {@code PixKeyType} das outras
 * linguagens; {@link #code()} dá a sua string ({@code "cpf"} e assim por diante), a mesma que
 * {@code meta().keyType()} traz.
 */
public enum PixKeyType {
    /** Um CPF, onze dígitos sem máscara. */
    CPF("cpf"),

    /** Um CNPJ, catorze dígitos sem máscara. */
    CNPJ("cnpj"),

    /** Um endereço de e-mail, de até 77 bytes. */
    EMAIL("email"),

    /** Um número de telefone em E.164 ({@code +5511987654321}). */
    PHONE("phone"),

    /** Uma chave aleatória (EVP): um UUID em grupos hexadecimais 8-4-4-4-12. */
    EVP("evp");

    private final String code;

    PixKeyType(String code) {
        this.code = code;
    }

    /**
     * O tipo da chave como as outras linguagens e {@code meta().keyType()} o escrevem, por exemplo
     * {@code "email"}.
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
