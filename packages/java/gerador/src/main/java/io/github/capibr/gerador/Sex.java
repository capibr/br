package io.github.capibr.gerador;

/** Sex of a generated person: the {@code 'F' | 'M'} of the other languages. */
public enum Sex {
    /** Feminino. */
    F("F"),

    /** Masculino. */
    M("M");

    private final String code;

    Sex(String code) {
        this.code = code;
    }

    /**
     * The string the other languages and {@code spec/} use, e.g. {@code "F"}.
     *
     * @return the code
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
