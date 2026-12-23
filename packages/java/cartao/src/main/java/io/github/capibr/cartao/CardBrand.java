package io.github.capibr.cartao;

/**
 * Card brands that {@link Cartao#generate(CardBrand, boolean)} can produce. The {@code CardBrand}
 * type of the other languages; {@link #code()} gives its string ({@code "visa"} and so on), the one
 * {@code meta().brand()} carries.
 */
public enum CardBrand {
    /** Visa. */
    VISA("visa"),

    /** Mastercard. */
    MASTERCARD("mastercard"),

    /** American Express. */
    AMEX("amex"),

    /** Elo. */
    ELO("elo"),

    /** Hipercard. */
    HIPERCARD("hipercard");

    private final String code;

    CardBrand(String code) {
        this.code = code;
    }

    /**
     * The brand as the other languages and {@code meta().brand()} write it, e.g. {@code "visa"}.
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
