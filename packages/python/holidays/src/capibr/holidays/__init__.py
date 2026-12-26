"""Feriados nacionais e estaduais do Brasil e os pontos facultativos federais, de 1950 em diante.

A versão Python de ``@capibr/holidays`` (TypeScript) e ``capibr/holidays`` (PHP).
"""

from capibr.holidays._holidays import (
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
