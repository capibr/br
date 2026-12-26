package io.github.capibr.pixcopiaecola;

/**
 * Um BR Code estático traz a chave PIX; um dinâmico traz a URL de um payload. É o {@code
 * BrCodeType} das outras linguagens; {@link #code()} dá a sua string, a mesma que {@code
 * meta().type()} traz.
 */
public enum BrCodeType {
    /** O código traz a chave PIX (campo 26-01). */
    STATIC("static"),

    /** O código traz a URL de um payload (campo 26-25). */
    DYNAMIC("dynamic");

    private final String code;

    BrCodeType(String code) {
        this.code = code;
    }

    /**
     * O tipo como as outras linguagens e {@code meta().type()} o escrevem, por exemplo {@code
     * "static"}.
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
