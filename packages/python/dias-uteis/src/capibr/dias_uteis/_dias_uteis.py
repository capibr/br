"""Business days: Monday to Friday, outside the holidays of ``capibr.feriados``."""

from __future__ import annotations

import datetime
import itertools
import math
import re

from capibr.feriados import is_holiday

MIN_YEAR = 1950
"""First year ``capibr.feriados`` knows."""

MAX_YEAR = 9999
"""Last year ``capibr.feriados`` knows."""

ISO_DATE = re.compile("([0-9]{4})-([0-9]{2})-([0-9]{2})")
"""A calendar date as ``yyyy-mm-dd``."""


def is_business_day(
    date: datetime.date | str, *, uf: str | None = None, optional: bool = False
) -> bool:
    """True when ``date`` is a business day.

    Monday to Friday, not a national holiday, not a state holiday of ``uf`` and, with
    ``optional``, not a federal optional day off. ``date`` is a ``datetime.date`` (a
    ``datetime`` is read as its calendar date) or a ``yyyy-mm-dd`` string.
    """
    return _is_open(_parse_date(date), uf=uf, optional=optional)


def add_business_days(
    date: datetime.date | str, amount: int, *, uf: str | None = None, optional: bool = False
) -> datetime.date:
    """The date ``amount`` business days after ``date`` (before it when ``amount`` is negative).

    ``date`` itself is never counted, so ``amount`` 0 returns ``date`` unchanged. Raises
    :class:`TypeError` when ``amount`` is not an ``int``, and :class:`ValueError` when the
    walk leaves the years 1950 to 9999.
    """
    if not isinstance(amount, int) or isinstance(amount, bool):
        raise TypeError("The amount of business days must be an integer.")
    day = _parse_date(date)
    if amount == 0:
        return day
    step = datetime.timedelta(days=math.copysign(1, amount))
    walk = (_shift(day, i * step) for i in itertools.count(1))
    open_days = (other for other in walk if _is_open(other, uf=uf, optional=optional))
    return next(itertools.islice(open_days, abs(amount) - 1, None))


def business_days_between(
    start: datetime.date | str,
    end: datetime.date | str,
    *,
    uf: str | None = None,
    optional: bool = False,
) -> int:
    """Business days from ``start`` to ``end``.

    Walks from ``start`` towards ``end`` and counts the business days it steps on,
    leaving ``start`` out and counting ``end``. The count is negative when ``end`` comes
    before ``start``. So ``business_days_between(d, add_business_days(d, n))`` is ``n``
    for any ``n``.
    """
    first = _parse_date(start)
    delta = (_parse_date(end) - first).days
    step = datetime.timedelta(days=math.copysign(1, delta))
    count = 0
    for i in range(1, abs(delta) + 1):
        if _is_open(first + i * step, uf=uf, optional=optional):
            count += step.days
    return count


def next_business_day(
    date: datetime.date | str, *, uf: str | None = None, optional: bool = False
) -> datetime.date:
    """The first business day after ``date`` (the date itself is not included)."""
    return add_business_days(date, 1, uf=uf, optional=optional)


def _is_open(day: datetime.date, *, uf: str | None, optional: bool) -> bool:
    """Monday to Friday and not a holiday."""
    if day.weekday() >= 5:  # Saturday (5) and Sunday (6)
        return False
    return not is_holiday(day, uf=uf, optional=optional)


def _shift(day: datetime.date, offset: datetime.timedelta) -> datetime.date:
    """``day`` moved by ``offset``; past 9999-12-31 is out of the years feriados knows."""
    try:
        return day + offset
    except OverflowError:
        raise ValueError(
            f"The year must be between {MIN_YEAR} and {MAX_YEAR}, got {MAX_YEAR + 1}."
        ) from None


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
    if day.year < MIN_YEAR or day.year > MAX_YEAR:
        raise ValueError(f"The year must be between {MIN_YEAR} and {MAX_YEAR}, got {day.year}.")
    return day
