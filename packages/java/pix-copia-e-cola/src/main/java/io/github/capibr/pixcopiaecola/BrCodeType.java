package io.github.capibr.pixcopiaecola;

/**
 * A static BR Code carries the PIX key; a dynamic one carries the URL of a payload. The {@code
 * BrCodeType} of the other languages; {@link #code()} gives its string, the one {@code
 * meta().type()} carries.
 */
public enum BrCodeType {
    /** The code carries the PIX key (field 26-01). */
    STATIC("static"),

    /** The code carries the URL of a payload (field 26-25). */
    DYNAMIC("dynamic");

    private final String code;

    BrCodeType(String code) {
        this.code = code;
    }

    /**
     * The type as the other languages and {@code meta().type()} write it, e.g. {@code "static"}.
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
