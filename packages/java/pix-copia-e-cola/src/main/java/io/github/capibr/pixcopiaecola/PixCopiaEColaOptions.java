package io.github.capibr.pixcopiaecola;

import java.util.Objects;

/**
 * The fields {@link PixCopiaECola#build(PixCopiaEColaOptions)} writes into a static BR Code: the
 * options object of TypeScript, the named arguments of PHP and the keyword arguments of Python.
 * Start with {@link #of(String, String, String)} and add the optional fields with the {@code with}
 * methods, each of which returns a new record.
 *
 * @param key the PIX key (CPF, CNPJ, e-mail, phone in E.164 or random key), as the DICT has it
 * @param merchantName the payee's name, 1 to 25 characters
 * @param merchantCity the payee's city, 1 to 15 characters
 * @param amountInCents the amount in cents (a positive integer); {@code null} lets the payer type
 *     the amount
 * @param txid the transaction id: 1 to 25 letters and digits, or {@code ***} (no id); {@code null}
 *     is {@code ***}
 * @param infoAdicional free text shown to the payer (field 26-02), or {@code null}
 * @param postalCode the payee's postal code (field 61), or {@code null}
 * @param merchantCategoryCode Merchant Category Code, 4 digits; {@code null} is {@code 0000} (not
 *     informed)
 * @param unique whether to write field 01 as {@code 12}: the code pays only once
 */
public record PixCopiaEColaOptions(
        String key,
        String merchantName,
        String merchantCity,
        Long amountInCents,
        String txid,
        String infoAdicional,
        String postalCode,
        String merchantCategoryCode,
        boolean unique) {

    /**
     * Checks that the three required fields are there.
     *
     * @throws NullPointerException when {@code key}, {@code merchantName} or {@code merchantCity}
     *     is {@code null}
     */
    public PixCopiaEColaOptions {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(merchantName, "merchantName");
        Objects.requireNonNull(merchantCity, "merchantCity");
    }

    /**
     * The required fields, with every optional one left out: no amount, no txid ({@code ***}), no
     * additional information or postal code, category {@code 0000}, reusable code.
     *
     * @param key the PIX key
     * @param merchantName the payee's name
     * @param merchantCity the payee's city
     * @return the options
     */
    public static PixCopiaEColaOptions of(String key, String merchantName, String merchantCity) {
        return new PixCopiaEColaOptions(
                key, merchantName, merchantCity, null, null, null, null, null, false);
    }

    /**
     * A copy with another PIX key.
     *
     * @param key the key
     * @return the new options
     */
    public PixCopiaEColaOptions withKey(String key) {
        return new PixCopiaEColaOptions(
                key,
                merchantName,
                merchantCity,
                amountInCents,
                txid,
                infoAdicional,
                postalCode,
                merchantCategoryCode,
                unique);
    }

    /**
     * A copy with another payee name.
     *
     * @param merchantName the name, 1 to 25 characters
     * @return the new options
     */
    public PixCopiaEColaOptions withMerchantName(String merchantName) {
        return new PixCopiaEColaOptions(
                key,
                merchantName,
                merchantCity,
                amountInCents,
                txid,
                infoAdicional,
                postalCode,
                merchantCategoryCode,
                unique);
    }

    /**
     * A copy with another payee city.
     *
     * @param merchantCity the city, 1 to 15 characters
     * @return the new options
     */
    public PixCopiaEColaOptions withMerchantCity(String merchantCity) {
        return new PixCopiaEColaOptions(
                key,
                merchantName,
                merchantCity,
                amountInCents,
                txid,
                infoAdicional,
                postalCode,
                merchantCategoryCode,
                unique);
    }

    /**
     * A copy with the amount in cents.
     *
     * @param amountInCents a positive integer, or {@code null} for none
     * @return the new options
     */
    public PixCopiaEColaOptions withAmountInCents(Long amountInCents) {
        return new PixCopiaEColaOptions(
                key,
                merchantName,
                merchantCity,
                amountInCents,
                txid,
                infoAdicional,
                postalCode,
                merchantCategoryCode,
                unique);
    }

    /**
     * A copy with the transaction id.
     *
     * @param txid 1 to 25 letters and digits, or {@code ***}
     * @return the new options
     */
    public PixCopiaEColaOptions withTxid(String txid) {
        return new PixCopiaEColaOptions(
                key,
                merchantName,
                merchantCity,
                amountInCents,
                txid,
                infoAdicional,
                postalCode,
                merchantCategoryCode,
                unique);
    }

    /**
     * A copy with the free text for the payer.
     *
     * @param infoAdicional the text, or {@code null} for none
     * @return the new options
     */
    public PixCopiaEColaOptions withInfoAdicional(String infoAdicional) {
        return new PixCopiaEColaOptions(
                key,
                merchantName,
                merchantCity,
                amountInCents,
                txid,
                infoAdicional,
                postalCode,
                merchantCategoryCode,
                unique);
    }

    /**
     * A copy with the payee's postal code.
     *
     * @param postalCode the postal code, or {@code null} for none
     * @return the new options
     */
    public PixCopiaEColaOptions withPostalCode(String postalCode) {
        return new PixCopiaEColaOptions(
                key,
                merchantName,
                merchantCity,
                amountInCents,
                txid,
                infoAdicional,
                postalCode,
                merchantCategoryCode,
                unique);
    }

    /**
     * A copy with the Merchant Category Code.
     *
     * @param merchantCategoryCode 4 digits
     * @return the new options
     */
    public PixCopiaEColaOptions withMerchantCategoryCode(String merchantCategoryCode) {
        return new PixCopiaEColaOptions(
                key,
                merchantName,
                merchantCity,
                amountInCents,
                txid,
                infoAdicional,
                postalCode,
                merchantCategoryCode,
                unique);
    }

    /**
     * A copy that pays only once ({@code true}) or can be reused ({@code false}).
     *
     * @param unique whether to write field 01 as {@code 12}
     * @return the new options
     */
    public PixCopiaEColaOptions withUnique(boolean unique) {
        return new PixCopiaEColaOptions(
                key,
                merchantName,
                merchantCity,
                amountInCents,
                txid,
                infoAdicional,
                postalCode,
                merchantCategoryCode,
                unique);
    }
}
