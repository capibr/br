"""Feriados nacionais e estaduais e os pontos facultativos federais."""

from __future__ import annotations

import datetime
import re
import string
from dataclasses import dataclass
from typing import Literal

from capibr.feriados._rules import RULES, Rule

HolidayType = Literal["national", "state", "optional"]
"""``national`` (feriado nacional), ``state`` (feriado estadual) ou ``optional``.

``optional`` é um ponto facultativo federal, que não é feriado.
"""

UFS: tuple[str, ...] = (
    *("AC", "AL", "AM", "AP", "BA", "CE", "DF", "ES", "GO", "MA", "MG", "MS", "MT", "PA"),
    *("PB", "PE", "PI", "PR", "RJ", "RN", "RO", "RR", "RS", "SC", "SE", "SP", "TO"),
)
"""Os 26 estados e o Distrito Federal, em ordem alfabética."""

MIN_YEAR = 1950
"""Primeiro ano com calendário completo pela Lei nº 662/1949, a base dos feriados nacionais."""

MAX_YEAR = 9999
"""Último ano que cabe numa data yyyy-mm-dd."""

TRIMMED = " \t\n\r\0\v"
"""O que o trim() do PHP remove: espaço, tab, LF, CR, NUL e tab vertical."""

ASCII_UPPER = str.maketrans(string.ascii_lowercase, string.ascii_uppercase)
"""Passa para maiúsculas só as letras ASCII de a a z."""

RANK: dict[str, int] = {"national": 0, "state": 1, "optional": 2}
"""Na mesma data, vence a entrada de menor posição: o feriado vence o ponto facultativo."""

ISO_DATE = re.compile("([0-9]{4})-([0-9]{2})-([0-9]{2})")
"""Uma data do calendário como ``yyyy-mm-dd``."""


@dataclass(frozen=True)
class Holiday:
    """Um feriado ou ponto facultativo numa data do calendário.

    Espelha a interface ``Holiday`` do TypeScript e a classe ``Holiday`` do PHP;
    :meth:`to_dict` dá as chaves e os valores (a data como ``yyyy-mm-dd``) das outras
    linguagens.
    """

    date: datetime.date
    """A data do calendário."""

    name: str
    """O nome do feriado."""

    type: HolidayType
    """``national``, ``state`` ou ``optional``."""

    uf: str | None
    """O estado de um feriado estadual; None nos nacionais."""

    law: str
    """A base legal, como a fonte oficial a nomeia."""

    def to_dict(self) -> dict[str, str | None]:
        """Os campos como dados simples, com a data em ``yyyy-mm-dd``, no formato do TypeScript."""
        return {
            "date": self.date.isoformat(),
            "name": self.name,
            "type": self.type,
            "uf": self.uf,
            "law": self.law,
        }


def holidays(year: int, *, uf: str | None = None) -> list[Holiday]:
    """Todos os feriados e pontos facultativos federais de ``year``, por data.

    Os nacionais, mais os estaduais de ``uf`` quando informada (a caixa e os espaços das
    pontas são ignorados). Uma entrada por data: quando duas regras caem no mesmo dia, o
    feriado nacional vence o estadual, que vence o ponto facultativo; entre dois do
    mesmo tipo, vence o que vem primeiro nas regras. Lança :class:`TypeError` para um
    ano que não é ``int`` ou uma UF que não é ``str``, e :class:`ValueError` para um ano
    fora de 1950 a 9999 ou uma UF desconhecida.
    """
    _assert_year(year)
    code = _normalize_uf(uf)
    easter_day = easter(year)
    found: list[tuple[datetime.date, int, Holiday]] = []
    for rule in RULES:
        if year < rule.since or (rule.uf is not None and rule.uf != code):
            continue
        day = _rule_day(rule, year, easter_day)
        found.append((day, RANK[rule.type], Holiday(day, rule.name, rule.type, rule.uf, rule.law)))
    # O sort() é estável, então entradas iguais mantêm a ordem das regras.
    found.sort(key=lambda entry: (entry[0], entry[1]))
    result: list[Holiday] = []
    for day, _rank, holiday in found:
        if not result or result[-1].date != day:
            result.append(holiday)
    return result


