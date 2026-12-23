"""The RG (carteira de identidade) and CIN validator."""

from __future__ import annotations

import re
import string
from dataclasses import dataclass
from typing import Literal

from capibr.core import AbstractValidatableDocument, DocumentMeta, ReasonCode, random_digits
from capibr.cpf import Cpf

RgType = Literal["rg", "cin"]
"""``cin`` for a Carteira de Identidade Nacional (CPF number), ``rg`` otherwise."""

UFS: tuple[str, ...] = (
    *("AC", "AL", "AM", "AP", "BA", "CE", "DF", "ES", "GO", "MA", "MG", "MS", "MT", "PA"),
    *("PB", "PE", "PI", "PR", "RJ", "RN", "RO", "RR", "RS", "SC", "SE", "SP", "TO"),
)
"""The 27 federative units."""

ASCII_UPPER = str.maketrans(string.ascii_lowercase, string.ascii_uppercase)
"""Uppercases ASCII letters only, as PHP's strtoupper() does."""

WHITESPACE = re.compile(r"[\t\n\v\f\r ]")
"""ASCII whitespace."""

SEPARATORS = re.compile(r"[\t\n\v\f\r ./-]")
"""What an RG drops: ASCII whitespace, dots, hyphens and slashes."""

SHAPE = re.compile("[0-9]*X?")
"""Digits, optionally ending in X."""


@dataclass(frozen=True)
class RgInfo:
    """What a valid number is, and whether its check digits were verified.

    Mirrors the TypeScript ``RgInfo`` interface and the PHP ``RgInfo`` class;
    :meth:`to_dict` gives the keys the other languages (and ``spec/``) use.
    """

    type: RgType
    """``cin`` for a Carteira de Identidade Nacional (CPF number), ``rg`` otherwise."""

    uf: str | None
    """The state passed in ``uf``, or None."""

    checked: bool
    """True when check digits were verified (a CIN, through the CPF rule).

    False for an RG: no state publishes a check-digit rule that could be confirmed in an
    official source, so only the shape of the number is checked.
    """

    def to_dict(self) -> dict[str, str | bool | None]:
        """The fields as plain data, shaped like the TypeScript object."""
        return {"type": self.type, "uf": self.uf, "checked": self.checked}


class Rg(AbstractValidatableDocument):
    """Validates the RG (carteira de identidade) number, and the Carteira de Identidade Nacional.

    The CIN's number is the CPF. Each state numbers its own RGs (Lei 7.116/1983 leaves
    the number to the issuing body), and no state publishes a check-digit rule that could
    be confirmed in an official source. So an RG is checked for its shape only: digits,
    optionally ending in ``X``, 5 to 14 characters once separators are dropped. With
    ``cin=True`` the number is a CPF and its check digits are verified.

    ``uf`` is the issuing state (UF abbreviation, any case, ASCII whitespace allowed),
    echoed back in ``meta.uf``; a value that names no state makes the number
    ``unknown_uf``.
    """

    def __init__(self, value: str, *, uf: str | None = None, cin: bool = False) -> None:
        """Keeps ``value`` as typed, with the issuing state and the kind of number."""
        super().__init__(value)
        code = WHITESPACE.sub("", uf).translate(ASCII_UPPER) if isinstance(uf, str) else None
        # An unknown state fails validation, so it never reaches meta.
        self._uf_unknown = code is not None and code not in UFS
        self._uf = code
        self._cin = cin is True

    @staticmethod
    def generate(*, cin: bool = False, formatted: bool = False) -> str:
        """Generates a number for test data.

        A CPF when ``cin`` is true (masked as a CPF, 000.000.000-00, when ``formatted``),
        otherwise 9 random digits (an RG's shape; no state's check digit is computed, as
        none could be confirmed).
        """
        return Cpf.generate(formatted=formatted) if cin is True else random_digits(9)

    def _document_name(self) -> str:
        return "rg"

    def _sanitize(self, value: str) -> str:
        """A CIN keeps the CPF's digits only.

        An RG drops ASCII whitespace, dots, hyphens and slashes and uppercases ASCII
        letters; any other character is kept, so that validation reports it as
        ``invalid_format``.
        """
        if self._cin:
            return re.sub("[^0-9]", "", value)
        return SEPARATORS.sub("", value).translate(ASCII_UPPER)

    def _do_validate(self) -> ReasonCode | None:
        reason = Cpf(self._raw).validate().reason if self._cin else self._shape_reason()
        if reason is not None:
            return reason
        return ReasonCode.UNKNOWN_UF if self._uf_unknown else None

    def _shape_reason(self) -> ReasonCode | None:
        """Digits, optionally ending in X, 5 to 14 characters."""
        value = self._sanitize(self._raw)
        if not SHAPE.fullmatch(value):
            return ReasonCode.INVALID_FORMAT
        return ReasonCode.WRONG_LENGTH if len(value) < 5 or len(value) > 14 else None

    def _extract_meta(self, normalized: str) -> DocumentMeta:
        """The state passed in, and the kind of number (``rg`` or ``cin``)."""
        return DocumentMeta(uf=self._uf, type=self._type())

    def _mask(self, stripped: str) -> str:
        """A CIN takes the CPF mask (000.000.000-00); an RG has no national mask."""
        return Cpf(stripped).format() if self._cin else stripped

    def info(self) -> RgInfo | None:
        """Kind, state and whether check digits were verified, for a valid number.

        None when it is not valid or was accepted by the allow list only.
        """
        meta = self.validate().meta
        return None if meta is None else RgInfo(self._type(), meta.uf, self._cin)

    def _type(self) -> RgType:
        """``cin`` or ``rg``."""
        return "cin" if self._cin else "rg"
