"""Validation, formatting and generation of CEP (Código de Endereçamento Postal).

The Python counterpart of ``@capibr/cep`` (TypeScript) and ``capibr/cep`` (PHP).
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
    """True when ``value`` is a valid CEP, masked or not."""
    return Cep(value).is_valid()


def validate(value: str) -> ValidationResult:
    """Validates ``value`` and returns the rich result (valid, reason, normalized, meta)."""
    return Cep(value).validate()


def format(value: str) -> str:  # noqa: A001 (the name every Capibr language uses)
    """Applies the mask 00000-000 (a value that does not fit is returned stripped)."""
    return Cep(value).format()


def strip(value: str) -> str:
    """Removes every character that is not a digit."""
    return Cep(value).strip()


def generate(*, formatted: bool = False) -> str:
    """Generates a valid CEP, masked (00000-000) when ``formatted`` is true."""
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
