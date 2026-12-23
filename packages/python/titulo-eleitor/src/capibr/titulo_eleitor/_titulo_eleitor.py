"""The título de eleitor validator."""

from __future__ import annotations

from capibr.core import AbstractValidatableDocument, ReasonCode, random_int


class TituloEleitor(AbstractValidatableDocument):
    """Validates Brazilian voter registration numbers (título de eleitor).

    The 12 digits are an 8-digit sequential number, the 2-digit code of the state
    where the registration was made (01 to 28), and two Mod-11 check digits: the
    first over the sequential number, the second over the state code followed by
    the first check digit (Resolução TSE nº 23.659/2021, art. 36).

    The título de eleitor has no canonical mask: ``format()`` returns the digits.
    """

    @staticmethod
    def generate() -> str:
        """Generates a valid voter registration number (12 digits, no mask).

        TypeScript and PHP take a ``formatted`` flag that changes nothing; with no mask
        to apply, the Python generator takes no argument, like the CNH one.
        """
        # 8-digit sequential number and a state code from 01 to 28.
        serial = str(random_int(1, 99999999)).zfill(8)
        uf = str(random_int(1, 28)).zfill(2)
        dv1 = _first_check_digit(serial)
        return f"{serial}{uf}{dv1}{_second_check_digit(uf, dv1)}"

    def _document_name(self) -> str:
        return "titulo-eleitor"

    def _do_validate(self) -> ReasonCode | None:
        digits = self._sanitize(self._raw)

        # The registration number has exactly 12 digits.
        if len(digits) != 12:
            return ReasonCode.WRONG_LENGTH

        # The electoral court does not issue all-same-digit sequences.
        if len(set(digits)) == 1:
            return ReasonCode.KNOWN_INVALID

        uf = digits[8:10]
        dv1 = _first_check_digit(digits[:8])
        dv2 = _second_check_digit(uf, dv1)
        if digits[10:] != f"{dv1}{dv2}":
            return ReasonCode.BAD_CHECK_DIGIT

        # The state code runs from 01 (SP) to 28 (Exterior, ZZ): Resolução TSE nº
        # 23.659/2021, art. 36, sole paragraph, item b.
        if not 1 <= int(uf) <= 28:
            return ReasonCode.UNKNOWN_UF

        return None


def _first_check_digit(serial: str) -> int:
    """Weighted sum of the sequential number (weights 2 to 9), mod 11; 10 gives 0."""
    dv = sum(int(d) * (i + 2) for i, d in enumerate(serial)) % 11
    return 0 if dv == 10 else dv


def _second_check_digit(uf: str, dv1: int) -> int:
    """State code digits and the first check digit (weights 7, 8, 9), mod 11; 10 gives 0."""
    dv = (dv1 * 9 + sum(int(d) * (i + 7) for i, d in enumerate(uf))) % 11
    return 0 if dv == 10 else dv
