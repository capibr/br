package io.github.capibr.feriados;

/**
 * The kind of a {@link Holiday}: the {@code HolidayType} of the other languages; {@link #code()}
 * gives its string. When two entries fall on the same date, the one declared first wins: a national
 * holiday beats a state one, which beats an optional day off.
 */
public enum HolidayType {
    /** A national holiday (feriado nacional). */
    NATIONAL("national"),

    /** A state holiday (feriado estadual). */
    STATE("state"),

    /** A federal optional day off (ponto facultativo), which is not a holiday. */
    OPTIONAL("optional");

    private final String code;

    HolidayType(String code) {
        this.code = code;
    }

    /**
     * The type as the other languages write it, e.g. {@code "national"}.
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
