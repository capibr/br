package io.github.capibr.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ReasonCodeTest {
    @Test
    void eachConstantCarriesItsSpecCode() {
        assertEquals("invalid_format", ReasonCode.INVALID_FORMAT.code());
        assertEquals("wrong_length", ReasonCode.WRONG_LENGTH.code());
        assertEquals("bad_check_digit", ReasonCode.BAD_CHECK_DIGIT.code());
        assertEquals("unknown_uf", ReasonCode.UNKNOWN_UF.code());
        assertEquals("known_invalid", ReasonCode.KNOWN_INVALID.code());
        assertEquals("denied", ReasonCode.DENIED.code());
    }

    @Test
    void printsAsItsCode() {
        assertEquals("bad_check_digit", ReasonCode.BAD_CHECK_DIGIT.toString());
        assertEquals("reason: denied", "reason: " + ReasonCode.DENIED);
    }
}
