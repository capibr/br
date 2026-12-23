"""Consultas na tabela de Códigos Nacionais."""

from __future__ import annotations

import re
import string

from capibr.ddd._codes import CODES
from capibr.ddd._info import DddInfo

BY_CODE: dict[str | None, DddInfo] = {entry.ddd: entry for entry in CODES}
"""Todas as entradas, pelo código."""

AROUND = re.compile(r"[\t\n\v\f\r ()]")
"""O que pode cercar ou dividir um DDD digitado: espaço em branco ASCII e parênteses."""

DDD = re.compile("0?([0-9]{2})")
"""Dois dígitos, com o prefixo nacional 0 opcional na frente."""

WHITESPACE = re.compile(r"[\t\n\v\f\r ]")
"""Espaço em branco ASCII."""

ASCII_UPPER = str.maketrans(string.ascii_lowercase, string.ascii_uppercase)
"""Passa só a-z para maiúsculas, como o strtoupper() do PHP (o s longo não pode virar 'S')."""


def info(ddd: str | int) -> DddInfo | None:
    """A entrada do código, ou None quando ele não é um Código Nacional em vigor.

    ``ddd`` é um ``int`` (``11``) ou um texto (``'11'``, ``'(11)'``, ``'011'``).
    """
    return BY_CODE.get(_normalize(ddd))


def is_valid(ddd: str | int) -> bool:
    """Verdadeiro se ``ddd`` é Código Nacional em vigor (``'11'``, ``'(61)'``, ``'011'``)."""
    return info(ddd) is not None


def by_uf(uf: str) -> list[str]:
    """Os códigos usados num estado, em ordem crescente.

    Todo código com algum município do estado na tabela da Anatel (``by_uf('GO')`` inclui
    ``'61'``). A UF é lida em qualquer caixa, com espaço em branco ASCII permitido; um
    estado desconhecido dá ``[]``.
    """
    target = WHITESPACE.sub("", uf).translate(ASCII_UPPER) if isinstance(uf, str) else None
    return [entry.ddd for entry in CODES if target in entry.ufs]


def all() -> list[DddInfo]:  # noqa: A001 (o nome usado em toda linguagem da Capibr)
    """Todos os Códigos Nacionais em vigor, em ordem crescente do código."""
    return list(CODES)


def _normalize(ddd: object) -> str | None:
    """Lê um DDD como digitado.

    Um ``int``, ou um texto com espaço em branco ASCII e parênteses opcionais em volta
    (``' (11) '``) e o prefixo nacional ``0`` opcional na frente (``'011'``). Devolve os
    dois dígitos, ou None quando o valor não tem formato de DDD.
    """
    if not isinstance(ddd, (int, str)):
        return None
    match = DDD.fullmatch(AROUND.sub("", str(ddd)))
    return None if match is None else match[1]
