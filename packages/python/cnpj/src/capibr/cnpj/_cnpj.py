"""The CNPJ validator, numeric and alphanumeric."""

from __future__ import annotations

import re
import string

from capibr.core import (
    AbstractValidatableDocument,
    DocumentMeta,
    ReasonCode,
    random_digits,
    random_int,
)

ALPHABET = string.digits + string.ascii_uppercase
"""Characters of the alphanumeric CNPJ body, in the order the generator draws them."""


class Cnpj(AbstractValidatableDocument):
    """Validates Brazilian CNPJ (Cadastro Nacional da Pessoa Jurídica) numbers.

    Accepts the numeric CNPJ and the alphanumeric CNPJ that Receita Federal issues
    from July 2026: the first 12 positions may be digits or letters A-Z, the last two
    (the check digits) are always digits. Both use the same Mod-11 algorithm, with
    each character valued at its ASCII code minus 48 ('0'-'9' are 0-9, 'A'-'Z' are
    17-42). Use it as an object (``Cnpj(value).validate()``, with allow and deny
    lists) or through the module functions, which mirror the TypeScript helpers.
    """

    @staticmethod
    def generate(*, formatted: bool = False, alphanumeric: bool = False) -> str:
        """Generates a valid CNPJ.

        ``formatted`` returns the masked form (00.000.000/0000-00). ``alphanumeric``
        draws the first 12 positions from 0-9 and A-Z, with at least one letter;
        otherwise they are digits only (never one digit repeated twelve times).
        """
        base = _random_base(alphanumeric=alphanumeric)
        while not re.search("[A-Z]", base) if alphanumeric else _is_repeated(base):
            base = _random_base(alphanumeric=alphanumeric)

        dv1 = _check_digit(base)
        value = f"{base}{dv1}{_check_digit(f'{base}{dv1}')}"

        return Cnpj(value).format() if formatted else value

    def _document_name(self) -> str:
        return "cnpj"

    def _sanitize(self, value: str) -> str:
        """Removes the separators and uppercases ASCII letters.

        CNPJ keeps letters, so it cannot strip to digits only: removes ASCII
        whitespace, '.', '/' and '-' and uppercases a-z (``str.upper()`` would also
        change letters such as 'é' and 'ß', which TypeScript and PHP keep). Any other
        character is kept so that validation reports it as ``invalid_format``.
        """
        stripped = re.sub(r"[\t\n\v\f\r ./-]", "", value)
        return stripped.translate(str.maketrans(string.ascii_lowercase, string.ascii_uppercase))

    def _do_validate(self) -> ReasonCode | None:
        value = self._sanitize(self._raw)

        # A CNPJ has exactly 14 characters, counted in UTF-8 bytes as PHP's strlen() and
        # the TypeScript TextEncoder do (a lone surrogate counts 3, as TextEncoder's U+FFFD).
        if len(value.encode("utf-8", "surrogatepass")) != 14:
            return ReasonCode.WRONG_LENGTH

        # The first 12 positions are [0-9A-Z]; the check digits (13 and 14) are digits.
        if not re.fullmatch("[0-9A-Z]{12}[0-9]{2}", value):
            return ReasonCode.INVALID_FORMAT

        # Receita Federal reserves the 14-same-digit sequences (00.000.000/0000-00 and so
        # on). The check digits are digits, so only an all-digit value can repeat one.
        if _is_repeated(value):
            return ReasonCode.KNOWN_INVALID

        dv1 = _check_digit(value[:12])
        dv2 = _check_digit(value[:12] + str(dv1))

        return None if value[12:] == f"{dv1}{dv2}" else ReasonCode.BAD_CHECK_DIGIT

    def _extract_meta(self, normalized: str) -> DocumentMeta:
        """Headquarters (order number 0001 in positions 9 to 12) and the alphanumeric flag."""
        return DocumentMeta(
            is_matriz=normalized[8:12] == "0001",
            is_alphanumeric=re.search("[A-Z]", normalized) is not None,
        )

    def _mask(self, stripped: str) -> str:
        """Canonical mask XX.XXX.XXX/XXXX-00, with letters allowed in the first 12 positions."""
        match = re.fullmatch(
            "([0-9A-Z]{2})([0-9A-Z]{3})([0-9A-Z]{3})([0-9A-Z]{4})([0-9]{2})", stripped
        )
        return match.expand(r"\1.\2.\3/\4-\5") if match else stripped


def _random_base(*, alphanumeric: bool) -> str:
    """Twelve digits, or twelve characters drawn from 0-9 and A-Z."""
    if not alphanumeric:
        return random_digits(12)
    return "".join(ALPHABET[random_int(0, len(ALPHABET) - 1)] for _ in range(12))


def _check_digit(chars: str) -> int:
    """Mod-11 check digit over ``chars``.

    Weights run 2, 3, ..., 9 from the rightmost character and start again at 2 (for
    DV1 over 12 characters: 5 4 3 2 9 8 7 6 5 4 3 2). A remainder below 2 gives 0,
    otherwise 11 - remainder.
    """
    total = sum((ord(c) - 48) * (2 + i % 8) for i, c in enumerate(reversed(chars)))
    rest = total % 11
    return 0 if rest < 2 else 11 - rest


def _is_repeated(value: str) -> bool:
    """True when every character of ``value`` is the same (000..., 111..., and so on)."""
    return len(set(value)) == 1
