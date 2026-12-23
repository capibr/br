"""Códigos DDD (Códigos Nacionais) do Brasil, com o estado e as principais cidades de cada um.

A versão Python de ``@capibr/ddd`` (TypeScript) e ``capibr/ddd`` (PHP).
"""

from capibr.ddd._ddd import all, by_uf, info, is_valid  # noqa: A004 (o nome usado em toda linguagem da Capibr)
from capibr.ddd._info import DddInfo

__all__ = ["DddInfo", "all", "by_uf", "info", "is_valid"]
