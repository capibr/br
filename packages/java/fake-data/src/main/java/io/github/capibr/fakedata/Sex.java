package io.github.capibr.fakedata;

/** Sexo de uma pessoa gerada: o {@code 'F' | 'M'} das outras linguagens. */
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
     * A string que as outras linguagens e o {@code spec/} usam, por exemplo {@code "F"}.
     *
     * @return o código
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
