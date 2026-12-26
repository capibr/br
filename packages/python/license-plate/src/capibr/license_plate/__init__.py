"""Validação, formatação e geração de placas de veículos brasileiros, Mercosul e antigas.

A versão Python de ``@capibr/license-plate`` (TypeScript) e ``capibr/license-plate`` (PHP).
"""

from capibr.core import (
    DocumentMeta,
    ReasonCode,
    ValidationError,
    ValidationException,
    ValidationResult,
)
from capibr.license_plate._license_plate import LicensePlate


def is_valid(value: str) -> bool:
    """Verdadeiro quando ``value`` é uma placa válida (Mercosul ou antiga), com separador ou sem."""
    return LicensePlate(value).is_valid()


def validate(value: str) -> ValidationResult:
    """Valida ``value`` e devolve o resultado detalhado (valid, reason, normalized, meta)."""
    return LicensePlate(value).validate()


def format(value: str) -> str:  # noqa: A001 (o nome usado em toda linguagem da Capibr)
    """Escreve a placa antiga com hífen (ABC-1234); qualquer outra coisa volta normalizada."""
    return LicensePlate(value).format()


def strip(value: str) -> str:
    """Passa as letras para maiúsculas e remove tudo o que não é A-Z ou 0-9."""
    return LicensePlate(value).strip()


def generate(*, formatted: bool = False, old: bool = False) -> str:
    """Gera uma placa válida, Mercosul ou antiga (``old``), com hífen se ``formatted``."""
    return LicensePlate.generate(formatted=formatted, old=old)


__all__ = [
    "DocumentMeta",
    "LicensePlate",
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
