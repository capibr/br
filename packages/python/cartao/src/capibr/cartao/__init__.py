"""Validation, formatting and generation of payment card numbers (Luhn), with the brand.

The Python counterpart of ``@capibr/cartao`` (TypeScript) and ``capibr/cartao`` (PHP).
"""

from capibr.cartao._cartao import CardBrand, Cartao
from capibr.core import (
    DocumentMeta,
    ReasonCode,
    ValidationError,
    ValidationException,
    ValidationResult,
)


def is_valid(value: str) -> bool:
    """True when ``value`` has 8 to 19 digits and passes Luhn, with or without separators."""
    return Cartao(value).is_valid()


def validate(value: str) -> ValidationResult:
    """Validates ``value`` and returns the rich result; ``meta.brand`` holds the brand, if known."""
    return Cartao(value).validate()


def format(value: str) -> str:  # noqa: A001 (the name every Capibr language uses)
    """Groups the digits as printed on the card (a value under 12 or over 19 digits is stripped)."""
    return Cartao(value).format()


def strip(value: str) -> str:
    """Removes every character that is not a digit."""
    return Cartao(value).strip()


def generate(brand: CardBrand = "visa", *, formatted: bool = False) -> str:
    """Generates a test card number of ``brand`` (Visa by default), grouped when ``formatted``."""
    return Cartao.generate(brand, formatted=formatted)


__all__ = [
    "CardBrand",
    "Cartao",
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
