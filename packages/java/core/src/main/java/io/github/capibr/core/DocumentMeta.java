package io.github.capibr.core;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Metadata extracted from a valid document, offline, from the number itself.
 *
 * <p>Every component may be {@code null}, and only the ones meaningful to a given document carry a
 * value ({@code uf} for CPF, {@code isMatriz} and {@code isAlphanumeric} for CNPJ, {@code type} for
 * CNS and so on). The components mirror the TypeScript {@code DocumentMeta}, the PHP {@code
 * DocumentMeta} and the Python {@code DocumentMeta}; {@link #toMap()} gives the camelCase keys the
 * other languages (and {@code spec/}) use. Build one with {@link #builder()}.
 *
 * @param uf federative unit (state), e.g. {@code "SP"} (CPF fiscal region, IE)
 * @param type document subtype, e.g. CNS {@code "definitive"} or {@code "provisional"}
 * @param brand card brand inferred from the BIN (best-effort), e.g. {@code "visa"}
 * @param keyType PIX key type, e.g. {@code "cpf"}, {@code "cnpj"}, {@code "email"}
 * @param isMatriz CNPJ: whether it is a headquarters (matriz) rather than a branch
 * @param isAlphanumeric CNPJ: whether the number uses the alphanumeric format
 * @param pattern plate layout, e.g. {@code "mercosul"} or {@code "old"}
 */
public record DocumentMeta(
        String uf,
        String type,
        String brand,
        String keyType,
        Boolean isMatriz,
        Boolean isAlphanumeric,
        String pattern) {

    /**
     * Starts a {@link DocumentMeta} with every component {@code null}.
     *
     * @return a new builder
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Every component, under the camelCase key the TypeScript object and {@code spec/} use, in
     * declaration order. Absent components map to {@code null}.
     *
     * @return an unmodifiable map from {@code "uf"}, {@code "type"}, {@code "brand"}, {@code
     *     "keyType"}, {@code "isMatriz"}, {@code "isAlphanumeric"} and {@code "pattern"}
     */
    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("uf", uf);
        map.put("type", type);
        map.put("brand", brand);
        map.put("keyType", keyType);
        map.put("isMatriz", isMatriz);
        map.put("isAlphanumeric", isAlphanumeric);
        map.put("pattern", pattern);
        return Collections.unmodifiableMap(map);
    }

    /** Builds a {@link DocumentMeta}, leaving every component not set {@code null}. */
    public static final class Builder {
        private String uf;
        private String type;
        private String brand;
        private String keyType;
        private Boolean isMatriz;
        private Boolean isAlphanumeric;
        private String pattern;

        private Builder() {}

        /**
         * Sets {@link DocumentMeta#uf()}.
         *
         * @param uf the federative unit or fiscal region
         * @return this builder
         */
        public Builder uf(String uf) {
            this.uf = uf;
            return this;
        }

        /**
         * Sets {@link DocumentMeta#type()}.
         *
         * @param type the document subtype
         * @return this builder
         */
        public Builder type(String type) {
            this.type = type;
            return this;
        }

        /**
         * Sets {@link DocumentMeta#brand()}.
         *
         * @param brand the card brand
         * @return this builder
         */
        public Builder brand(String brand) {
            this.brand = brand;
            return this;
        }

        /**
         * Sets {@link DocumentMeta#keyType()}.
         *
         * @param keyType the PIX key type
         * @return this builder
         */
        public Builder keyType(String keyType) {
            this.keyType = keyType;
            return this;
        }

        /**
         * Sets {@link DocumentMeta#isMatriz()}.
         *
         * @param isMatriz whether the CNPJ is a headquarters
         * @return this builder
         */
        public Builder isMatriz(Boolean isMatriz) {
            this.isMatriz = isMatriz;
            return this;
        }

        /**
         * Sets {@link DocumentMeta#isAlphanumeric()}.
         *
         * @param isAlphanumeric whether the CNPJ uses the alphanumeric format
         * @return this builder
         */
        public Builder isAlphanumeric(Boolean isAlphanumeric) {
            this.isAlphanumeric = isAlphanumeric;
            return this;
        }

        /**
         * Sets {@link DocumentMeta#pattern()}.
         *
         * @param pattern the plate layout
         * @return this builder
         */
        public Builder pattern(String pattern) {
            this.pattern = pattern;
            return this;
        }

        /**
         * Builds the metadata.
         *
         * @return a new {@link DocumentMeta} with the components set so far
         */
        public DocumentMeta build() {
            return new DocumentMeta(uf, type, brand, keyType, isMatriz, isAlphanumeric, pattern);
        }
    }
}
