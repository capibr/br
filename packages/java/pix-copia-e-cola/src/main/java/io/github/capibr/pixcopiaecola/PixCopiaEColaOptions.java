package io.github.capibr.pixcopiaecola;

import java.util.Objects;

/**
 * Os campos que {@link PixCopiaECola#build(PixCopiaEColaOptions)} escreve num BR Code estático: o
 * objeto de opções de TypeScript, os argumentos nomeados de PHP e os argumentos nomeados de Python.
 * Comece com {@link #of(String, String, String)} e acrescente os campos opcionais com os métodos
 * {@code with}, cada um devolvendo um novo record.
 *
 * @param key a chave PIX (CPF, CNPJ, e-mail, telefone em E.164 ou chave aleatória), como o DICT a
 *     guarda
 * @param merchantName o nome do recebedor, de 1 a 25 caracteres
 * @param merchantCity a cidade do recebedor, de 1 a 15 caracteres
 * @param amountInCents o valor em centavos (um inteiro positivo); {@code null} deixa o pagador
 *     digitar o valor
 * @param txid o identificador da transação: de 1 a 25 letras e dígitos, ou {@code ***} (sem
 *     identificador); {@code null} vale {@code ***}
 * @param additionalInfo texto livre mostrado ao pagador (campo 26-02), ou {@code null}
 * @param postalCode o CEP do recebedor (campo 61), ou {@code null}
 * @param merchantCategoryCode Merchant Category Code, 4 dígitos; {@code null} vale {@code 0000}
 *     (não informado)
 * @param unique se escreve o campo 01 como {@code 12}: o código paga uma só vez
 */
public record PixCopiaEColaOptions(
        String key,
        String merchantName,
        String merchantCity,
        Long amountInCents,
        String txid,
        String additionalInfo,
        String postalCode,
        String merchantCategoryCode,
        boolean unique) {

    /**
     * Confere que os três campos obrigatórios estão presentes.
     *
     * @throws NullPointerException quando {@code key}, {@code merchantName} ou {@code merchantCity}
     *     é {@code null}
     */
    public PixCopiaEColaOptions {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(merchantName, "merchantName");
        Objects.requireNonNull(merchantCity, "merchantCity");
    }

    /**
     * Os campos obrigatórios, com todos os opcionais de fora: sem valor, sem txid ({@code ***}),
     * sem informação adicional nem CEP, categoria {@code 0000}, código reutilizável.
     *
     * @param key a chave PIX
     * @param merchantName o nome do recebedor
     * @param merchantCity a cidade do recebedor
     * @return as opções
     */
    public static PixCopiaEColaOptions of(String key, String merchantName, String merchantCity) {
        return new PixCopiaEColaOptions(
                key, merchantName, merchantCity, null, null, null, null, null, false);
    }

    /**
     * Uma cópia com outra chave PIX.
     *
     * @param key a chave
     * @return as novas opções
     */
    public PixCopiaEColaOptions withKey(String key) {
        return new PixCopiaEColaOptions(
                key,
                merchantName,
                merchantCity,
                amountInCents,
                txid,
                additionalInfo,
                postalCode,
                merchantCategoryCode,
                unique);
    }

    /**
     * Uma cópia com outro nome de recebedor.
     *
     * @param merchantName o nome, de 1 a 25 caracteres
     * @return as novas opções
     */
    public PixCopiaEColaOptions withMerchantName(String merchantName) {
        return new PixCopiaEColaOptions(
                key,
                merchantName,
                merchantCity,
                amountInCents,
                txid,
                additionalInfo,
                postalCode,
                merchantCategoryCode,
                unique);
    }

    /**
     * Uma cópia com outra cidade de recebedor.
     *
     * @param merchantCity a cidade, de 1 a 15 caracteres
     * @return as novas opções
     */
    public PixCopiaEColaOptions withMerchantCity(String merchantCity) {
        return new PixCopiaEColaOptions(
                key,
                merchantName,
                merchantCity,
                amountInCents,
                txid,
                additionalInfo,
                postalCode,
                merchantCategoryCode,
                unique);
    }

    /**
     * Uma cópia com o valor em centavos.
     *
     * @param amountInCents um inteiro positivo, ou {@code null} para nenhum
     * @return as novas opções
     */
    public PixCopiaEColaOptions withAmountInCents(Long amountInCents) {
        return new PixCopiaEColaOptions(
                key,
                merchantName,
                merchantCity,
                amountInCents,
                txid,
                additionalInfo,
                postalCode,
                merchantCategoryCode,
                unique);
    }

    /**
     * Uma cópia com o identificador da transação.
     *
     * @param txid de 1 a 25 letras e dígitos, ou {@code ***}
     * @return as novas opções
     */
    public PixCopiaEColaOptions withTxid(String txid) {
        return new PixCopiaEColaOptions(
                key,
                merchantName,
                merchantCity,
                amountInCents,
                txid,
                additionalInfo,
                postalCode,
                merchantCategoryCode,
                unique);
    }

    /**
     * Uma cópia com o texto livre para o pagador.
     *
     * @param additionalInfo o texto, ou {@code null} para nenhum
     * @return as novas opções
     */
    public PixCopiaEColaOptions withAdditionalInfo(String additionalInfo) {
        return new PixCopiaEColaOptions(
                key,
                merchantName,
                merchantCity,
                amountInCents,
                txid,
                additionalInfo,
                postalCode,
                merchantCategoryCode,
                unique);
    }

    /**
     * Uma cópia com o CEP do recebedor.
     *
     * @param postalCode o CEP, ou {@code null} para nenhum
     * @return as novas opções
     */
    public PixCopiaEColaOptions withPostalCode(String postalCode) {
        return new PixCopiaEColaOptions(
                key,
                merchantName,
                merchantCity,
                amountInCents,
                txid,
                additionalInfo,
                postalCode,
                merchantCategoryCode,
                unique);
    }

    /**
     * Uma cópia com o Merchant Category Code.
     *
     * @param merchantCategoryCode 4 dígitos
     * @return as novas opções
     */
    public PixCopiaEColaOptions withMerchantCategoryCode(String merchantCategoryCode) {
        return new PixCopiaEColaOptions(
                key,
                merchantName,
                merchantCity,
                amountInCents,
                txid,
                additionalInfo,
                postalCode,
                merchantCategoryCode,
                unique);
    }

    /**
     * Uma cópia que paga uma só vez ({@code true}) ou pode ser reutilizada ({@code false}).
     *
     * @param unique se escreve o campo 01 como {@code 12}
     * @return as novas opções
     */
    public PixCopiaEColaOptions withUnique(boolean unique) {
        return new PixCopiaEColaOptions(
                key,
                merchantName,
                merchantCity,
                amountInCents,
                txid,
                additionalInfo,
                postalCode,
                merchantCategoryCode,
                unique);
    }
}
