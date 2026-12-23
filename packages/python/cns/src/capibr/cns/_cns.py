"""The CNS validator."""

from __future__ import annotations

import re

from capibr.core import (
    AbstractValidatableDocument,
    DocumentMeta,
    ReasonCode,
    random_digits,
    random_int,
)


class Cns(AbstractValidatableDocument):
    """Validates Brazilian CNS (Cartão Nacional de Saúde) numbers.

    Follows the Ministry of Health routine: a card starting with 1 or 2 is
    definitive and derived from a PIS number; a card starting with 7, 8 or 9 is
    provisional and only needs its weighted sum to be divisible by 11.
    """

    @staticmethod
    def generate(*, formatted: bool = False) -> str:
        """Generates a valid CNS (provisional type, leading 7, 8 or 9).

        Provisional cards only require the weighted sum (weights 15 down to 1) to be
        divisible by 11, so the first 14 digits are drawn at random and the last one
        is solved; when no single digit closes the sum, it draws again. ``formatted``
        returns the masked form (000 0000 0000 0000).
        """
        while True:
            head = random_digits(14, str(random_int(7, 9)))
            # The 15th weight is 1, so the last digit must make the total divisible by 11.
            last = (11 - _weighted_sum(head) % 11) % 11
            if last < 10:
                value = f"{head}{last}"
                return Cns(value).format() if formatted else value
            # A last digit of 10 does not exist: draw again.

    def _document_name(self) -> str:
        return "cns"

    def _do_validate(self) -> ReasonCode | None:
        digits = self._sanitize(self._raw)

        # CNS must have exactly 15 digits.
        if len(digits) != 15:
            return ReasonCode.WRONG_LENGTH

        first = digits[0]

        # Definitive (1 or 2): built from the PIS in the first 11 digits (weights 15
        # down to 5). DV = 11 - remainder, with the Ministry of Health rules:
        #   - DV 11 becomes 0, suffix '000';
        #   - DV 10: add 2 to the sum, DV = 11 - new remainder, suffix '001';
        #   - otherwise suffix '000'.
        if first in ("1", "2"):
            pis = digits[:11]
            total = _weighted_sum(pis)
            dv = 11 - total % 11
            if dv == 11:
                expected = f"{pis}0000"
            elif dv == 10:
                total += 2
                dv = 11 - total % 11
                expected = f"{pis}001{dv}"
            else:
                expected = f"{pis}000{dv}"
            return None if digits == expected else ReasonCode.BAD_CHECK_DIGIT

        # Provisional (7, 8 or 9): the weighted sum (15 down to 1) must be divisible by 11.
        if first in ("7", "8", "9"):
            return None if _weighted_sum(digits) % 11 == 0 else ReasonCode.BAD_CHECK_DIGIT

        # Any other leading digit is not a CNS range.
        return ReasonCode.INVALID_FORMAT

    def _extract_meta(self, normalized: str) -> DocumentMeta:
        """CNS type from the leading digit: 1 and 2 definitive, 7, 8 and 9 provisional."""
        return DocumentMeta(type="definitive" if normalized[0] in ("1", "2") else "provisional")

    def _mask(self, stripped: str) -> str:
        """Canonical CNS mask: 000 0000 0000 0000."""
        match = re.fullmatch("([0-9]{3})([0-9]{4})([0-9]{4})([0-9]{4})", stripped)
        return match.expand(r"\1 \2 \3 \4") if match else stripped


def _weighted_sum(digits: str) -> int:
    """Sum of each digit of ``digits`` times its weight, from 15 down."""
    return sum(int(d) * (15 - i) for i, d in enumerate(digits))
