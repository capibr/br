"""Lookups in the table of Códigos Nacionais."""

from __future__ import annotations

import re
import string

from capibr.ddd._codes import CODES
from capibr.ddd._info import DddInfo

BY_CODE: dict[str | None, DddInfo] = {entry.ddd: entry for entry in CODES}
"""Every entry, by its code."""

AROUND = re.compile(r"[\t\n\v\f\r ()]")
"""What may surround or split a DDD as typed: ASCII whitespace and parentheses."""

DDD = re.compile("0?([0-9]{2})")
"""Two digits, with an optional leading national prefix 0."""

WHITESPACE = re.compile(r"[\t\n\v\f\r ]")
"""ASCII whitespace."""

ASCII_UPPER = str.maketrans(string.ascii_lowercase, string.ascii_uppercase)
"""Uppercases a to z only, as PHP's strtoupper() does (the long s must not turn into 'S')."""


def info(ddd: str | int) -> DddInfo | None:
    """The code's entry, or None when it is not a Código Nacional in force.

    ``ddd`` is an ``int`` (``11``) or a string (``'11'``, ``'(11)'``, ``'011'``).
    """
    return BY_CODE.get(_normalize(ddd))


def is_valid(ddd: str | int) -> bool:
    """True when ``ddd`` is a Código Nacional in force (``'11'``, ``'(61)'``, ``'011'``, ``11``)."""
    return info(ddd) is not None


def by_uf(uf: str) -> list[str]:
    """The codes used in a state, in ascending order.

    Every code with a municipality of the state in Anatel's table (``by_uf('GO')``
    includes ``'61'``). The UF is read in any case, ASCII whitespace allowed; an unknown
    state gives ``[]``.
    """
    target = WHITESPACE.sub("", uf).translate(ASCII_UPPER) if isinstance(uf, str) else None
    return [entry.ddd for entry in CODES if target in entry.ufs]


def all() -> list[DddInfo]:  # noqa: A001 (the name every Capibr language uses)
    """Every Código Nacional in force, in ascending order of the code."""
    return list(CODES)


def _normalize(ddd: object) -> str | None:
    """Reads a DDD as typed.

    An ``int``, or a string with optional ASCII whitespace and parentheses around it
    (``' (11) '``) and an optional leading national prefix ``0`` (``'011'``). Returns the
    two digits, or None when the value is not shaped like a DDD.
    """
    if not isinstance(ddd, (int, str)):
        return None
    match = DDD.fullmatch(AROUND.sub("", str(ddd)))
    return None if match is None else match[1]
