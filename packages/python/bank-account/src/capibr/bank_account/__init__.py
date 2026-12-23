"""Dígitos verificadores de agência e conta dos bancos brasileiros que publicam a sua regra.

Banco do Brasil, Bradesco, Itaú e Santander. A versão Python de
``@capibr/conta-bancaria`` (TypeScript) e ``capibr/conta-bancaria`` (PHP).
"""

from capibr.conta_bancaria._conta_bancaria import (
    AgenciaConta,
    ContaBancariaField,
    ContaBancariaReason,
    ContaBancariaResult,
    format,  # noqa: A004 (o nome usado em toda linguagem da Capibr)
    generate,
    is_supported,
    is_valid,
    strip,
    supported_banks,
    validate,
)
from capibr.core import ReasonCode

__all__ = [
    "AgenciaConta",
    "ContaBancariaField",
    "ContaBancariaReason",
    "ContaBancariaResult",
    "ReasonCode",
    "format",
    "generate",
    "is_supported",
    "is_valid",
    "strip",
    "supported_banks",
    "validate",
]
