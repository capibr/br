"""Validation, formatting and generation of CNS (Cartão Nacional de Saúde).

The Python counterpart of ``@capibr/cns`` (TypeScript) and ``capibr/cns`` (PHP).
"""

from capibr.cns._cns import Cns
from capibr.core import (
    DocumentMeta,
    ReasonCode,
    ValidationError,
    ValidationException,
    ValidationResult,
)


def is_valid(value: str) -> bool:
    """True when ``value`` is a valid CNS, with or without separators."""
    return Cns(value).is_valid()


def validate(value: str) -> ValidationResult:
    """Validates ``value`` and returns the rich result (valid, reason, normalized, meta)."""
    return Cns(value).validate()


def format(value: str) -> str:  # noqa: A001 (the name every Capibr language uses)
    """Applies the mask 000 0000 0000 0000 (a value that does not fit is returned stripped)."""
    return Cns(value).format()


def strip(value: str) -> str:
    """Removes every character that is not a digit."""
    return Cns(value).strip()


def generate(*, formatted: bool = False) -> str:
    """Generates a valid provisional CNS, masked (000 0000 0000 0000) when ``formatted``."""
    return Cns.generate(formatted=formatted)


__all__ = [
    "Cns",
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
