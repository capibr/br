"""Bancos e instituições participantes do STR, pela lista do Banco Central.

A versão Python de ``@capibr/banks`` (TypeScript) e ``capibr/banks`` (PHP).
"""

from capibr.banks._bank import Bank
from capibr.banks._banks import all, find_by_code, find_by_ispb  # noqa: A004 (o nome usado em toda linguagem da Capibr)

__all__ = ["Bank", "all", "find_by_code", "find_by_ispb"]
