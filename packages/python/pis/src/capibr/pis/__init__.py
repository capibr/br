"""Validation, formatting and generation of PIS/PASEP/NIT (Programa de Integração Social).

The Python counterpart of ``@capibr/pis`` (TypeScript) and ``capibr/pis`` (PHP).
"""

from capibr.core import (
    DocumentMeta,
    ReasonCode,
    ValidationError,
    ValidationException,
    ValidationResult,
)
from capibr.pis._pis import Pis


def is_valid(value: str) -> bool:
    """True when ``value`` is a valid PIS/PASEP/NIT, with or without separators."""
    return Pis(value).is_valid()


def validate(value: str) -> ValidationResult:
    """Validates ``value`` and returns the rich result (valid, reason, normalized, meta)."""
    return Pis(value).validate()


def format(value: str) -> str:  # noqa: A001 (the name every Capibr language uses)
    """Applies the mask 000.00000.00-0 (a value that does not fit is returned stripped)."""
    return Pis(value).format()


def strip(value: str) -> str:
    """Removes every character that is not a digit."""
    return Pis(value).strip()


def generate(*, formatted: bool = False) -> str:
    """Generates a valid PIS/PASEP, masked (000.00000.00-0) when ``formatted`` is true."""
    return Pis.generate(formatted=formatted)


__all__ = [
    "DocumentMeta",
    "Pis",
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
