"""Validação, formatação e geração de CEP (Código de Endereçamento Postal).

A versão Python de ``@capibr/cep`` (TypeScript) e ``capibr/cep`` (PHP).
"""

from capibr.cep._cep import Cep
from capibr.core import (
    DocumentMeta,
    ReasonCode,
    ValidationError,
    ValidationException,
    ValidationResult,
)


def is_valid(value: str) -> bool:
    """Verdadeiro quando ``value`` é um CEP válido, com máscara ou sem."""
    return Cep(value).is_valid()


def validate(value: str) -> ValidationResult:
    """Valida ``value`` e devolve o resultado detalhado (valid, reason, normalized, meta)."""
    return Cep(value).validate()


def format(value: str) -> str:  # noqa: A001 (o nome usado em toda linguagem da Capibr)
    """Aplica a máscara 00000-000 (um valor que não cabe volta sem máscara)."""
    return Cep(value).format()


def strip(value: str) -> str:
    """Remove todo caractere que não é dígito."""
    return Cep(value).strip()


def generate(*, formatted: bool = False) -> str:
    """Gera um CEP válido, com máscara (00000-000) quando ``formatted`` é verdadeiro."""
    return Cep.generate(formatted=formatted)


__all__ = [
    "Cep",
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
