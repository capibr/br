"""Validation, formatting and generation of Brazilian phone numbers, by Anatel's rules.

The Python counterpart of ``@capibr/telefone`` (TypeScript) and ``capibr/telefone`` (PHP).
"""

from capibr.core import (
    DocumentMeta,
    ReasonCode,
    ValidationError,
    ValidationException,
    ValidationResult,
)
from capibr.telefone._telefone import (
    ShortCodeType,
    Telefone,
    TelefoneInfo,
    TelefoneType,
)


def is_valid(value: str) -> bool:
    """True when ``value`` is a valid Brazilian phone number, masked or not."""
    return Telefone(value).is_valid()


def validate(value: str) -> ValidationResult:
    """Validates ``value`` and returns the rich result (valid, reason, normalized, meta)."""
    return Telefone(value).validate()


def info(value: str) -> TelefoneInfo | None:
    """Kind, area code and state of a valid number, or None when it is not valid."""
    return Telefone(value).info()


def format(value: str) -> str:  # noqa: A001 (the name every Capibr language uses)
    """National form: ``(11) 2345-6789``, ``(11) 98765-4321``, ``0800 123 4567``.

    Best-effort: a value that fits no mask is returned stripped.
    """
    return Telefone(value).format()


def format_e164(value: str) -> str:
    """E.164 form (``+5511987654321``) for numbers with an area code; others come stripped."""
    return Telefone(value).format_e164()


def strip(value: str) -> str:
    """National form without separators.

    Drops whitespace, dots, hyphens, parentheses, the country code and the national
    prefix (with or without a carrier selection code).
    """
    return Telefone(value).strip()


def generate(
    telefone_type: TelefoneType = "mobile",
    ddd: str | int | None = None,
    *,
    formatted: bool = False,
) -> str:
    """Generates a valid number of ``telefone_type``, with ``ddd`` when it has an area code."""
    return Telefone.generate(telefone_type, ddd, formatted=formatted)


__all__ = [
    "DocumentMeta",
    "ReasonCode",
    "ShortCodeType",
    "Telefone",
    "TelefoneInfo",
    "TelefoneType",
    "ValidationError",
    "ValidationException",
    "ValidationResult",
    "format",
    "format_e164",
    "generate",
    "info",
    "is_valid",
    "strip",
    "validate",
]
