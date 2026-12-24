"""Estados e municípios do Brasil pela Divisão Territorial Brasileira (DTB) do IBGE.

A versão Python de ``@capibr/ibge`` (TypeScript) e ``capibr/ibge`` (PHP).
"""

from capibr.ibge._ibge import (
    find_municipality,
    find_state,
    is_valid_municipality_code,
    municipalities,
    search_municipalities,
    states,
)
from capibr.ibge._records import Municipality, Region, StateInfo

__all__ = [
    "Municipality",
    "Region",
    "StateInfo",
    "find_municipality",
    "find_state",
    "is_valid_municipality_code",
    "municipalities",
    "search_municipalities",
    "states",
]
