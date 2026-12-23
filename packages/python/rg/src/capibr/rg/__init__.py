"""Validation, formatting and generation of RG and of the Carteira de Identidade Nacional.

The Python counterpart of ``@capibr/rg`` (TypeScript) and ``capibr/rg`` (PHP).
"""

from capibr.core import (
    DocumentMeta,
    ReasonCode,
    ValidationError,
    ValidationException,
    ValidationResult,
)
from capibr.rg._rg import Rg, RgInfo, RgType


def is_valid(value: str, *, uf: str | None = None, cin: bool = False) -> bool:
    """True when ``value`` is a valid RG (or CIN, with ``cin=True``), masked or not."""
    return Rg(value, uf=uf, cin=cin).is_valid()


def validate(value: str, *, uf: str | None = None, cin: bool = False) -> ValidationResult:
    """Validates ``value`` and returns the rich result (valid, reason, normalized, meta)."""
    return Rg(value, uf=uf, cin=cin).validate()


def info(value: str, *, uf: str | None = None, cin: bool = False) -> RgInfo | None:
    """Kind, state and whether check digits were verified, or None when not valid."""
    return Rg(value, uf=uf, cin=cin).info()


def format(value: str, *, cin: bool = False) -> str:  # noqa: A001 (the name every language uses)
    """A CIN gets the CPF mask; an RG is returned without separators (no national mask)."""
    return Rg(value, cin=cin).format()


def strip(value: str, *, cin: bool = False) -> str:
    """Removes the separators (a CIN keeps digits only; an RG keeps digits, letters, the rest)."""
    return Rg(value, cin=cin).strip()


def generate(*, cin: bool = False, formatted: bool = False) -> str:
    """Generates a number for test data: a CPF with ``cin=True``, otherwise 9 random digits."""
    return Rg.generate(cin=cin, formatted=formatted)


__all__ = [
    "DocumentMeta",
    "ReasonCode",
    "Rg",
    "RgInfo",
    "RgType",
    "ValidationError",
    "ValidationException",
    "ValidationResult",
    "format",
    "generate",
    "info",
    "is_valid",
    "strip",
    "validate",
]
