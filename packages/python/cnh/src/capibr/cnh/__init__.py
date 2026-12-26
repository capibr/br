"""Validação e geração do número da CNH (Carteira Nacional de Habilitação).

A versão Python de ``@capibr/cnh`` (TypeScript) e ``capibr/cnh`` (PHP).
"""

from capibr.cnh._cnh import Cnh
from capibr.core import (
    DocumentMeta,
    ReasonCode,
    ValidationError,
    ValidationException,
    ValidationResult,
)


def is_valid(value: str) -> bool:
    """Verdadeiro quando ``value`` é um número de registro de CNH válido, com separadores ou sem."""
    return Cnh(value).is_valid()


def validate(value: str) -> ValidationResult:
    """Valida ``value`` e devolve o resultado detalhado (valid, reason, normalized, meta)."""
    return Cnh(value).validate()


def format(value: str) -> str:  # noqa: A001 (o nome usado em toda linguagem da Capibr)
    """A CNH não tem máscara: devolve os dígitos de ``value``."""
    return Cnh(value).format()


def strip(value: str) -> str:
    """Remove todo caractere que não é dígito."""
    return Cnh(value).strip()


def generate() -> str:
    """Gera um número de registro de CNH válido (11 dígitos, sem máscara)."""
    return Cnh.generate()


__all__ = [
    "Cnh",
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
