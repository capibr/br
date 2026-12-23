"""Validation and generation of PIX keys: CPF, CNPJ, e-mail, phone and random key (EVP).

The Python counterpart of ``@capibr/pix`` (TypeScript) and ``capibr/pix`` (PHP).
"""

from capibr.core import (
    DocumentMeta,
    ReasonCode,
    ValidationError,
    ValidationException,
    ValidationResult,
)
from capibr.pix._pix import Pix, PixKeyType


def is_valid(value: str) -> bool:
    """True when ``value`` is a valid PIX key of any of the five types."""
    return Pix(value).is_valid()


def validate(value: str) -> ValidationResult:
    """Validates ``value`` and returns the rich result; ``meta.key_type`` holds the key type."""
    return Pix(value).validate()


def format(value: str) -> str:  # noqa: A001 (the name every Capibr language uses)
    """PIX keys have no mask: returns the key without the surrounding whitespace."""
    return Pix(value).format()


def strip(value: str) -> str:
    """Removes the surrounding whitespace; the key itself is kept as typed."""
    return Pix(value).strip()


def generate(key_type: PixKeyType = "evp") -> str:
    """Generates a valid PIX key of the given type (a random key, EVP, by default)."""
    return Pix.generate(key_type)


__all__ = [
    "DocumentMeta",
    "Pix",
    "PixKeyType",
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
