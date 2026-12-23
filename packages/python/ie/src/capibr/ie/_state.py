"""The Brazilian states and how a state argument resolves to its UF."""

from __future__ import annotations

import re
import string
from enum import IntEnum
from typing import TypeAlias

TRIMMED = " \t\n\r\0\v"
"""What PHP's trim() removes: space, tab, line feed, carriage return, NUL and vertical tab."""

_UPPER = str.maketrans(string.ascii_lowercase, string.ascii_uppercase)


class StateEnum(IntEnum):
    """Every Brazilian state by its IBGE code.

    The UF abbreviation is the member name and the IBGE code its value. :class:`Ie`
    takes either form and echoes the abbreviation back as ``meta.uf``.
    """

    RO = 11
    AC = 12
    AM = 13
    RR = 14
    PA = 15
    AP = 16
    TO = 17
    MA = 21
    PI = 22
    CE = 23
    RN = 24
    PB = 25
    PE = 26
    AL = 27
    SE = 28
    BA = 29
    MG = 31
    ES = 32
    RJ = 33
    SP = 35
    PR = 41
    SC = 42
    RS = 43
    MS = 50
    MT = 51
    GO = 52
    DF = 53


StateInput: TypeAlias = StateEnum | int | str
"""A state as :class:`Ie` takes it: the IBGE code (``35``, ``StateEnum.SP``, ``'35'``) or
the UF abbreviation in any case (``'SP'``, ``'sp'``, ``' Sp '``)."""

_BY_CODE: dict[int, str] = {state.value: state.name for state in StateEnum}
_BY_DIGITS: dict[str, str] = {str(code): uf for code, uf in _BY_CODE.items()}


def resolve_uf(state: object) -> str | None:
    """Resolves a state argument to its UF abbreviation, or ``None`` when it names no state.

    An ``int`` (a :class:`StateEnum` member included) is read as the IBGE code. A
    ``str`` is trimmed as PHP's trim() does; a string of ASCII digits is read as the
    IBGE code (``'031'`` is MG), anything else as a UF abbreviation in any case
    (ASCII letters only, as PHP's strtoupper()). Any other value names no state.
    """
    if isinstance(state, str):
        value = state.strip(TRIMMED)
        if re.fullmatch("[0-9]+", value):
            return _BY_DIGITS.get(re.sub("^0+", "", value))
        member = StateEnum.__members__.get(value.translate(_UPPER))
        return None if member is None else member.name
    if isinstance(state, int):
        return _BY_CODE.get(state)
    return None
