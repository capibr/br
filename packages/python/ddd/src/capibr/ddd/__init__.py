"""Códigos DDD (Códigos Nacionais) of Brazil, with the state and main cities of each one.

The Python counterpart of ``@capibr/ddd`` (TypeScript) and ``capibr/ddd`` (PHP).
"""

from capibr.ddd._ddd import all, by_uf, info, is_valid  # noqa: A004 (the name every language uses)
from capibr.ddd._info import DddInfo

__all__ = ["DddInfo", "all", "by_uf", "info", "is_valid"]
