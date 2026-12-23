"""Validation, formatting and generation of CNPJ, numeric and alphanumeric.

The Python counterpart of ``@capibr/cnpj`` (TypeScript) and ``capibr/cnpj`` (PHP).
"""

from capibr.cnpj._cnpj import Cnpj
from capibr.core import (
    DocumentMeta,
    ReasonCode,
    ValidationError,
    ValidationException,
    ValidationResult,
)


def is_valid(value: str) -> bool:
    """True when ``value`` is a valid CNPJ (numeric or alphanumeric), masked or not."""
    return Cnpj(value).is_valid()


def validate(value: str) -> ValidationResult:
    """Validates ``value`` and returns the rich result (valid, reason, normalized, meta)."""
    return Cnpj(value).validate()


def format(value: str) -> str:  # noqa: A001 (the name every Capibr language uses)
    """Applies the mask 00.000.000/0000-00 (a value that does not fit is returned stripped)."""
    return Cnpj(value).format()


def strip(value: str) -> str:
    """Removes the separators (whitespace, '.', '/', '-') and uppercases the letters."""
    return Cnpj(value).strip()


def generate(*, formatted: bool = False, alphanumeric: bool = False) -> str:
    """Generates a valid CNPJ, masked when ``formatted``, with letters when ``alphanumeric``."""
    return Cnpj.generate(formatted=formatted, alphanumeric=alphanumeric)


__all__ = [
    "Cnpj",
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
