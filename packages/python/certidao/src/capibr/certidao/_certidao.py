"""The civil registry certificate (matrícula) validator."""

from __future__ import annotations

from capibr.core import (
    AbstractValidatableDocument,
    DocumentMeta,
    ReasonCode,
    random_digits,
    random_int,
)

BOOK_TYPES: dict[str, str] = {
    "1": "birth",  # Livro A
    "2": "marriage",  # Livro B
    "3": "marriage",  # Livro B-Auxiliar
    "4": "death",  # Livro C
    "5": "stillbirth",  # Livro C-Auxiliar (natimorto)
    "7": "other",  # Livro E
}
"""Book-type digit (position 15) to certificate kind."""


class Certidao(AbstractValidatableDocument):
    """Validates the matrícula of Brazilian civil registry certificates.

    Birth, marriage and death certificates carry the nationwide 32-digit number of
    CNJ Provimento 63/2017, consolidated by Provimento 149/2023. Layout: CNS of the
    registry office (6), acervo (2), RCPN (2), year (4), book type (1), book (5),
    sheet (3), term (7), D1 (1), D2 (1).

    Check digits use Mod-11 with a x10 step: each digit is (weighted sum x 10) % 11,
    where a remainder of 10 gives 1. Not to be confused with the 20-digit judicial
    process number or the real-estate CNM, which use Mod-97.
    """

    @staticmethod
    def generate() -> str:
        """Generates a valid 32-digit matrícula, for fixtures only.

        A random registry office code, acervo 01, RCPN 55, a year from 1976 to 2025,
        one of the known book types, a random book, sheet and term, then both check
        digits. It does not point to a real record.
        """
        book_types = list(BOOK_TYPES)
        base = (
            random_digits(6)
            + "01"
            + "55"
            + str(random_int(1976, 2025))
            + book_types[random_int(0, len(book_types) - 1)]
            + random_digits(5)
            + random_digits(3)
            + random_digits(7)
        )
        d1 = _check_digit(base, 31)
        return f"{base}{d1}{_check_digit(f'{base}{d1}', 32)}"

    def _document_name(self) -> str:
        return "certidao"

    def _do_validate(self) -> ReasonCode | None:
        digits = self._sanitize(self._raw)

        # A matrícula has exactly 32 digits.
        if len(digits) != 32:
            return ReasonCode.WRONG_LENGTH

        d1 = _check_digit(digits[:30], 31)
        d2 = _check_digit(digits[:31], 32)
        return None if digits[30:] == f"{d1}{d2}" else ReasonCode.BAD_CHECK_DIGIT

    def _extract_meta(self, normalized: str) -> DocumentMeta:
        """Certificate kind from the book-type digit (position 15); None when unmapped."""
        return DocumentMeta(type=BOOK_TYPES.get(normalized[14]))


def _check_digit(digits: str, start_weight: int) -> int:
    """Mod-11 x10 check digit, weights descending from ``start_weight``; 10 gives 1."""
    dv = sum(int(d) * (start_weight - i) for i, d in enumerate(digits)) * 10 % 11
    return 1 if dv == 10 else dv