def is_holiday(date: datetime.date | str, *, uf: str | None = None, optional: bool = False) -> bool:
    """Verdadeiro quando ``date`` é feriado nacional ou feriado estadual de ``uf``.

    ``date`` é um ``datetime.date`` (um ``datetime`` vale pela sua data) ou um texto
    ``yyyy-mm-dd``. Os pontos facultativos só contam com ``optional``.
    """
    day = _parse_date(date)
    return any(
        holiday.date == day and _counts(holiday, optional=optional)
        for holiday in holidays(day.year, uf=uf)
    )


def next_holiday(
    date: datetime.date | str, *, uf: str | None = None, optional: bool = False
) -> Holiday:
    """O primeiro feriado depois de ``date`` (a própria data não entra).

    As mesmas regras de :func:`is_holiday`. Lança :class:`ValueError` quando não há
    nenhum até o ano 9999.
    """
    day = _parse_date(date)
    for year in range(day.year, MAX_YEAR + 1):
        for holiday in holidays(year, uf=uf):
            if holiday.date > day and _counts(holiday, optional=optional):
                return holiday
    raise ValueError(f"No holiday after {day.isoformat()} up to the year {MAX_YEAR}.")


def easter(year: int) -> datetime.date:
    """O domingo de Páscoa de ``year`` (1950 a 9999) no calendário gregoriano.

    O "algoritmo gregoriano anônimo" de Jean Meeus, Astronomical Algorithms, 2ª ed.,
    capítulo 8, com os dois passos f = (b + 8) / 25 e g = (b - f + 1) / 3 juntados no
    equivalente g = (8b + 13) / 25.
    """
    _assert_year(year)
    a = year % 19
    b = year // 100
    c = year % 100
    d = b // 4
    e = b % 4
    g = (8 * b + 13) // 25
    h = (15 + 19 * a + b - d - g) % 30
    i = c // 4
    k = c % 4
    weekday = (32 + 2 * e + 2 * i - h - k) % 7
    m = (a + 11 * h + 22 * weekday) // 451
    n = h + weekday - 7 * m + 114
    return datetime.date(year, n // 31, n % 31 + 1)


def _counts(holiday: Holiday, *, optional: bool) -> bool:
    """Se ``holiday`` conta: o ponto facultativo só quando ``optional`` é verdadeiro."""
    return holiday.type != "optional" or optional


def _rule_day(rule: Rule, year: int, easter_day: datetime.date) -> datetime.date:
    """A data de ``rule`` em ``year``."""
    if rule.easter is None:
        return datetime.date(year, rule.month, rule.day)
    return easter_day + datetime.timedelta(days=rule.easter)


def _assert_year(year: int) -> None:
    """Lança exceção a menos que ``year`` seja um ``int`` de 1950 a 9999."""
    if not isinstance(year, int) or isinstance(year, bool):
        raise TypeError("The year must be an integer.")
    if year < MIN_YEAR or year > MAX_YEAR:
        raise ValueError(f"The year must be between {MIN_YEAR} and {MAX_YEAR}, got {year}.")


def _parse_date(value: datetime.date | str) -> datetime.date:
    """Lê uma data do calendário de um texto ``yyyy-mm-dd`` ou de um ``datetime.date``.

    Um ``datetime`` é lido com o seu próprio ano, mês e dia, seja qual for o fuso.
    """
    if isinstance(value, datetime.date):
        day = datetime.date(value.year, value.month, value.day)
    elif isinstance(value, str):
        match = ISO_DATE.fullmatch(value)
        if match is None:
            raise ValueError(f"Expected a date as yyyy-mm-dd, got {value!r}.")
        try:
            day = datetime.date(int(match[1]), int(match[2]), int(match[3]))
        except ValueError:
            raise ValueError(f"{value} is not a calendar date.") from None
    else:
        raise TypeError("Expected a yyyy-mm-dd string or a datetime.date.")
    _assert_year(day.year)
    return day


def _normalize_uf(value: str | None) -> str | None:
    """Lê a sigla de um estado.

    Os espaços das pontas (os caracteres que o trim() do PHP remove) e a caixa das
    letras ASCII são ignorados, para que toda linguagem aceite a mesma entrada. None
    quer dizer nenhum estado.
    """
    if value is None:
        return None
    if not isinstance(value, str):
        raise TypeError("The UF must be a string.")
    code = value.strip(TRIMMED).translate(ASCII_UPPER)
    if code not in UFS:
        raise ValueError(f"Unknown UF {value!r}.")
    return code
