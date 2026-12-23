"""Validation, formatting, reading and generation of the access key of NF-e and other documents.

The Python counterpart of ``@capibr/chave-nfe`` (TypeScript) and ``capibr/chave-nfe`` (PHP).
"""

from capibr.chave_nfe._chave_nfe import ChaveNfe, ChaveNfeInfo, IssuerType
from capibr.core import (
    DocumentMeta,
    ReasonCode,
    ValidationError,
    ValidationException,
    ValidationResult,
)


def is_valid(value: str) -> bool:
    """True when ``value`` is a valid access key (with or without separators)."""
    return ChaveNfe(value).is_valid()


def validate(value: str) -> ValidationResult:
    """Validates ``value``; ``meta`` carries the state, the model and ``is_alphanumeric``."""
    return ChaveNfe(value).validate()


def format(value: str) -> str:  # noqa: A001 (the name every Capibr language uses)
    """Groups the 44 characters in blocks of 4; anything else comes back without separators."""
    return ChaveNfe(value).format()


def strip(value: str) -> str:
    """Removes the separators (spaces, '.', '/' and '-') and uppercases the letters."""
    return ChaveNfe(value).strip()


def generate(model: str = "55", *, formatted: bool = False, alphanumeric: bool = False) -> str:
    """Generates a valid access key of the given model (``55``, NF-e, by default)."""
    return ChaveNfe.generate(model, formatted=formatted, alphanumeric=alphanumeric)


def parse(value: str) -> ChaveNfeInfo | None:
    """The decoded fields of a valid key (state, date, issuer, model, series, number), else None."""
    return ChaveNfe(value).parse()


__all__ = [
    "ChaveNfe",
    "ChaveNfeInfo",
    "DocumentMeta",
    "IssuerType",
    "ReasonCode",
    "ValidationError",
    "ValidationException",
    "ValidationResult",
    "format",
    "generate",
    "is_valid",
    "parse",
    "strip",
    "validate",
]
