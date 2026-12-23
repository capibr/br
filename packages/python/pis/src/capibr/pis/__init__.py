"""Validação, formatação e geração de PIS/PASEP/NIT (Programa de Integração Social).

A versão Python de ``@capibr/pis`` (TypeScript) e ``capibr/pis`` (PHP).
"""

from capibr.core import (
    DocumentMeta,
    ReasonCode,
    ValidationError,
    ValidationException,
    ValidationResult,
)
from capibr.pis._pis import Pis


def is_valid(value: str) -> bool:
    """Verdadeiro quando ``value`` é um PIS/PASEP/NIT válido, com separadores ou sem."""
    return Pis(value).is_valid()


def validate(value: str) -> ValidationResult:
    """Valida ``value`` e devolve o resultado detalhado (valid, reason, normalized, meta)."""
    return Pis(value).validate()


def format(value: str) -> str:  # noqa: A001 (o nome usado em toda linguagem da Capibr)
    """Aplica a máscara 000.00000.00-0 (um valor que não cabe volta sem máscara)."""
    return Pis(value).format()


def strip(value: str) -> str:
    """Remove todo caractere que não é dígito."""
    return Pis(value).strip()


def generate(*, formatted: bool = False) -> str:
    """Gera um PIS/PASEP válido, com máscara (000.00000.00-0) quando ``formatted`` é verdadeiro."""
    return Pis.generate(formatted=formatted)


__all__ = [
    "DocumentMeta",
    "Pis",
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
