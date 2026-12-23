"""The phone number validator, by Anatel's numbering plan."""

from __future__ import annotations

import re
from dataclasses import dataclass
from typing import Literal

from capibr.core import (
    AbstractValidatableDocument,
    DocumentMeta,
    ReasonCode,
    ValidationError,
    random_digits,
    random_int,
)
from capibr.ddd import all as all_ddds
from capibr.ddd import info as ddd_info
from capibr.telefone._short_codes import SHORT_CODES

ShortCodeType = Literal["emergency", "public_utility"]
"""Kind of a designated short code (código de acesso a Serviço de Utilidade Pública)."""

TelefoneType = Literal[
    "landline",
    "mobile",
    "satellite",
    "shared_cost",
    "donation",
    "toll_free",
    "premium_rate",
    "emergency",
    "public_utility",
]
"""Kind of a Brazilian phone number, by Anatel's numbering plan.

- ``landline``: 8-digit user code starting with 2 to 6 (fixed line and multimedia service).
- ``mobile``: 9-digit user code starting with 7, 8 or 9 (Serviço Móvel Pessoal).
- ``satellite``: 9-digit user code starting with 700 (Serviço Móvel Global por Satélite).
- ``shared_cost`` (0300, 0303), ``donation`` (0500), ``toll_free`` (0800),
  ``premium_rate`` (0900): non-geographic numbers.
- ``emergency``, ``public_utility``: designated short codes, such as 190 and 192.
"""

NON_GEOGRAPHIC: dict[str, TelefoneType] = {
    "300": "shared_cost",
    "303": "shared_cost",
    "500": "donation",
    "800": "toll_free",
    "900": "premium_rate",
}
"""Series of the non-geographic codes (Código Não Geográfico, 10 digits after the prefix 0).

Resolução Anatel 749/2022, art. 18.
"""

SEPARATORS = re.compile(r"[\t\n\v\f\r ().-]")
"""What the number drops: ASCII whitespace, dots, hyphens and parentheses."""

AREA_CODE_TYPES: tuple[TelefoneType, ...] = ("landline", "mobile", "satellite")
"""The kinds of number that have an area code."""

LANDLINE = re.compile(r"([1-9][0-9])([0-9]{4})([0-9]{4})")
"""Area code and 8-digit user code, split into the groups of the national mask."""

MOBILE = re.compile(r"([1-9][0-9])([0-9]{5})([0-9]{4})")
"""Area code and 9-digit user code, split into the groups of the national mask."""

NON_GEOGRAPHIC_MASK = re.compile(r"(0[0-9]{3})([0-9]{3})([0-9]{4})")
"""A non-geographic number, split into the groups of its mask."""


@dataclass(frozen=True)
class TelefoneInfo:
    """What a valid number is: its kind, and its DDD and state when it has an area code.

    Mirrors the TypeScript ``TelefoneInfo`` interface and the PHP ``TelefoneInfo`` class;
    :meth:`to_dict` gives the keys the other languages (and ``spec/``) use.
    """

    type: TelefoneType
    """The kind of number."""

    ddd: str | None
    """The two-digit area code (Código Nacional), or None for numbers without one."""

    uf: str | None
    """The state the area code belongs to, or None for numbers without one."""

    def to_dict(self) -> dict[str, str | None]:
        """The fields as plain data, shaped like the TypeScript object."""
        return {"type": self.type, "ddd": self.ddd, "uf": self.uf}


