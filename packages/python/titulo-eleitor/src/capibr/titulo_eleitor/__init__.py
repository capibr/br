"""Validação e geração do título de eleitor.

A versão Python de ``@capibr/titulo-eleitor`` (TypeScript) e ``capibr/titulo-eleitor``
(PHP).
"""

from capibr.core import (
    DocumentMeta,
    ReasonCode,
    ValidationError,
    ValidationException,
    ValidationResult,
)
from capibr.titulo_eleitor._titulo_eleitor import TituloEleitor


def is_valid(value: str) -> bool:
    """Verdadeiro quando ``value`` é um título de eleitor válido, com separadores ou sem."""
    return TituloEleitor(value).is_valid()


def validate(value: str) -> ValidationResult:
    """Valida ``value`` e devolve o resultado detalhado (valid, reason, normalized, meta)."""
    return TituloEleitor(value).validate()


def format(value: str) -> str:  # noqa: A001 (o nome usado em toda linguagem da Capibr)
    """O título de eleitor não tem máscara: devolve os dígitos de ``value``."""
    return TituloEleitor(value).format()


def strip(value: str) -> str:
    """Remove todo caractere que não é dígito."""
    return TituloEleitor(value).strip()


def generate() -> str:
    """Gera um título de eleitor válido (12 dígitos, sem máscara)."""
    return TituloEleitor.generate()


__all__ = [
    "DocumentMeta",
    "ReasonCode",
    "TituloEleitor",
    "ValidationError",
    "ValidationException",
    "ValidationResult",
    "format",
    "generate",
    "is_valid",
    "strip",
    "validate",
]
