"""The PIX key validator."""

from __future__ import annotations

import re
from typing import Literal

from capibr.cnpj import Cnpj
from capibr.core import (
    AbstractValidatableDocument,
    DocumentMeta,
    ReasonCode,
    random_digits,
    random_int,
)
from capibr.cpf import Cpf

PixKeyType = Literal["cpf", "cnpj", "email", "phone", "evp"]
"""The five PIX key types (Banco Central DICT)."""

EVP = re.compile("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}")
"""Random key (EVP): a UUID in 8-4-4-4-12 hexadecimal groups, any version, any case."""

PHONE = re.compile(r"\+[1-9][0-9]{2,14}")
"""Phone key in E.164: '+', a non-zero leading digit, 3 to 15 digits in all."""

EMAIL = re.compile(r"[^@\t\n\v\f\r ]+@[^@\t\n\v\f\r ]+\.[^@\t\n\v\f\r ]+")
"""Pragmatic e-mail shape: something, '@', something, '.', something.

No '@' or ASCII whitespace in the parts. The class is spelled out (not ``\\s``)
because ``\\s`` matches Unicode spaces in Python and JavaScript but only ASCII ones
in PHP.
"""

EMAIL_MAX_LENGTH = 77
"""The DICT caps an e-mail key at 77 characters (counted in UTF-8 bytes)."""

TRIMMED = " \t\n\r\0\v"
"""What PHP's trim() removes: space, tab, line feed, carriage return, NUL and vertical tab."""

DDDS: tuple[str, ...] = (
    *("11", "12", "13", "14", "15", "16", "17", "18", "19"),
    *("21", "22", "24", "27", "28"),
    *("31", "32", "33", "34", "35", "37", "38"),
    *("41", "42", "43", "44", "45", "46", "47", "48", "49"),
    *("51", "53", "54", "55"),
    *("61", "62", "63", "64", "65", "66", "67", "68", "69"),
    *("71", "73", "74", "75", "77", "79"),
    *("81", "82", "83", "84", "85", "86", "87", "88", "89"),
    *("91", "92", "93", "94", "95", "96", "97", "98", "99"),
)
"""The 67 area codes (DDD) Anatel assigns in Brazil, used by the phone generator."""


class Pix(AbstractValidatableDocument):
    """Validates PIX keys (Banco Central DICT), a composite of the five key types.

    CPF, CNPJ, e-mail, phone (E.164) and the random key (EVP, a UUID). Validation is
    format and checksum only (CPF and CNPJ keys go through their own validators); it
    does not check whether the key is registered in the DICT, which is an online
    lookup. The detected type is exposed as ``meta.key_type``.
    """

    @staticmethod
    def generate(key_type: PixKeyType = "evp") -> str:
        """Generates a valid PIX key of the given type (a random key by default).

        CPF and CNPJ keys are unmasked; the e-mail uses the reserved ``example.com``
        domain; the phone is a Brazilian mobile in E.164 (``+55``, a real area code and
        9 digits starting with 9). For test data only: none of them is registered in
        the DICT. Raises :class:`ValueError` when ``key_type`` is not one of the
        :data:`PixKeyType` values.
        """
        if key_type == "cpf":
            return Cpf.generate()
        if key_type == "cnpj":
            return Cnpj.generate()
        if key_type == "email":
            return f"pix{random_digits(8)}@example.com"
        if key_type == "phone":
            return f"+55{DDDS[random_int(0, len(DDDS) - 1)]}9{random_digits(8)}"
        if key_type == "evp":
            return _random_uuid()
        raise ValueError(f"Unknown PIX key type: {key_type}")

    def _document_name(self) -> str:
        return "pix"

    def _sanitize(self, value: str) -> str:
        """Removes the surrounding characters that PHP's trim() removes, nothing else.

        PIX keys are not digit-only: the value is kept as typed, so that every language
        trims the same way.
        """
        return value.strip(TRIMMED)

    def _do_validate(self) -> ReasonCode | None:
        value = self._sanitize(self._raw)
        key_type = _detect_type(value)
        if key_type is None:
            return ReasonCode.INVALID_FORMAT
        if key_type == "cpf":
            return None if Cpf(value).is_valid() else ReasonCode.BAD_CHECK_DIGIT
        if key_type == "cnpj":
            return None if Cnpj(value).is_valid() else ReasonCode.BAD_CHECK_DIGIT
        return None

    def _extract_meta(self, normalized: str) -> DocumentMeta:
        """The detected key type."""
        return DocumentMeta(key_type=_detect_type(normalized))


def _detect_type(value: str) -> PixKeyType | None:
    """Classifies the key by its shape.

    Order matters: '+' and '@' are unambiguous; a UUID is checked before the
    digit-only lengths of CPF (11) and CNPJ (14).
    """
    if value.startswith("+"):
        return "phone" if PHONE.fullmatch(value) else None
    if "@" in value:
        # Counted in UTF-8 bytes, as PHP's strlen() and the TypeScript TextEncoder do (a
        # lone surrogate counts 3, as TextEncoder's U+FFFD).
        length = len(value.encode("utf-8", "surrogatepass"))
        return "email" if length <= EMAIL_MAX_LENGTH and EMAIL.fullmatch(value) else None
    if EVP.fullmatch(value):
        return "evp"
    if re.fullmatch("[0-9]{11}", value):
        return "cpf"
    if re.fullmatch("[0-9]{14}", value):
        return "cnpj"
    return None


def _random_uuid() -> str:
    """A random version-4 UUID in lower case (the variant is drawn first, as in TypeScript)."""
    variant = "89ab"[random_int(0, 3)]
    return f"{_hex(8)}-{_hex(4)}-4{_hex(3)}-{variant}{_hex(3)}-{_hex(12)}"


def _hex(count: int) -> str:
    """``count`` random lower-case hexadecimal digits."""
    return "".join(f"{random_int(0, 15):x}" for _ in range(count))
