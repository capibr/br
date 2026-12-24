"""Dias úteis: de segunda a sexta, fora os feriados de ``capibr.holidays``."""

from __future__ import annotations

import datetime
import itertools
import math
import re

from capibr.holidays import holidays

MIN_YEAR = 1950
"""Primeiro ano que ``capibr.holidays`` conhece."""

MAX_YEAR = 9999
"""Último ano que ``capibr.holidays`` conhece."""

ISO_DATE = re.compile("([0-9]{4})-([0-9]{2})-([0-9]{2})")
"""Uma data do calendário como ``yyyy-mm-dd``."""


def is_business_day(
    date: datetime.date | str, *, uf: str | None = None, optional: bool = False
) -> bool:
    """Verdadeiro quando ``date`` é dia útil.

    De segunda a sexta, sem ser feriado nacional, feriado estadual de ``uf`` nem, com
    ``optional``, ponto facultativo federal. ``date`` é um ``datetime.date`` (um
    ``datetime`` vale pela sua data) ou um texto ``yyyy-mm-dd``.
    """
    return _Calendar(uf=uf, optional=optional).is_open(_parse_date(date))


def add_business_days(
    date: datetime.date | str, amount: int, *, uf: str | None = None, optional: bool = False
) -> datetime.date:
    """A data ``amount`` dias úteis depois de ``date`` (antes, quando ``amount`` é negativo).

    A própria ``date`` nunca conta, então ``amount`` 0 devolve ``date`` intacta. Lança
    :class:`TypeError` quando ``amount`` não é ``int``, e :class:`ValueError` quando a
    contagem sai dos anos de 1950 a 9999.
    """
    if not isinstance(amount, int) or isinstance(amount, bool):
        raise TypeError("The amount of business days must be an integer.")
    day = _parse_date(date)
    if amount == 0:
        return day
    step = datetime.timedelta(days=math.copysign(1, amount))
    walk = (_shift(day, i * step) for i in itertools.count(1))
    calendar = _Calendar(uf=uf, optional=optional)
    open_days = (other for other in walk if calendar.is_open(other))
    return next(itertools.islice(open_days, abs(amount) - 1, None))


def business_days_between(
    start: datetime.date | str,
    end: datetime.date | str,
    *,
    uf: str | None = None,
    optional: bool = False,
) -> int:
    """Os dias úteis de ``start`` até ``end``.

    Anda de ``start`` em direção a ``end`` e conta os dias úteis por onde passa, sem
    contar ``start`` e contando ``end``. A contagem é negativa quando ``end`` vem antes
    de ``start``. Assim, ``business_days_between(d, add_business_days(d, n))`` é ``n``
    para qualquer ``n``.
    """
    first = _parse_date(start)
    delta = (_parse_date(end) - first).days
    step = datetime.timedelta(days=math.copysign(1, delta))
    calendar = _Calendar(uf=uf, optional=optional)
    count = 0
    for i in range(1, abs(delta) + 1):
        if calendar.is_open(first + i * step):
            count += step.days
    return count


def next_business_day(
    date: datetime.date | str, *, uf: str | None = None, optional: bool = False
) -> datetime.date:
    """O primeiro dia útil depois de ``date`` (a própria data não entra)."""
    return add_business_days(date, 1, uf=uf, optional=optional)


class _Calendar:
    """Diz se um dia é útil sob ``uf`` e ``optional``.

    Os dias fechados de cada ano saem de uma só chamada a ``holidays()`` por ano, guardada
    enquanto o objeto vive (uma chamada de :func:`add_business_days` ou
    :func:`business_days_between`), para que intervalos de milhares de anos não recalculem
    as regras de feriado a cada dia. Fora dos anos de 1950 a 9999, ``holidays()`` lança o
    erro, como antes.
    """

    def __init__(self, *, uf: str | None, optional: bool) -> None:
        """Guarda as opções; nenhum ano é calculado antes de ser pedido."""
        self._uf = uf
        self._optional = optional
        self._closed: dict[int, frozenset[datetime.date]] = {}

    def is_open(self, day: datetime.date) -> bool:
        """De segunda a sexta e sem ser feriado."""
        if day.weekday() >= 5:  # sábado (5) e domingo (6)
            return False
        if day.year not in self._closed:
            self._closed[day.year] = frozenset(
                holiday.date
                for holiday in holidays(day.year, uf=self._uf)
                if self._optional or holiday.type != "optional"
            )
        return day not in self._closed[day.year]


def _shift(day: datetime.date, offset: datetime.timedelta) -> datetime.date:
    """``day`` deslocado de ``offset``; depois de 9999-12-31 sai dos anos que o feriados conhece."""
    try:
        return day + offset
    except OverflowError:
        raise ValueError(
            f"The year must be between {MIN_YEAR} and {MAX_YEAR}, got {MAX_YEAR + 1}."
        ) from None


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
    if day.year < MIN_YEAR or day.year > MAX_YEAR:
        raise ValueError(f"The year must be between {MIN_YEAR} and {MAX_YEAR}, got {day.year}.")
    return day
