"""Os estados brasileiros e como o argumento de estado vira a sua UF."""

from __future__ import annotations

import re
import string
from enum import IntEnum
from typing import TypeAlias

TRIMMED = " \t\n\r\0\v"
"""O que o trim() do PHP remove: espaço, tab, LF, CR, NUL e tab vertical."""

_UPPER = str.maketrans(string.ascii_lowercase, string.ascii_uppercase)


class StateEnum(IntEnum):
    """Todos os estados brasileiros pelo código do IBGE.

    A sigla da UF é o nome do membro e o código do IBGE é o seu valor. :class:`Ie`
    aceita as duas formas e devolve a sigla em ``meta.uf``.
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
"""Um estado como :class:`Ie` o aceita: o código do IBGE (``35``, ``StateEnum.SP``, ``'35'``)
ou a sigla da UF em qualquer caixa (``'SP'``, ``'sp'``, ``' Sp '``)."""

_BY_CODE: dict[int, str] = {state.value: state.name for state in StateEnum}
_BY_DIGITS: dict[str, str] = {str(code): uf for code, uf in _BY_CODE.items()}


def resolve_uf(state: object) -> str | None:
    """Resolve o argumento de estado para a sigla da UF, ou ``None`` quando não é um estado.

    Um ``int`` (membro de :class:`StateEnum` incluído) é lido como código do IBGE. Uma
    ``str`` tem as pontas aparadas como no trim() do PHP; só dígitos ASCII é lida como
    código do IBGE (``'031'`` é MG), qualquer outra coisa como sigla de UF em qualquer
    caixa (só letras ASCII, como o strtoupper() do PHP). Qualquer outro valor não é
    estado.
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
