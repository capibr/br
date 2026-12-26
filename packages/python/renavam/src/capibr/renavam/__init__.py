"""Validação e geração de RENAVAM (Registro Nacional de Veículos Automotores).

A versão Python de ``@capibr/renavam`` (TypeScript) e ``capibr/renavam`` (PHP).
"""

from capibr.core import (
    DocumentMeta,
    ReasonCode,
    ValidationError,
    ValidationException,
    ValidationResult,
)
from capibr.renavam._renavam import Renavam


def is_valid(value: str) -> bool:
    """Verdadeiro quando ``value`` é um RENAVAM válido, com separadores ou sem."""
    return Renavam(value).is_valid()


def validate(value: str) -> ValidationResult:
    """Valida ``value`` e devolve o resultado detalhado (valid, reason, normalized, meta)."""
    return Renavam(value).validate()


def format(value: str) -> str:  # noqa: A001 (o nome usado em toda linguagem da Capibr)
    """O RENAVAM não tem máscara: devolve os dígitos de ``value``."""
    return Renavam(value).format()


def strip(value: str) -> str:
    """Remove todo caractere que não é dígito."""
    return Renavam(value).strip()


def generate() -> str:
    """Gera um RENAVAM válido (11 dígitos, sem máscara)."""
    return Renavam.generate()


__all__ = [
    "DocumentMeta",
    "ReasonCode",
    "Renavam",
    "ValidationError",
    "ValidationException",
    "ValidationResult",
    "format",
    "generate",
    "is_valid",
    "strip",
    "validate",
]
