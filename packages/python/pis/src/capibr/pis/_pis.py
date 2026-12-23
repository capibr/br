"""The PIS/PASEP/NIT validator."""

from __future__ import annotations

import re

from capibr.core import AbstractValidatableDocument, ReasonCode, random_digits

WEIGHTS: tuple[int, ...] = (3, 2, 9, 8, 7, 6, 5, 4, 3, 2)
"""Weights of the 10 base digits, left to right."""


class Pis(AbstractValidatableDocument):
    """Validates Brazilian PIS/PASEP/NIT (Programa de Integração Social) numbers.

    PIS, PASEP, NIT and NIS share the same 11-digit number and the same Mod-11
    check digit, so this class validates all of them.
    """

    @staticmethod
    def generate(*, formatted: bool = False) -> str:
        """Generates a valid PIS/PASEP, masked (000.00000.00-0) when ``formatted`` is true."""
        # 10 random base digits, avoiding the all-same-digit sequence (reserved as invalid).
        base = random_digits(10)
        while _is_repeated(base):
            base = random_digits(10)

        value = f"{base}{_check_digit(base)}"
        return Pis(value).format() if formatted else value

    def _document_name(self) -> str:
        return "pis"

    def _do_validate(self) -> ReasonCode | None:
        digits = self._sanitize(self._raw)

        # PIS must have exactly 11 digits.
        if len(digits) != 11:
            return ReasonCode.WRONG_LENGTH

        # Caixa Econômica Federal never issues an 11-same-digit sequence.
        if _is_repeated(digits):
            return ReasonCode.KNOWN_INVALID

        # The 11th digit is the check digit of the first 10.
        return None if digits[10] == str(_check_digit(digits)) else ReasonCode.BAD_CHECK_DIGIT

    def _mask(self, stripped: str) -> str:
        """Canonical PIS mask: 000.00000.00-0."""
        match = re.fullmatch(r"([0-9]{3})([0-9]{5})([0-9]{2})([0-9])", stripped)
        return match.expand(r"\1.\2.\3-\4") if match else stripped


def _check_digit(base: str) -> int:
    """Mod-11 check digit over the 10 base digits: 11 - remainder, where 10 and 11 give 0."""
    total = sum(int(base[i]) * weight for i, weight in enumerate(WEIGHTS))
    dv = 11 - total % 11
    return 0 if dv in (10, 11) else dv


def _is_repeated(digits: str) -> bool:
    """True when every character of ``digits`` is the same (000..., 111..., and so on)."""
    return len(set(digits)) == 1
