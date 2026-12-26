"""A consulta à Tabela NCM embutida."""

from __future__ import annotations

import datetime
import re

from capibr.ncm._data import HISTORY_START, LEAVES, PERIODS, ROWS, ancestors, fold, in_periods
from capibr.ncm._info import NcmInfo, NcmItem

_DIGITS = re.compile(r"(?:[0-9]{2}|[0-9]{4,8})")
"""Um código só em dígitos: 2 (capítulo) ou de 4 a 8 dígitos (posição a subitem)."""

_SPACE = re.compile(r"[\t\n\v\f\r ]")
"""Os espaços em branco ASCII que separam as palavras da busca."""

_ISO_DATE = re.compile(r"([0-9]{4})-([0-9]{2})-([0-9]{2})")

_TRIM = " \t\n\r\0\v"
"""Os caracteres que o trim() do PHP tira das pontas."""


def _mask(digits: str) -> str:
    """O código com os pontos da tabela: ``0101``, ``0101.2``, ``0101.21``, ``0101.21.00``."""
    if len(digits) <= 4:
        return digits
    heading = f"{digits[:4]}.{digits[4:6]}"
    return heading if len(digits) <= 6 else f"{heading}.{digits[6:]}"


def _normalize(value: object) -> str:
    """Lê um código como foi digitado.

    Só dígitos (``'01012100'``) ou com os pontos da tabela (``'0101.21.00'``), com os
    caracteres do trim() do PHP nas pontas. Devolve os dígitos, ou ``''`` quando o valor não
    tem a forma de um código da NCM (``''`` não é código da tabela).
    """
    if not isinstance(value, str):
        return ""
    text = value.strip(_TRIM)
    digits = text.replace(".", "")
    if _DIGITS.fullmatch(digits) is None:
        return ""
    return digits if text in (digits, _mask(digits)) else ""


def _words(text: object) -> list[str]:
    """As palavras da busca, separadas por espaços em branco ASCII; ``[]`` fora de uma string."""
    if not isinstance(text, str):
        return []
    return [word for word in _SPACE.split(fold(text)) if word != ""]


def _item(code: str) -> NcmItem:
    return NcmItem(code, _mask(code), ROWS[code][0])


def _info(code: str) -> NcmInfo:
    description, start_date = ROWS[code]
    return NcmInfo(
        code,
        _mask(code),
        description,
        datetime.date.fromisoformat(start_date),
        tuple(_item(up) for up in ancestors(code)),
    )


def _parse_date(value: datetime.date | str) -> str:
    """Lê uma data e a devolve como ``yyyy-mm-dd``.

    Um ``datetime`` é lido com o seu próprio ano, mês e dia, seja qual for o fuso. Uma data
    antes de 2022-04-01, o início do histórico embutido, lança ``ValueError``.
    """
    if isinstance(value, datetime.date):
        text = datetime.date(value.year, value.month, value.day).isoformat()
    elif isinstance(value, str):
        text = value
    else:
        raise TypeError("Expected a yyyy-mm-dd string or a datetime.date.")
    match = _ISO_DATE.fullmatch(text)
    if match is None:
        raise ValueError(f"Expected a date as yyyy-mm-dd, got {text!r}.")
    if text < HISTORY_START:
        raise ValueError(f"The history starts on {HISTORY_START}, got {text}.")
    try:
        datetime.date(int(match[1]), int(match[2]), int(match[3]))
    except ValueError:
        raise ValueError(f"{text} is not a calendar date.") from None
    return text


def is_valid(code: str) -> bool:
    """``True`` quando ``code`` é um código de oito dígitos (subitem) da tabela vigente.

    É o código que vai na nota fiscal. Aceita só dígitos (``'01012100'``) ou os pontos da
    tabela (``'0101.21.00'``).
    """
    digits = _normalize(code)
    return len(digits) == 8 and digits in ROWS


def find(code: str) -> NcmInfo | None:
    """O item da tabela vigente, de qualquer nível, ou ``None`` quando o código não está nela.

    Capítulo, posição, subposição, item ou subitem, com a descrição, o início da vigência e
    os itens acima dele. ``code`` vai só em dígitos (``'01012100'``, ``'0101'``) ou com os
    pontos da tabela (``'0101.21.00'``, ``'0101.2'``).
    """
    digits = _normalize(code)
    return _info(digits) if digits in ROWS else None


def format(code: str) -> str | None:  # noqa: A001 (o nome usado em toda linguagem da Capibr)
    """O código com os pontos da tabela (``'0101.21.00'``, ``'0101.2'``).

    ``None`` quando o valor não tem a forma de um código da NCM. Não consulta a tabela:
    formata também um código que não existe.
    """
    digits = _normalize(code)
    return None if digits == "" else _mask(digits)


def chapter(code: str) -> NcmItem | None:
    """O capítulo (os dois primeiros dígitos) de um código com a forma de um código da NCM.

    ``None`` quando a forma não é de código ou o capítulo não está na tabela (como ``77``).
    Não confere se o código inteiro existe.
    """
    digits = _normalize(code)[:2]
    return _item(digits) if digits in ROWS else None


def search(text: str, limit: int = 20) -> list[NcmInfo]:
    """Os códigos de oito dígitos que têm todas as palavras de ``text``, em ordem de código.

    A busca lê a descrição do código somada às dos itens acima dele, menos a do capítulo, e
    devolve até ``limit`` códigos (um inteiro positivo; ``ValueError`` se não for). A
    comparação ignora a caixa e os acentos; as palavras são separadas por espaços em branco
    ASCII. Um texto sem palavras dá ``[]``.
    """
    if not isinstance(limit, int) or limit < 1:
        raise ValueError(f"The limit must be a positive integer, got {limit}.")
    words = _words(text)
    found: list[NcmInfo] = []
    if not words:
        return found
    for code, haystack in LEAVES.items():
        if all(word in haystack for word in words):
            found.append(_info(code))
            if len(found) == limit:
                break
    return found


def is_valid_on(code: str, date: datetime.date | str) -> bool:
    """``True`` quando ``code`` era um código de oito dígitos em vigor na data.

    Lê a tabela vigente (a partir do início da vigência de cada código) e o histórico, que
    começa em 2022-04-01. ``date`` é um ``datetime.date`` ou uma string ``yyyy-mm-dd``; uma
    data antes de 2022-04-01 lança ``ValueError``, porque o histórico embutido não a cobre.
    """
    day = _parse_date(date)
    digits = _normalize(code)
    if len(digits) != 8:
        return False
    row = ROWS.get(digits)
    if row is not None and row[1] <= day:
        return True
    return in_periods(PERIODS.get(digits, []), day)
