"""Validation, conversion and generation of boletos (bancário and arrecadação).

The Python counterpart of ``@capibr/boleto`` (TypeScript) and ``capibr/boleto`` (PHP).
"""

from capibr.boleto._boleto import Boleto, BoletoInfo, BoletoType
from capibr.core import (
    DocumentMeta,
    ReasonCode,
    ValidationError,
    ValidationException,
    ValidationResult,
)


def is_valid(value: str) -> bool:
    """True when ``value`` is a valid boleto: a barcode (44 digits) or a typeable line (47, 48)."""
    return Boleto(value).is_valid()


def validate(value: str) -> ValidationResult:
    """Validates ``value`` and returns the rich result; ``meta.type`` holds the boleto family."""
    return Boleto(value).validate()


def format(value: str) -> str:  # noqa: A001 (the name every Capibr language uses)
    """Applies the mask of the typeable line (47 or 48 digits); a barcode is returned unmasked."""
    return Boleto(value).format()


def strip(value: str) -> str:
    """Removes everything but the digits."""
    return Boleto(value).strip()


def generate(boleto_type: BoletoType = "bancario", *, formatted: bool = False) -> str:
    """Generates a valid boleto and returns its typeable line (bancário by default)."""
    return Boleto.generate(boleto_type, formatted=formatted)


def parse(value: str) -> BoletoInfo | None:
    """Decodes a valid boleto (type, barcode, line, bank, due date, amount, segment), else None."""
    return Boleto(value).parse()


def to_barcode(value: str) -> str | None:
    """The 44-digit barcode of a valid boleto, else None."""
    return Boleto(value).to_barcode()


def to_linha_digitavel(value: str) -> str | None:
    """The typeable line (digits only) of a valid boleto, else None."""
    return Boleto(value).to_linha_digitavel()


__all__ = [
    "Boleto",
    "BoletoInfo",
    "BoletoType",
    "DocumentMeta",
    "ReasonCode",
    "ValidationError",
    "ValidationException",
    "ValidationResult",
    "format",
    "generate",
    "is_valid",
    "parse",
    "strip",
    "to_barcode",
    "to_linha_digitavel",
    "validate",
]
