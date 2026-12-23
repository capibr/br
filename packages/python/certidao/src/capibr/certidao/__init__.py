"""Validação e geração da matrícula das certidões do registro civil.

A versão Python de ``@capibr/certidao`` (TypeScript) e ``capibr/certidao`` (PHP).
"""

from capibr.certidao._certidao import Certidao
from capibr.core import (
    DocumentMeta,
    ReasonCode,
    ValidationError,
    ValidationException,
    ValidationResult,
)


def is_valid(value: str) -> bool:
    """Verdadeiro quando ``value`` é uma matrícula válida, com separadores ou sem."""
    return Certidao(value).is_valid()


def validate(value: str) -> ValidationResult:
    """Valida ``value`` e devolve o resultado detalhado (valid, reason, normalized, meta)."""
    return Certidao(value).validate()


def format(value: str) -> str:  # noqa: A001 (o nome usado em toda linguagem da Capibr)
    """A matrícula não tem máscara: devolve os dígitos de ``value``."""
    return Certidao(value).format()


def strip(value: str) -> str:
    """Remove todo caractere que não é dígito."""
    return Certidao(value).strip()


def generate() -> str:
    """Gera uma matrícula válida de 32 dígitos, para dados de teste."""
    return Certidao.generate()


__all__ = [
    "Certidao",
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
