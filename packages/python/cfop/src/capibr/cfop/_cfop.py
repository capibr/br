"""Consulta, vigência, formatação e busca na Tabela de CFOP."""

from __future__ import annotations

import builtins
import datetime
import re
import string

from capibr.cfop._info import CfopInfo
from capibr.cfop._table import TABLE

_SHAPE = re.compile(r"[\t\n\v\f\r ]*([1235-7])\.?([0-9]{3})[\t\n\v\f\r ]*")
"""Um CFOP como pode ser digitado: o primeiro dígito, um ponto opcional e mais três dígitos
ASCII, com espaços em branco ASCII opcionais nas pontas (lido com ``fullmatch``)."""

_TERM = re.compile(r"[^\t\n\v\f\r ]+")
"""Um termo de busca: o que fica entre os espaços em branco ASCII."""

_ISO_DATE = re.compile(r"([0-9]{4})-([0-9]{2})-([0-9]{2})")
"""Uma data ``yyyy-mm-dd`` (lida com ``fullmatch``), só com dígitos ASCII."""

_COMBINING = re.compile("[\u0300-\u036f]")
"""As marcas combinantes (U+0300 a U+036F), que uma letra decomposta (NFD) traz à parte."""

_FOLD = str.maketrans(
    "ÁÀÂÃÄáàâãäÉÈÊËéèêëÍÌÎÏíìîïÓÒÔÕÖóòôõöÚÙÛÜúùûüÇçÑñ" + string.ascii_uppercase,
    "aaaaaaaaaaeeeeeeeeiiiiiiiioooooooooouuuuuuuuccnn" + string.ascii_lowercase,
)
"""Cada letra acentuada da lista vira a sua letra base, e cada maiúscula ASCII, minúscula."""


def _fold(text: str) -> str:
    """O texto como a busca o compara.

    Sem marcas combinantes, com as letras ASCII em minúsculas e cada letra acentuada da lista
    trocada pela sua letra base. Nada mais muda, então o resultado é o mesmo em toda linguagem.
    """
    return _COMBINING.sub("", text).translate(_FOLD)


_BY_CODE: dict[str | None, CfopInfo] = {entry.code: entry for entry in TABLE}
"""As entradas pelo código de quatro dígitos (``None``, o código sem forma, não acha nada)."""

_HAYSTACKS = tuple((entry, _fold(f"{entry.title}\n{entry.description}")) for entry in TABLE)
"""Cada entrada com o seu título e a sua descrição já dobrados para a busca, na ordem da tabela."""


def _normalize(code: object) -> str | None:
    """Lê um código digitado e devolve os quatro dígitos, ou ``None`` quando ele não tem a forma."""
    # Um bool é um int, mas str(True) não tem a forma de um CFOP: sai None do mesmo jeito.
    if not isinstance(code, (str, int)):
        return None
    match = _SHAPE.fullmatch(str(code))
    return None if match is None else match[1] + match[2]


def _reference_date(value: object) -> datetime.date:
    """Lê a data de referência: ``datetime.date``, texto ``yyyy-mm-dd`` ou ``None`` (hoje).

    Um ``datetime`` é lido com o seu próprio ano, mês e dia. Lança :class:`ValueError` para um
    texto fora do formato ou um dia que não existe no calendário, e :class:`TypeError` para
    outro tipo.
    """
    if value is None:
        return datetime.date.today()
    if isinstance(value, datetime.date):
        return datetime.date(value.year, value.month, value.day)
    if not isinstance(value, str):
        raise TypeError("Expected a yyyy-mm-dd string or a datetime.date.")
    match = _ISO_DATE.fullmatch(value)
    if match is None:
        raise ValueError(f'Expected a date as yyyy-mm-dd, got "{value}".')
    try:
        return datetime.date(int(match[1]), int(match[2]), int(match[3]))
    except ValueError:
        raise ValueError(f"{value} is not a calendar date.") from None


def _in_force(entry: CfopInfo, day: datetime.date) -> bool:
    """Verdadeiro quando a entrada está em vigor no dia, do início ao fim, os dois incluídos."""
    return entry.start_date <= day and (entry.end_date is None or day <= entry.end_date)


def find(code: str | int) -> CfopInfo | None:
    """A entrada do código na Tabela de CFOP, em vigor ou não.

    O código vem como ``int`` (``5102``) ou ``str`` (``"5102"``, ``"5.102"``, com espaços em
    branco ASCII opcionais nas pontas). Devolve ``None`` quando ele não está na tabela.
    """
    return _BY_CODE.get(_normalize(code))


def is_valid(code: str | int, date: datetime.date | str | None = None) -> bool:
    """Verdadeiro quando o código está na tabela e em vigor na data, os dois extremos incluídos.

    ``date`` é um ``datetime.date`` ou um texto ``yyyy-mm-dd``; hoje, no fuso local, quando
    falta. Lança :class:`ValueError` para uma data inválida e :class:`TypeError` para outro
    tipo, mesmo quando o código não está na tabela.
    """
    day = _reference_date(date)
    entry = find(code)
    return entry is not None and _in_force(entry, day)


def format(code: str | int) -> str | None:  # noqa: A001 (o nome usado em toda linguagem da Capibr)
    """O código com o ponto depois do primeiro dígito (``"5102"`` dá ``"5.102"``).

    Formata pela forma, esteja o código na tabela ou não; ``None`` quando o valor não tem a
    forma de um CFOP.
    """
    key = _normalize(code)
    return None if key is None else f"{key[0]}.{key[1:]}"


def search(text: str) -> list[CfopInfo]:
    """As entradas cujo título ou descrição contém todos os termos da busca.

    Os termos são separados por espaços em branco ASCII; a comparação ignora acentos e caixa
    (``"COMBUSTIVEIS armazenagem"`` acha ``"Entrada de combustíveis ou lubrificantes para
    armazenagem."``). O resultado vem em ordem crescente de código; uma busca sem termos dá
    ``[]``.
    """
    terms = _TERM.findall(_fold(text))
    if not terms:
        return []
    # O ``all`` deste módulo é o da tabela; o da busca é o embutido.
    return [
        entry for entry, haystack in _HAYSTACKS if builtins.all(term in haystack for term in terms)
    ]


def all() -> list[CfopInfo]:  # noqa: A001 (o nome usado em toda linguagem da Capibr)
    """Todas as entradas da Tabela de CFOP, em vigor ou não, em ordem crescente de código."""
    return list(TABLE)
