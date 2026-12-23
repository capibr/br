package io.github.capibr.core;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Metadados extraídos de um documento válido, offline, a partir do próprio número.
 *
 * <p>Todo componente pode ser {@code null}, e só os que fazem sentido para cada documento trazem
 * valor ({@code uf} no CPF, {@code isHeadOffice} e {@code isAlphanumeric} no CNPJ, {@code type} no
 * CNS e assim por diante). Os componentes espelham o {@code DocumentMeta} de TypeScript, PHP e
 * Python; {@link #toMap()} dá as chaves em camelCase que as outras linguagens (e o {@code spec/})
 * usam. Crie um com {@link #builder()}.
 *
 * @param uf unidade federativa (estado), por exemplo {@code "SP"} (região fiscal do CPF, IE)
 * @param type subtipo do documento, por exemplo {@code "definitive"} ou {@code "provisional"} no
 *     CNS
 * @param brand bandeira do cartão inferida pelo BIN (melhor esforço), por exemplo {@code "visa"}
 * @param keyType tipo da chave PIX, por exemplo {@code "cpf"}, {@code "cnpj"}, {@code "email"}
 * @param isHeadOffice CNPJ: se é matriz e não filial
 * @param isAlphanumeric CNPJ: se o número usa o formato alfanumérico
 * @param pattern layout da placa, por exemplo {@code "mercosul"} ou {@code "old"}
 */
public record DocumentMeta(
        String uf,
        String type,
        String brand,
        String keyType,
        Boolean isHeadOffice,
        Boolean isAlphanumeric,
        String pattern) {

    /**
     * Começa um {@link DocumentMeta} com todos os componentes {@code null}.
     *
     * @return um novo builder
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Todos os componentes, sob a chave em camelCase que o objeto de TypeScript e o {@code spec/}
     * usam, na ordem de declaração. Componentes ausentes ficam com {@code null}.
     *
     * @return um mapa imutável com as chaves {@code "uf"}, {@code "type"}, {@code "brand"}, {@code
     *     "keyType"}, {@code "isHeadOffice"}, {@code "isAlphanumeric"} e {@code "pattern"}
     */
    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("uf", uf);
        map.put("type", type);
        map.put("brand", brand);
        map.put("keyType", keyType);
        map.put("isHeadOffice", isHeadOffice);
        map.put("isAlphanumeric", isAlphanumeric);
        map.put("pattern", pattern);
        return Collections.unmodifiableMap(map);
    }

    /** Monta um {@link DocumentMeta}, deixando {@code null} todo componente não definido. */
    public static final class Builder {
        private String uf;
        private String type;
        private String brand;
        private String keyType;
        private Boolean isHeadOffice;
        private Boolean isAlphanumeric;
        private String pattern;

        private Builder() {}

        /**
         * Define {@link DocumentMeta#uf()}.
         *
         * @param uf a unidade federativa ou a região fiscal
         * @return este builder
         */
        public Builder uf(String uf) {
            this.uf = uf;
            return this;
        }

        /**
         * Define {@link DocumentMeta#type()}.
         *
         * @param type o subtipo do documento
         * @return este builder
         */
        public Builder type(String type) {
            this.type = type;
            return this;
        }

        /**
         * Define {@link DocumentMeta#brand()}.
         *
         * @param brand a bandeira do cartão
         * @return este builder
         */
        public Builder brand(String brand) {
            this.brand = brand;
            return this;
        }

        /**
         * Define {@link DocumentMeta#keyType()}.
         *
         * @param keyType o tipo da chave PIX
         * @return este builder
         */
        public Builder keyType(String keyType) {
            this.keyType = keyType;
            return this;
        }

        /**
         * Define {@link DocumentMeta#isHeadOffice()}.
         *
         * @param isHeadOffice se o CNPJ é de matriz
         * @return este builder
         */
        public Builder isHeadOffice(Boolean isHeadOffice) {
            this.isHeadOffice = isHeadOffice;
            return this;
        }

        /**
         * Define {@link DocumentMeta#isAlphanumeric()}.
         *
         * @param isAlphanumeric se o CNPJ usa o formato alfanumérico
         * @return este builder
         */
        public Builder isAlphanumeric(Boolean isAlphanumeric) {
            this.isAlphanumeric = isAlphanumeric;
            return this;
        }

        /**
         * Define {@link DocumentMeta#pattern()}.
         *
         * @param pattern o layout da placa
         * @return este builder
         */
        public Builder pattern(String pattern) {
            this.pattern = pattern;
            return this;
        }

        /**
         * Monta os metadados.
         *
         * @return um novo {@link DocumentMeta} com os componentes definidos até aqui
         */
        public DocumentMeta build() {
            return new DocumentMeta(
                    uf, type, brand, keyType, isHeadOffice, isAlphanumeric, pattern);
        }
    }
}
