"""Calendar dates of the generators."""

from __future__ import annotations

import datetime
import re
import time

EPOCH = datetime.date(1970, 1, 1)
"""Day 0 of the UTC clock."""

ISO_DATE = re.compile("([0-9]{4})-([0-9]{2})-([0-9]{2})")
"""A calendar date as ``YYYY-MM-DD``."""


def today() -> datetime.date:
    """Today, in UTC."""
    days, _seconds = divmod(int(time.time()), 86400)
    return EPOCH + datetime.timedelta(days=days)


def parse_date(value: datetime.date | str) -> datetime.date:
    """Reads the reference date: a ``YYYY-MM-DD`` string or a ``datetime.date``, from 1900 on.

    A ``datetime`` is read as its calendar date. Raises :class:`ValueError` for anything
    else (another shape, a day that does not exist, a year before 1900).
    """
    if isinstance(value, datetime.date):
        day: datetime.date | None = datetime.date(value.year, value.month, value.day)
    else:
        day = _read_iso(value)
    if day is None or day.year < 1900:
        raise ValueError(
            f"gerador: the reference date must be a YYYY-MM-DD date from 1900 on, got {value!r}"
        )
    return day


def minus_years(day: datetime.date, years: int) -> datetime.date:
    """The same month and day ``years`` years earlier; 29 February becomes the 28th when needed."""
    year = day.year - years
    try:
        return day.replace(year=year)
    except ValueError:
        return day.replace(year=year, day=28)


def _read_iso(value: object) -> datetime.date | None:
    """The calendar date of a ``YYYY-MM-DD`` string, or None."""
    match = ISO_DATE.fullmatch(value) if isinstance(value, str) else None
    if match is None:
        return None
    try:
        return datetime.date(int(match[1]), int(match[2]), int(match[3]))
    except ValueError:
        return None
