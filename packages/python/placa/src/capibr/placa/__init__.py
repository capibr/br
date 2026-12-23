"""Validation, formatting and generation of Brazilian vehicle plates, Mercosul and old.

The Python counterpart of ``@capibr/placa`` (TypeScript) and ``capibr/placa`` (PHP).
"""

from capibr.core import (
    DocumentMeta,
    ReasonCode,
    ValidationError,
    ValidationException,
    ValidationResult,
)
from capibr.placa._placa import Placa


def is_valid(value: str) -> bool:
    """True when ``value`` is a valid plate (Mercosul or old), with or without separators."""
    return Placa(value).is_valid()


def validate(value: str) -> ValidationResult:
    """Validates ``value`` and returns the rich result (valid, reason, normalized, meta)."""
    return Placa(value).validate()


def format(value: str) -> str:  # noqa: A001 (the name every Capibr language uses)
    """Writes an old plate with its hyphen (ABC-1234); anything else is returned normalized."""
    return Placa(value).format()


def strip(value: str) -> str:
    """Uppercases the letters and removes every character that is not A-Z or 0-9."""
    return Placa(value).strip()


def generate(*, formatted: bool = False, old: bool = False) -> str:
    """Generates a valid plate, Mercosul or (``old``) old, hyphenated when ``formatted``."""
    return Placa.generate(formatted=formatted, old=old)


__all__ = [
    "DocumentMeta",
    "Placa",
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
