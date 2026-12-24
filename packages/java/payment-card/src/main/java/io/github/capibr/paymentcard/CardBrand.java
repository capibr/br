package io.github.capibr.paymentcard;

/**
 * Bandeiras de cartão que {@link PaymentCard#generate(CardBrand, boolean)} sabe gerar. É o tipo
 * {@code CardBrand} das outras linguagens; {@link #code()} dá a sua string ({@code "visa"} e assim
 * por diante), a mesma que {@code meta().brand()} traz.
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
     * A bandeira como as outras linguagens e {@code meta().brand()} a escrevem, por exemplo {@code
     * "visa"}.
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
