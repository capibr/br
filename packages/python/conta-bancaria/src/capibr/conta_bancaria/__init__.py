"""Agency and account check digits of the Brazilian banks that publish their rule.

Banco do Brasil, Bradesco, Itaú and Santander. The Python counterpart of
``@capibr/conta-bancaria`` (TypeScript) and ``capibr/conta-bancaria`` (PHP).
"""

from capibr.conta_bancaria._conta_bancaria import (
    AgenciaConta,
    ContaBancariaField,
    ContaBancariaReason,
    ContaBancariaResult,
    format,  # noqa: A004 (the name every Capibr language uses)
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
