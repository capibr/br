"""Consultas nas tabelas de UFs e municípios da Divisão Territorial Brasileira."""

from __future__ import annotations

import re
from typing import cast

from capibr.core import normalize_uf
from capibr.ibge._data import IMMEDIATE_REGIONS, INTERMEDIATE_REGIONS, MUNICIPALITIES, STATES
from capibr.ibge._records import Municipality, Region, StateInfo

TRIMMED = " \t\n\r\0\x0b"
"""O que o trim() do PHP tira das pontas: espaço, tabulação, LF, CR, NUL e tabulação vertical."""

CODE = re.compile("[0-9]{7}")
"""Um código de município: sete dígitos ASCII."""

COMBINING_MARK = re.compile("[\u0300-\u036f]")
"""Os sinais diacríticos combinantes (U+0300 a U+036F), que a busca descarta."""

PLAIN = str.maketrans(
    "ÀÁÂÃÄÅàáâãäåÇçÈÉÊËèéêëÌÍÎÏìíîïÑñÒÓÔÕÖòóôõöÙÚÛÜùúûüÝýÿABCDEFGHIJKLMNOPQRSTUVWXYZ",
    "AAAAAAaaaaaaCcEEEEeeeeIIIIiiiiNnOOOOOoooooUUUUuuuuYyy".lower() + "abcdefghijklmnopqrstuvwxyz",
)
"""Cada letra acentuada vira a letra sem acento, e cada letra ASCII vira minúscula."""

SEPARATOR = re.compile("[^a-z0-9]+")
"""Um trecho de caracteres que não são letra ASCII minúscula nem dígito."""

STATE_LIST: tuple[StateInfo, ...] = tuple(
    StateInfo(code, uf, name, cast(Region, region)) for code, uf, name, region in STATES
)
"""As UFs, em ordem de código."""

STATE_BY_CODE: dict[int, StateInfo] = {state.code: state for state in STATE_LIST}
"""As UFs, pelo código."""

INTERMEDIATE_NAME: dict[int, str] = dict(INTERMEDIATE_REGIONS)
"""O nome de cada região geográfica intermediária, pelo código."""

IMMEDIATE: dict[int, tuple[str, int]] = {
    code: (name, intermediate) for code, name, intermediate in IMMEDIATE_REGIONS
}
"""O nome e a intermediária de cada região geográfica imediata, pelo código."""

