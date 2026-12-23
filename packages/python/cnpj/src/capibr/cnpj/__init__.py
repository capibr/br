"""Validação, formatação e geração de CNPJ, numérico e alfanumérico.

A versão Python de ``@capibr/cnpj`` (TypeScript) e ``capibr/cnpj`` (PHP).
"""

from capibr.cnpj._cnpj import Cnpj
from capibr.core import (
    DocumentMeta,
    ReasonCode,
    ValidationError,
    ValidationException,
    ValidationResult,
)


def is_valid(value: str) -> bool:
    """Verdadeiro se ``value`` é um CNPJ válido, numérico ou alfanumérico, com máscara ou sem."""
    return Cnpj(value).is_valid()


def validate(value: str) -> ValidationResult:
    """Valida ``value`` e devolve o resultado detalhado (valid, reason, normalized, meta)."""
    return Cnpj(value).validate()


def format(value: str) -> str:  # noqa: A001 (o nome usado em toda linguagem da Capibr)
    """Aplica a máscara 00.000.000/0000-00 (um valor que não cabe volta sem máscara)."""
    return Cnpj(value).format()


def strip(value: str) -> str:
    """Remove os separadores (espaço em branco, '.', '/', '-') e passa as letras para maiúsculas."""
    return Cnpj(value).strip()


def generate(*, formatted: bool = False, alphanumeric: bool = False) -> str:
    """Gera um CNPJ válido, com máscara se ``formatted`` e com letras se ``alphanumeric``."""
    return Cnpj.generate(formatted=formatted, alphanumeric=alphanumeric)


__all__ = [
    "Cnpj",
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
