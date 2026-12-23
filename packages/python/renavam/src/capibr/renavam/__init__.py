"""Validation and generation of RENAVAM (Registro Nacional de Veículos Automotores).

The Python counterpart of ``@capibr/renavam`` (TypeScript) and ``capibr/renavam`` (PHP).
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
    """True when ``value`` is a valid RENAVAM, with or without separators."""
    return Renavam(value).is_valid()


def validate(value: str) -> ValidationResult:
    """Validates ``value`` and returns the rich result (valid, reason, normalized, meta)."""
    return Renavam(value).validate()


def format(value: str) -> str:  # noqa: A001 (the name every Capibr language uses)
    """The RENAVAM has no mask: returns the digits of ``value``."""
    return Renavam(value).format()


def strip(value: str) -> str:
    """Removes every character that is not a digit."""
    return Renavam(value).strip()


def generate() -> str:
    """Generates a valid RENAVAM (11 digits, no mask)."""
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
