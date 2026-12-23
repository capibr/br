"""National and state holidays of Brazil and the federal optional days off, from 1950 on.

The Python counterpart of ``@capibr/feriados`` (TypeScript) and ``capibr/feriados`` (PHP).
"""

from capibr.feriados._feriados import (
    UFS,
    Holiday,
    HolidayType,
    easter,
    holidays,
    is_holiday,
    next_holiday,
)

__all__ = [
    "UFS",
    "Holiday",
    "HolidayType",
    "easter",
    "holidays",
    "is_holiday",
    "next_holiday",
]
