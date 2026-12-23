"""The CPF validator."""

from __future__ import annotations

import re

from capibr.core import AbstractValidatableDocument, DocumentMeta, ReasonCode, random_digits

FISCAL_REGIONS: tuple[str, ...] = (
    "RS",
    "DF-GO-MS-MT-TO",
    "AC-AM-AP-PA-RO-RR",
    "CE-MA-PI",
    "AL-PB-PE-RN",
    "BA-SE",
    "MG",
    "ES-RJ",
    "SP",
    "PR-SC",
)
"""Fiscal region by the 9th digit (index 8): a group of states, not a single UF."""


class Cpf(AbstractValidatableDocument):
    """Validates Brazilian CPF (Cadastro de Pessoas Físicas) numbers.

    Applies the Mod-11 check-digit algorithm with two verification digits. Use it as
    an object (``Cpf(value).validate()``, with allow and deny lists) or through the
    module functions ``validate``, ``is_valid``, ``format``, ``strip`` and
    ``generate``, which mirror the TypeScript helpers.
    """

    @staticmethod
    def generate(*, formatted: bool = False) -> str:
        """Generates a valid CPF, masked (000.000.000-00) when ``formatted`` is true."""
        # 9 random base digits, avoiding the all-same-digit sequence (reserved as invalid).
        base = random_digits(9)
        while _is_repeated(base):
            base = random_digits(9)

        dv1 = _check_digit(base, 10)
        value = f"{base}{dv1}{_check_digit(f'{base}{dv1}', 11)}"

        return Cpf(value).format() if formatted else value

    def _document_name(self) -> str:
        return "cpf"

    def _do_validate(self) -> ReasonCode | None:
        digits = self._sanitize(self._raw)

        # CPF must have exactly 11 digits.
        if len(digits) != 11:
            return ReasonCode.WRONG_LENGTH

        # Receita Federal reserves every 11-same-digit sequence (000...000, 111...111)
        # as invalid: no valid CPF has all digits equal.
        if _is_repeated(digits):
            return ReasonCode.KNOWN_INVALID

        # DV1: weighted sum of the first 9 digits (weights 10 down to 2), mod 11.
        # DV2: weighted sum of the first 10 digits, DV1 included (weights 11 down to 2).
        # In both, a remainder below 2 gives 0, otherwise 11 - remainder.
        dv1 = _check_digit(digits[:9], 10)
        dv2 = _check_digit(digits[:10], 11)

        if digits[9:] != f"{dv1}{dv2}":
            return ReasonCode.BAD_CHECK_DIGIT

        return None

    def _extract_meta(self, normalized: str) -> DocumentMeta:
        """Fiscal region (group of states) inferred from the 9th digit."""
        return DocumentMeta(uf=FISCAL_REGIONS[int(normalized[8])])

    def _mask(self, stripped: str) -> str:
        """Canonical CPF mask: 000.000.000-00."""
        match = re.fullmatch(r"([0-9]{3})([0-9]{3})([0-9]{3})([0-9]{2})", stripped)
        return match.expand(r"\1.\2.\3-\4") if match else stripped


def _check_digit(digits: str, start_weight: int) -> int:
    """Mod-11 check digit with descending weights from ``start_weight``; rest < 2 gives 0."""
    rest = sum(int(d) * (start_weight - i) for i, d in enumerate(digits)) % 11
    return 0 if rest < 2 else 11 - rest


def _is_repeated(digits: str) -> bool:
    """True when every character of ``digits`` is the same (000..., 111..., and so on)."""
    return len(set(digits)) == 1
