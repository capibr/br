"""Validação, formatação e geração de CPF (Cadastro de Pessoas Físicas).

A versão Python de ``@capibr/cpf`` (TypeScript) e ``capibr/cpf`` (PHP).
"""

from capibr.core import (
    DocumentMeta,
    ReasonCode,
    ValidationError,
    ValidationException,
    ValidationResult,
)
from capibr.cpf._cpf import Cpf


def is_valid(value: str) -> bool:
    """Verdadeiro quando ``value`` é um CPF válido, com máscara ou sem."""
    return Cpf(value).is_valid()


def validate(value: str) -> ValidationResult:
    """Valida ``value`` e devolve o resultado detalhado (valid, reason, normalized, meta)."""
    return Cpf(value).validate()


def format(value: str) -> str:  # noqa: A001 (o nome usado em toda linguagem da Capibr)
    """Aplica a máscara 000.000.000-00 (um valor que não cabe volta sem máscara)."""
    return Cpf(value).format()


def strip(value: str) -> str:
    """Remove todo caractere que não é dígito."""
    return Cpf(value).strip()


def generate(*, formatted: bool = False) -> str:
    """Gera um CPF válido, com máscara quando ``formatted`` é verdadeiro."""
    return Cpf.generate(formatted=formatted)


__all__ = [
    "Cpf",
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
