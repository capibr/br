"""The CNH validator."""

from __future__ import annotations

from capibr.core import AbstractValidatableDocument, ReasonCode, random_digits


class Cnh(AbstractValidatableDocument):
    """Validates the registration number of the CNH (Carteira Nacional de Habilitação).

    The number has 9 base digits and 2 check digits, both over the 9 base digits:

    1. DV1: weighted sum with weights 9 down to 1, modulo 11. A remainder of 10
       gives 0 and marks DV1 as overflowed.
    2. DV2: weighted sum with weights 1 up to 9, modulo 11. When DV1 overflowed, 2
       is subtracted, wrapping a negative result by adding 9 (so 0 becomes 9 and 1
       becomes 10). A result of 10 gives 0.

    The CNH has no canonical mask: ``format()`` returns the digits.
    """

    @staticmethod
    def generate() -> str:
        """Generates a valid CNH registration number (11 digits, no mask)."""
        # A base of one digit repeated nine times gives that digit eleven times, which
        # validation rejects as known_invalid, so it is drawn again.
        base = random_digits(9)
        while _is_repeated(base):
            base = random_digits(9)
        return base + _check_digits(base)

    def _document_name(self) -> str:
        return "cnh"

    def _do_validate(self) -> ReasonCode | None:
        digits = self._sanitize(self._raw)

        # A CNH registration number has exactly 11 digits.
        if len(digits) != 11:
            return ReasonCode.WRONG_LENGTH

        # The issuing authority does not use a number made of one digit repeated.
        if _is_repeated(digits):
            return ReasonCode.KNOWN_INVALID

        return None if digits[9:] == _check_digits(digits) else ReasonCode.BAD_CHECK_DIGIT


def _check_digits(digits: str) -> str:
    """The two check digits of the first 9 digits of ``digits`` (the base), as a string."""
    sum1 = 0
    sum2 = 0
    for i in range(9):
        digit = int(digits[i])
        sum1 += digit * (9 - i)
        sum2 += digit * (i + 1)

    dv1 = sum1 % 11
    dv2 = sum2 % 11
    if dv1 == 10:
        dv1 = 0
        # Subtract 2, adding 9 when the result is negative: the same as (dv2 + 9) % 11
        # for a remainder from 0 to 10.
        dv2 = (dv2 + 9) % 11
    if dv2 == 10:
        dv2 = 0

    return f"{dv1}{dv2}"


def _is_repeated(digits: str) -> bool:
    """True when every character of ``digits`` is the same (000..., 111..., and so on)."""
    return len(set(digits)) == 1
