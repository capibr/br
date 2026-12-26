"""Tabela de CFOP (Código Fiscal de Operações e Prestações) do Brasil.

A versão Python de ``@capibr/cfop`` (TypeScript) e ``capibr/cfop`` (PHP), com a tabela do
Informe Técnico 2023.002 do Portal da NF-e.
"""

from capibr.cfop._cfop import all, find, format, is_valid, search  # noqa: A004 (o nome usado em toda linguagem da Capibr)
from capibr.cfop._info import CfopDirection, CfopFuelIndicator, CfopInfo, CfopScope

__all__ = [
    "CfopDirection",
    "CfopFuelIndicator",
    "CfopInfo",
    "CfopScope",
    "all",
    "find",
    "format",
    "is_valid",
    "search",
]