MUNICIPALITY_LIST: tuple[Municipality, ...] = tuple(
    Municipality(
        code,
        name,
        STATE_BY_CODE[code // 100000].uf,
        IMMEDIATE[immediate][1],
        INTERMEDIATE_NAME[IMMEDIATE[immediate][1]],
        immediate,
        IMMEDIATE[immediate][0],
    )
    for code, name, immediate in MUNICIPALITIES
)
"""Os municípios, em ordem de código."""

MUNICIPALITY_BY_CODE: dict[int, Municipality] = {m.code: m for m in MUNICIPALITY_LIST}
"""Os municípios, pelo código."""


def _text(value: object) -> str | None:
    """Lê um código ou uma sigla como digitado.

    Um ``int`` vira a sua forma decimal e um texto perde só o que o trim() do PHP tira das
    pontas; qualquer outro valor dá None.
    """
    if isinstance(value, int):
        return str(value)
    return value.strip(TRIMMED) if isinstance(value, str) else None


def _state(code_or_uf: object) -> StateInfo | None:
    """A UF dada pelo código IBGE (``51``, ``'51'``) ou pela sigla (``'MT'``, ``' mt '``)."""
    value = _text(code_or_uf)
    if value is None:
        return None
    uf = normalize_uf(value)
    for state in STATE_LIST:
        if state.uf == uf or str(state.code) == value:
            return state
    return None


def _digits(code: object) -> str | None:
    """Os sete dígitos ASCII de um código de município, ou None sem essa forma."""
    value = _text(code)
    return value if value is not None and CODE.fullmatch(value) else None


def _check_digit(digits: str) -> int:
    """O dígito verificador de um código de município, pela regra do IBGE.

    Os seis primeiros dígitos recebem os pesos 1, 2, 1, 2, 1, 2; de um produto de dois dígitos
    somam-se os dígitos; o verificador é o que falta para a soma chegar à dezena seguinte (0
    quando ela já é uma dezena).
    """
    total = 0
    for index in range(6):
        product = int(digits[index]) * (1 if index % 2 == 0 else 2)
        total += product - 9 if product > 9 else product
    return (10 - total % 10) % 10


def _fold(value: str) -> str:
    """Prepara um nome para a busca.

    Tira os sinais diacríticos combinantes, troca as letras acentuadas pela letra sem acento,
    põe em minúscula só as letras ASCII e junta cada trecho de caracteres que não são letra
    ASCII nem dígito num espaço, sem espaço nas pontas (``"Alta Floresta D'Oeste"`` vira
    ``'alta floresta d oeste'``).
    """
    return SEPARATOR.sub(" ", COMBINING_MARK.sub("", value).translate(PLAIN)).strip()


SEARCHABLE: tuple[tuple[Municipality, str], ...] = tuple(
    (m, _fold(m.name)) for m in MUNICIPALITY_LIST
)
"""Cada município com o nome como a busca o compara, em ordem de código."""


def find_state(code_or_uf: str | int) -> StateInfo | None:
    """A UF dada pelo código IBGE ou pela sigla, ou None quando não é uma das 27.

    ``code_or_uf`` é o código (``51`` ou ``'51'``) ou a sigla, lida por
    :func:`capibr.core.normalize_uf` (``'MT'``, ``' mt '``; ``'M T'`` não é UF). Só o que o
    trim() do PHP tira sai das pontas.
    """
    return _state(code_or_uf)


def states() -> list[StateInfo]:
    """As 27 UFs, em ordem de código IBGE."""
    return list(STATE_LIST)


def find_municipality(code: str | int) -> Municipality | None:
    """O município do código IBGE de sete dígitos, ou None quando o código não está na tabela.

    ``code`` é um ``int`` (``5103403``) ou um texto (``'5103403'``); só o que o trim() do PHP
    tira sai das pontas.
    """
    digits = _digits(code)
    return None if digits is None else MUNICIPALITY_BY_CODE.get(int(digits))


def municipalities(code_or_uf: str | int | None = None) -> list[Municipality]:
    """Os municípios em ordem de código IBGE: todos, ou só os de uma UF.

    ``code_or_uf`` é a UF, como em :func:`find_state`; com None, todos os municípios. Uma UF
    desconhecida dá ``[]``.
    """
    if code_or_uf is None:
        return list(MUNICIPALITY_LIST)
    state = _state(code_or_uf)
    if state is None:
        return []
    return [m for m in MUNICIPALITY_LIST if m.code // 100000 == state.code]


def search_municipalities(name: str, code_or_uf: str | int | None = None) -> list[Municipality]:
    """Os municípios cujo nome contém ``name``, sem diferença de acento, caixa ou pontuação.

    ``'sao paulo'`` acha São Paulo e ``'d oeste'`` acha Alta Floresta D'Oeste. Primeiro o nome
    igual, depois os que começam pelo texto, depois os que o contêm; em cada grupo, em ordem
    de código. Um texto sem letra nem dígito dá ``[]``. ``code_or_uf`` limita a busca a uma UF,
    como em :func:`find_state`; uma UF desconhecida dá ``[]``, e None quer dizer todas.
    """
    state: int | None = None
    if code_or_uf is not None:
        found = _state(code_or_uf)
        if found is None:
            return []
        state = found.code
    # Um nome que não é texto não acha nada, como um texto sem letra nem dígito.
    query = _fold(name) if isinstance(name, str) else None
    if not query:
        return []
    groups: tuple[list[Municipality], ...] = ([], [], [])
    for municipality, folded in SEARCHABLE:
        at = folded.find(query)
        if at < 0 or (state is not None and municipality.code // 100000 != state):
            continue
        groups[0 if folded == query else 1 if at == 0 else 2].append(municipality)
    return [*groups[0], *groups[1], *groups[2]]


def is_valid_municipality_code(code: str | int) -> bool:
    """Verdadeiro quando ``code`` é um código de município válido.

    Sete dígitos, os dois primeiros de uma das 27 UFs e o sétimo igual ao dígito verificador
    da regra do IBGE; ou um código da tabela, que inclui os nove que o IBGE publicou com um
    dígito fora da regra (como 2201919, Bom Princípio do Piauí). Um código válido pode ainda
    não estar na tabela: use :func:`find_municipality` para saber se o município existe.
    """
    digits = _digits(code)
    if digits is None:
        return False
    if int(digits) in MUNICIPALITY_BY_CODE:
        return True
    return int(digits[:2]) in STATE_BY_CODE and _check_digit(digits) == int(digits[6])
