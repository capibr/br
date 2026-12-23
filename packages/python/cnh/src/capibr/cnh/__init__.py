"""Validation and generation of the CNH (Carteira Nacional de Habilitação) number.

The Python counterpart of ``@capibr/cnh`` (TypeScript) and ``capibr/cnh`` (PHP).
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
    """True when ``value`` is a valid CNH registration number, with or without separators."""
    return Cnh(value).is_valid()


def validate(value: str) -> ValidationResult:
    """Validates ``value`` and returns the rich result (valid, reason, normalized, meta)."""
    return Cnh(value).validate()


def format(value: str) -> str:  # noqa: A001 (the name every Capibr language uses)
    """The CNH has no mask: returns the digits of ``value``."""
    return Cnh(value).format()


def strip(value: str) -> str:
    """Removes every character that is not a digit."""
    return Cnh(value).strip()


def generate() -> str:
    """Generates a valid CNH registration number (11 digits, no mask)."""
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
