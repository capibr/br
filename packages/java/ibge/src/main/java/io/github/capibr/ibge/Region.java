package io.github.capibr.ibge;

/**
 * As cinco grandes regiões do Brasil: o {@code Region} das outras linguagens; {@link #code()} dá o
 * nome que o IBGE usa.
 */
public enum Region {
    /** A região Norte. */
    NORTH("Norte"),

    /** A região Nordeste. */
    NORTHEAST("Nordeste"),

    /** A região Sudeste. */
    SOUTHEAST("Sudeste"),

    /** A região Sul. */
    SOUTH("Sul"),

    /** A região Centro-Oeste. */
    CENTER_WEST("Centro-Oeste");

    private final String code;

    Region(String code) {
        this.code = code;
    }

    /**
     * A região como as outras linguagens a escrevem, por exemplo {@code "Centro-Oeste"}.
     *
     * @return o nome que o IBGE usa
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
