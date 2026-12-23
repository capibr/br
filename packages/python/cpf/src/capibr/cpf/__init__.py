"""Validation, formatting and generation of CPF (Cadastro de Pessoas Físicas).

The Python counterpart of ``@capibr/cpf`` (TypeScript) and ``capibr/cpf`` (PHP).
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
    """True when ``value`` is a valid CPF, masked or not."""
    return Cpf(value).is_valid()


def validate(value: str) -> ValidationResult:
    """Validates ``value`` and returns the rich result (valid, reason, normalized, meta)."""
    return Cpf(value).validate()


def format(value: str) -> str:  # noqa: A001 (the name every Capibr language uses)
    """Applies the mask 000.000.000-00 (a value that does not fit is returned stripped)."""
    return Cpf(value).format()


def strip(value: str) -> str:
    """Removes every character that is not a digit."""
    return Cpf(value).strip()


def generate(*, formatted: bool = False) -> str:
    """Generates a valid CPF, masked when ``formatted`` is true."""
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
