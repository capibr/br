"""As datas do calendário dos geradores."""

from __future__ import annotations

import datetime
import re
import time

EPOCH = datetime.date(1970, 1, 1)
"""O dia 0 do relógio UTC."""

ISO_DATE = re.compile("([0-9]{4})-([0-9]{2})-([0-9]{2})")
"""Uma data do calendário como ``YYYY-MM-DD``."""


def today() -> datetime.date:
    """Hoje, em UTC."""
    days, _seconds = divmod(int(time.time()), 86400)
    return EPOCH + datetime.timedelta(days=days)


def parse_date(value: datetime.date | str) -> datetime.date:
    """Lê a data de referência: um texto ``YYYY-MM-DD`` ou um ``datetime.date``, de 1900 em diante.

    Um ``datetime`` vale pela sua data. Lança :class:`ValueError` para qualquer outra
    coisa (outro formato, um dia que não existe, um ano antes de 1900).
    """
    if isinstance(value, datetime.date):
        day: datetime.date | None = datetime.date(value.year, value.month, value.day)
    else:
        day = _read_iso(value)
    if day is None or day.year < 1900:
        raise ValueError(
            f"fake-data: the reference date must be a YYYY-MM-DD date from 1900 on, got {value!r}"
        )
    return day


def minus_years(day: datetime.date, years: int) -> datetime.date:
    """O mesmo mês e dia ``years`` anos antes; 29 de fevereiro vira 28 quando preciso."""
    year = day.year - years
    try:
        return day.replace(year=year)
    except ValueError:
        return day.replace(year=year, day=28)


def _read_iso(value: object) -> datetime.date | None:
    """A data do calendário de um texto ``YYYY-MM-DD``, ou None."""
    match = ISO_DATE.fullmatch(value) if isinstance(value, str) else None
    if match is None:
        return None
    try:
        return datetime.date(int(match[1]), int(match[2]), int(match[3]))
    except ValueError:
        return None
