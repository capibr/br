"""Feriados nacionais e estaduais do Brasil e os pontos facultativos federais, de 1950 em diante.

A versão Python de ``@capibr/feriados`` (TypeScript) e ``capibr/feriados`` (PHP).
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
