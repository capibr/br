"""The RENAVAM validator."""

from __future__ import annotations

from capibr.core import AbstractValidatableDocument, ReasonCode, random_digits

WEIGHTS: tuple[int, ...] = (3, 2, 9, 8, 7, 6, 5, 4, 3, 2)
"""Weights of the 10 base digits, left to right (2, 3, 4, 5, 6, 7, 8, 9, 2, 3 from the last)."""


class Renavam(AbstractValidatableDocument):
    """Validates Brazilian RENAVAM (Registro Nacional de Veículos Automotores) numbers.

    The number has 10 base digits and 1 check digit: the weighted sum of the base
    (weights 2, 3, 4, 5, 6, 7, 8, 9, 2, 3 from the last base digit to the first),
    then 11 minus the sum modulo 11; a result of 10 or 11 gives 0.

    The RENAVAM has no canonical mask: ``format()`` returns the digits.
    """

    @staticmethod
    def generate() -> str:
        """Generates a valid RENAVAM (11 digits, no mask).

        TypeScript and PHP take a ``formatted`` flag that changes nothing; with no mask
        to apply, the Python generator takes no argument, like the CNH one.
        """
        base = random_digits(10)
        while _is_repeated(base):
            base = random_digits(10)
        return f"{base}{_check_digit(base)}"

    def _document_name(self) -> str:
        return "renavam"

    def _do_validate(self) -> ReasonCode | None:
        digits = self._sanitize(self._raw)

        # A RENAVAM has exactly 11 digits.
        if len(digits) != 11:
            return ReasonCode.WRONG_LENGTH

        # The national registry does not assign a number made of one digit repeated.
        if _is_repeated(digits):
            return ReasonCode.KNOWN_INVALID

        return None if digits[10] == str(_check_digit(digits)) else ReasonCode.BAD_CHECK_DIGIT


def _check_digit(digits: str) -> int:
    """Check digit of the first 10 digits of ``digits`` (the base); any later digit is ignored."""
    total = sum(int(digits[i]) * weight for i, weight in enumerate(WEIGHTS))
    dv = 11 - total % 11
    return 0 if dv >= 10 else dv


def _is_repeated(digits: str) -> bool:
    """True when every character of ``digits`` is the same (000..., 111..., and so on)."""
    return len(set(digits)) == 1
