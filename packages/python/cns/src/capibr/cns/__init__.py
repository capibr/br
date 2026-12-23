"""Validação, formatação e geração de CNS (Cartão Nacional de Saúde).

A versão Python de ``@capibr/cns`` (TypeScript) e ``capibr/cns`` (PHP).
"""

from capibr.cns._cns import Cns
from capibr.core import (
    DocumentMeta,
    ReasonCode,
    ValidationError,
    ValidationException,
    ValidationResult,
)


def is_valid(value: str) -> bool:
    """Verdadeiro quando ``value`` é um CNS válido, com separadores ou sem."""
    return Cns(value).is_valid()


def validate(value: str) -> ValidationResult:
    """Valida ``value`` e devolve o resultado detalhado (valid, reason, normalized, meta)."""
    return Cns(value).validate()


def format(value: str) -> str:  # noqa: A001 (o nome usado em toda linguagem da Capibr)
    """Aplica a máscara 000 0000 0000 0000 (um valor que não cabe volta sem máscara)."""
    return Cns(value).format()


def strip(value: str) -> str:
    """Remove todo caractere que não é dígito."""
    return Cns(value).strip()


def generate(*, formatted: bool = False) -> str:
    """Gera um CNS provisório válido, com máscara (000 0000 0000 0000) se ``formatted``."""
    return Cns.generate(formatted=formatted)


__all__ = [
    "Cns",
    "DocumentMeta",
    "ReasonCode",
    "ValidationError",
    "ValidationException",
    "ValidationResult",
    "format",
    "generate",
    "is_valid",
    "strip",
    "validate",
]
