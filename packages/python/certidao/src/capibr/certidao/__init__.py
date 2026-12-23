"""Validation and generation of the matrícula of civil registry certificates.

The Python counterpart of ``@capibr/certidao`` (TypeScript) and ``capibr/certidao`` (PHP).
"""

from capibr.certidao._certidao import Certidao
from capibr.core import (
    DocumentMeta,
    ReasonCode,
    ValidationError,
    ValidationException,
    ValidationResult,
)


def is_valid(value: str) -> bool:
    """True when ``value`` is a valid matrícula, with or without separators."""
    return Certidao(value).is_valid()


def validate(value: str) -> ValidationResult:
    """Validates ``value`` and returns the rich result (valid, reason, normalized, meta)."""
    return Certidao(value).validate()


def format(value: str) -> str:  # noqa: A001 (the name every Capibr language uses)
    """The matrícula has no mask: returns the digits of ``value``."""
    return Certidao(value).format()


def strip(value: str) -> str:
    """Removes every character that is not a digit."""
    return Certidao(value).strip()


def generate() -> str:
    """Generates a valid 32-digit matrícula, for test data."""
    return Certidao.generate()


__all__ = [
    "Certidao",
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
