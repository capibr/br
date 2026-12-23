"""National and state holidays and the federal optional days off."""

from __future__ import annotations

import datetime
import re
import string
from dataclasses import dataclass
from typing import Literal

from capibr.feriados._rules import RULES, Rule

HolidayType = Literal["national", "state", "optional"]
"""``national`` (feriado nacional), ``state`` (feriado estadual) or ``optional``.

``optional`` is a federal optional day off (ponto facultativo), which is not a holiday.
"""

UFS: tuple[str, ...] = (
    *("AC", "AL", "AM", "AP", "BA", "CE", "DF", "ES", "GO", "MA", "MG", "MS", "MT", "PA"),
    *("PB", "PE", "PI", "PR", "RJ", "RN", "RO", "RR", "RS", "SC", "SE", "SP", "TO"),
)
"""The 26 states and the Federal District, in alphabetical order."""

MIN_YEAR = 1950
"""First year with a full calendar under Lei nº 662/1949, the base of the national holidays."""

MAX_YEAR = 9999
"""Last year a yyyy-mm-dd date can hold."""

TRIMMED = " \t\n\r\0\v"
"""What PHP's trim() removes: space, tab, line feed, carriage return, NUL and vertical tab."""

ASCII_UPPER = str.maketrans(string.ascii_lowercase, string.ascii_uppercase)
"""Uppercases the ASCII letters a to z only."""

RANK: dict[str, int] = {"national": 0, "state": 1, "optional": 2}
"""When two entries fall on the same date, the lower rank wins: a holiday beats a day off."""

ISO_DATE = re.compile("([0-9]{4})-([0-9]{2})-([0-9]{2})")
"""A calendar date as ``yyyy-mm-dd``."""


@dataclass(frozen=True)
class Holiday:
    """A holiday or optional day off on one calendar date.

    Mirrors the TypeScript ``Holiday`` interface and the PHP ``Holiday`` class;
    :meth:`to_dict` gives the keys and values (the date as ``yyyy-mm-dd``) the other
    languages use.
    """

    date: datetime.date
    """The calendar date."""

    name: str
    """The name of the holiday."""

    type: HolidayType
    """``national``, ``state`` or ``optional``."""

    uf: str | None
    """The state of a state holiday; None for the national ones."""

    law: str
    """The legal basis, as the official source names it."""

    def to_dict(self) -> dict[str, str | None]:
        """The fields as plain data, with the date as ``yyyy-mm-dd``, shaped like TypeScript's."""
        return {
            "date": self.date.isoformat(),
            "name": self.name,
            "type": self.type,
            "uf": self.uf,
            "law": self.law,
        }


def holidays(year: int, *, uf: str | None = None) -> list[Holiday]:
    """Every holiday and federal optional day off (ponto facultativo) of ``year``, by date.

    The national ones, plus the state ones of ``uf`` when given (case and surrounding
    spaces are ignored). One entry per date: when two rules fall on the same day, a
    national holiday beats a state one, which beats an optional day off; between two of
    the same type, the one listed first in the rules wins. Raises :class:`TypeError` for
    a year that is not an ``int`` or a UF that is not a ``str``, and :class:`ValueError`
    for a year out of 1950 to 9999 or an unknown UF.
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
    # sort() is stable, so equal entries keep the order of the rules.
    found.sort(key=lambda entry: (entry[0], entry[1]))
    result: list[Holiday] = []
    for day, _rank, holiday in found:
        if not result or result[-1].date != day:
            result.append(holiday)
    return result


def is_holiday(date: datetime.date | str, *, uf: str | None = None, optional: bool = False) -> bool:
    """True when ``date`` is a national holiday, or a state holiday of ``uf``.

    ``date`` is a ``datetime.date`` (a ``datetime`` is read as its calendar date) or a
    ``yyyy-mm-dd`` string. Optional days off count only with ``optional``.
    """
    day = _parse_date(date)
    return any(
        holiday.date == day and _counts(holiday, optional=optional)
        for holiday in holidays(day.year, uf=uf)
    )


def next_holiday(
    date: datetime.date | str, *, uf: str | None = None, optional: bool = False
) -> Holiday:
    """The first holiday after ``date`` (the date itself is not included).

    The same rules as :func:`is_holiday`. Raises :class:`ValueError` when there is none
    up to the year 9999.
    """
    day = _parse_date(date)
    for year in range(day.year, MAX_YEAR + 1):
        for holiday in holidays(year, uf=uf):
            if holiday.date > day and _counts(holiday, optional=optional):
                return holiday
    raise ValueError(f"No holiday after {day.isoformat()} up to the year {MAX_YEAR}.")


def easter(year: int) -> datetime.date:
    """Easter Sunday of ``year`` (1950 to 9999) in the Gregorian calendar.

    The "anonymous Gregorian algorithm" in Jean Meeus, Astronomical Algorithms, 2nd ed.,
    chapter 8, with its two steps f = (b + 8) / 25 and g = (b - f + 1) / 3 folded into the
    equivalent g = (8b + 13) / 25.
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
    """Whether ``holiday`` counts: an optional day off only when ``optional`` is true."""
    return holiday.type != "optional" or optional


def _rule_day(rule: Rule, year: int, easter_day: datetime.date) -> datetime.date:
    """The date of ``rule`` in ``year``."""
    if rule.easter is None:
        return datetime.date(year, rule.month, rule.day)
    return easter_day + datetime.timedelta(days=rule.easter)


def _assert_year(year: int) -> None:
    """Raises unless ``year`` is an ``int`` from 1950 to 9999."""
    if not isinstance(year, int) or isinstance(year, bool):
        raise TypeError("The year must be an integer.")
    if year < MIN_YEAR or year > MAX_YEAR:
        raise ValueError(f"The year must be between {MIN_YEAR} and {MAX_YEAR}, got {year}.")


def _parse_date(value: datetime.date | str) -> datetime.date:
    """Reads a calendar date from a ``yyyy-mm-dd`` string or a ``datetime.date``.

    A ``datetime`` is read with its own year, month and day, whatever its time zone.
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
    """Reads a state code.

    Surrounding whitespace (the characters PHP's trim() removes) and the case of ASCII
    letters are ignored, so every language accepts the same input. None means no state.
    """
    if value is None:
        return None
    if not isinstance(value, str):
        raise TypeError("The UF must be a string.")
    code = value.strip(TRIMMED).translate(ASCII_UPPER)
    if code not in UFS:
        raise ValueError(f"Unknown UF {value!r}.")
    return code
