"""Validation and generation of the título de eleitor (voter registration number).

The Python counterpart of ``@capibr/titulo-eleitor`` (TypeScript) and
``capibr/titulo-eleitor`` (PHP).
"""

from capibr.core import (
    DocumentMeta,
    ReasonCode,
    ValidationError,
    ValidationException,
    ValidationResult,
)
from capibr.titulo_eleitor._titulo_eleitor import TituloEleitor


def is_valid(value: str) -> bool:
    """True when ``value`` is a valid título de eleitor, with or without separators."""
    return TituloEleitor(value).is_valid()


def validate(value: str) -> ValidationResult:
    """Validates ``value`` and returns the rich result (valid, reason, normalized, meta)."""
    return TituloEleitor(value).validate()


def format(value: str) -> str:  # noqa: A001 (the name every Capibr language uses)
    """The título de eleitor has no mask: returns the digits of ``value``."""
    return TituloEleitor(value).format()


def strip(value: str) -> str:
    """Removes every character that is not a digit."""
    return TituloEleitor(value).strip()


def generate() -> str:
    """Generates a valid título de eleitor (12 digits, no mask)."""
    return TituloEleitor.generate()


__all__ = [
    "DocumentMeta",
    "ReasonCode",
    "TituloEleitor",
    "ValidationError",
    "ValidationException",
    "ValidationResult",
    "format",
    "generate",
    "is_valid",
    "strip",
    "validate",
]