class Telefone(AbstractValidatableDocument):
    """Validates Brazilian phone numbers by Anatel's numbering plan (Resolução Anatel 749/2022).

    Numbers with an area code (landline, mobile, satellite), non-geographic numbers (0300,
    0303, 0500, 0800, 0900) and designated short codes (190, 192 and others). The input
    may carry the country code (``+55``), the national prefix ``0``, a carrier selection
    code (``0 21 11 ...``), ASCII whitespace, dots, hyphens and parentheses.
    """

    @staticmethod
    def generate(
        telefone_type: TelefoneType = "mobile",
        ddd: str | int | None = None,
        *,
        formatted: bool = False,
    ) -> str:
        """Generates a valid number of the given kind, for test data.

        Mobile numbers start with 9 and landlines with 2 to 5, the ranges in use; the plan
        also reserves 7 and 8 (mobile) and 6 (landline) for later use. ``ddd`` is the area
        code of landline, mobile and satellite numbers (a random one when None; ignored by
        the other kinds). ``formatted`` returns the national form. Raises
        :class:`ValidationError` (reason ``unknown_uf``) when ``ddd`` is not a Código
        Nacional in force, and :class:`ValueError` when ``telefone_type`` is not a
        :data:`TelefoneType`.
        """
        value = _draw(telefone_type, ddd)
        return Telefone(value).format() if formatted else value

    def _document_name(self) -> str:
        return "telefone"

    def _sanitize(self, value: str) -> str:
        """Brings the number to its national form.

        Drops ASCII whitespace, dots, hyphens and parentheses, then the country code
        (``+55``, or ``55`` before 10 or 11 digits), the national prefix ``0`` with a
        carrier selection code (``0`` + 2 digits before 10 or 11 digits) or alone (before
        10 or 11 digits). A non-geographic number keeps its ``0``. Any other character is
        kept, so that validation reports it as ``invalid_format``.
        """
        s = SEPARATORS.sub("", value)
        if s.startswith("+55"):
            return s[3:]
        if re.fullmatch("55[0-9]{10,11}", s):
            return s[2:]
        if re.fullmatch("0[1-9]{2}[0-9]{10,11}", s):
            return s[3:]
        if re.fullmatch("0[0-9]{10,11}", s) and not _is_non_geographic(s):
            return s[1:]
        return s

    def _do_validate(self) -> ReasonCode | None:
        n = self._sanitize(self._raw)

        if re.search("[^0-9]", n):
            return ReasonCode.INVALID_FORMAT

        # Short codes: 3 digits (art. 13), some with extension digits (art. 14, § 3).
        if 3 <= len(n) <= 5:
            return None if n in SHORT_CODES else ReasonCode.INVALID_FORMAT

        # A number that still starts with 0 can only be a non-geographic one (art. 18).
        if n.startswith("0"):
            return None if _is_non_geographic(n) else ReasonCode.WRONG_LENGTH

        # Area code + 8-digit user code starting with 2 to 6 (art. 11), or + 9-digit user
        # code starting with 7, 8 or 9 (art. 12).
        first = {10: "[2-6]", 11: "[7-9]"}.get(len(n))
        if first is None:
            return ReasonCode.WRONG_LENGTH
        if not re.match(first, n[2:]):
            return ReasonCode.INVALID_FORMAT

        return ReasonCode.UNKNOWN_UF if ddd_info(n[:2]) is None else None

    def _extract_meta(self, normalized: str) -> DocumentMeta:
        """Kind of a valid number, and the state of its area code when it has one."""
        telefone_type = _type_of(normalized)
        return DocumentMeta(type=telefone_type, uf=_uf_of(normalized, telefone_type))

    def info(self) -> TelefoneInfo | None:
        """Kind, area code and state of a valid number.

        None when the number is not valid or was accepted by the allow list only (which
        proves nothing about its shape).
        """
        result = self.validate()
        if result.meta is None:
            return None
        telefone_type = _type_of(result.normalized)
        has_area_code = telefone_type in AREA_CODE_TYPES
        return TelefoneInfo(
            type=telefone_type,
            ddd=result.normalized[:2] if has_area_code else None,
            uf=result.meta.uf,
        )

    def format_e164(self) -> str:
        """The number in E.164 form (``+5511987654321``) when it has an area code.

        Any other value is returned as :meth:`strip` gives it (best-effort, does not
        validate).
        """
        n = self.strip()
        return f"+55{n}" if re.fullmatch("[1-9][0-9]{9,10}", n) else n

    def _mask(self, stripped: str) -> str:
        """National form: ``(11) 2345-6789``, ``(11) 98765-4321``, ``0800 123 4567``.

        A short code or a value that fits no mask is returned as :meth:`strip` gives it.
        """
        for pattern, template in (
            (LANDLINE, r"(\1) \2-\3"),
            (MOBILE, r"(\1) \2-\3"),
            (NON_GEOGRAPHIC_MASK, r"\1 \2 \3"),
        ):
            match = pattern.fullmatch(stripped)
            if match:
                return match.expand(template)
        return stripped


def _draw(telefone_type: TelefoneType, ddd: str | int | None) -> str:
    """A random number of the given kind."""
    short_codes = [code for code, kind in SHORT_CODES.items() if kind == telefone_type]
    if short_codes:
        return short_codes[random_int(0, len(short_codes) - 1)]

    series = [code for code, kind in NON_GEOGRAPHIC.items() if kind == telefone_type]
    if series:
        return f"0{series[random_int(0, len(series) - 1)]}{random_digits(7)}"

    if telefone_type not in AREA_CODE_TYPES:
        raise ValueError(f"telefone: unknown type {telefone_type!r}")

    area = _area_code(ddd)
    if telefone_type == "mobile":
        return f"{area}9{random_digits(8)}"
    if telefone_type == "landline":
        return f"{area}{random_int(2, 5)}{random_digits(7)}"
    return f"{area}700{random_digits(6)}"


def _area_code(ddd: str | int | None) -> str:
    """The given area code, checked, or a random one in force."""
    if ddd is None:
        codes = all_ddds()
        return codes[random_int(0, len(codes) - 1)].ddd
    entry = ddd_info(ddd)
    if entry is None:
        raise ValidationError("telefone", ReasonCode.UNKNOWN_UF, str(ddd))
    return entry.ddd


def _is_non_geographic(value: str) -> bool:
    """True for 0 + one of the non-geographic series + 7 digits."""
    return re.fullmatch("0[0-9]{10}", value) is not None and value[1:4] in NON_GEOGRAPHIC


def _type_of(n: str) -> TelefoneType:
    """Kind of a valid number.

    A number with an area code never matches a non-geographic series at positions 2 to
    4: its user code starts with 2 to 9, and every series has a 0 in the middle.
    """
    if n in SHORT_CODES:
        return SHORT_CODES[n]
    if n[1:4] in NON_GEOGRAPHIC:
        return NON_GEOGRAPHIC[n[1:4]]
    if len(n) == 10:
        return "landline"
    return "satellite" if n.startswith("700", 2) else "mobile"


def _uf_of(normalized: str, telefone_type: TelefoneType) -> str | None:
    """The state of the area code of a valid number that has one, else None."""
    if telefone_type not in AREA_CODE_TYPES:
        return None
    entry = ddd_info(normalized[:2])
    # A valid number with an area code has one in force.
    assert entry is not None
    return entry.uf
