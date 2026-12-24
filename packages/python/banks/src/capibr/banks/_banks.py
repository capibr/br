"""Consultas na lista de participantes do STR."""

from __future__ import annotations

import re

from capibr.banks._bank import Bank
from capibr.banks._table import BANKS

BY_CODE: dict[str | None, Bank] = {bank.code: bank for bank in BANKS if bank.code is not None}
"""Os participantes com código de três dígitos, pelo código."""

BY_ISPB: dict[str | None, Bank] = {bank.ispb: bank for bank in BANKS}
"""Todos os participantes, pelo ISPB."""

WHITESPACE = re.compile(r"[\t\n\v\f\r ]")
"""O espaço em branco ASCII, que sai de qualquer posição de um código ou ISPB digitado."""

CODE = re.compile("[0-9]{1,3}")
"""Um código: de 1 a 3 dígitos ASCII, completados com zeros à esquerda."""

ISPB = re.compile("[0-9]{1,8}")
"""Um ISPB: de 1 a 8 dígitos ASCII, completados com zeros à esquerda."""


def find_by_code(code: str | int) -> Bank | None:
    """O participante com o código de três dígitos, ou None.

    ``code`` é um ``int`` (``1``) ou um texto (``'001'``, ``' 341 '``). Dá None quando o valor
    não tem forma de código ou nenhum participante o tem. Um participante sem código (Selic,
    CIP, B3) só é achado pelo ISPB.
    """
    return BY_CODE.get(_normalize(code, CODE, 3))


def find_by_ispb(ispb: str | int) -> Bank | None:
    """O participante com o ISPB, ou None.

    ``ispb`` é um ``int`` (``60701190``) ou um texto de até 8 dígitos (``'00000000'``). Dá
    None quando o valor não tem forma de ISPB ou nenhum participante o tem.
    """
    return BY_ISPB.get(_normalize(ispb, ISPB, 8))


def all() -> list[Bank]:  # noqa: A001 (o nome usado em toda linguagem da Capibr)
    """Todos os participantes da lista, em ordem crescente de ISPB."""
    return list(BANKS)


def _normalize(value: object, pattern: re.Pattern[str], length: int) -> str | None:
    """Lê um código ou ISPB como digitado.

    Um ``int``, ou um texto de dígitos ASCII com espaço em branco ASCII em qualquer posição
    (``' 1 '``, ``'0 0 1'``). Devolve o valor completado com zeros à esquerda até ``length``
    dígitos, ou None quando ele não casa com ``pattern`` (um ``bool`` nunca casa).
    """
    if not isinstance(value, (int, str)):
        return None
    match = pattern.fullmatch(WHITESPACE.sub("", str(value)))
    return None if match is None else match[0].zfill(length)
