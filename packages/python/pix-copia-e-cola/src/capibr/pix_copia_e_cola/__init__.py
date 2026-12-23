"""Reading, validation and generation of the PIX copia e cola (BR Code).

The Python counterpart of ``@capibr/pix-copia-e-cola`` (TypeScript) and
``capibr/pix-copia-e-cola`` (PHP).
"""

from capibr.core import (
    DocumentMeta,
    ReasonCode,
    ValidationError,
    ValidationException,
    ValidationResult,
)
from capibr.pix import PixKeyType
from capibr.pix_copia_e_cola._pix_copia_e_cola import BrCodeType, PixCopiaECola, PixCopiaEColaInfo


def is_valid(value: str) -> bool:
    """True when ``value`` is a valid PIX copia e cola (BR Code)."""
    return PixCopiaECola(value).is_valid()


def validate(value: str) -> ValidationResult:
    """Validates ``value``; ``meta.type`` is static or dynamic, ``meta.key_type`` the key type."""
    return PixCopiaECola(value).validate()


def format(value: str) -> str:  # noqa: A001 (the name every Capibr language uses)
    """The BR Code has no mask: returns the code without the surrounding whitespace."""
    return PixCopiaECola(value).format()


def strip(value: str) -> str:
    """Removes the surrounding whitespace; the code itself is kept as typed."""
    return PixCopiaECola(value).strip()


def generate(key_type: PixKeyType = "evp") -> str:
    """Generates a valid static BR Code with a generated key of the given type (EVP by default)."""
    return PixCopiaECola.generate(key_type)


def parse(value: str) -> PixCopiaEColaInfo | None:
    """The fields of a valid BR Code (key, amount, payee, txid and the others), else None."""
    return PixCopiaECola(value).parse()


def build(  # noqa: PLR0913 (the fields of the BR Code)
    key: str,
    merchant_name: str,
    merchant_city: str,
    *,
    amount_in_cents: int | None = None,
    txid: str = "***",
    info_adicional: str | None = None,
    postal_code: str | None = None,
    merchant_category_code: str = "0000",
    unique: bool = False,
) -> str:
    """Builds a static BR Code from its fields; raises ValueError when a field does not fit."""
    return PixCopiaECola.build(
        key,
        merchant_name,
        merchant_city,
        amount_in_cents=amount_in_cents,
        txid=txid,
        info_adicional=info_adicional,
        postal_code=postal_code,
        merchant_category_code=merchant_category_code,
        unique=unique,
    )


__all__ = [
    "BrCodeType",
    "DocumentMeta",
    "PixCopiaECola",
    "PixCopiaEColaInfo",
    "PixKeyType",
    "ReasonCode",
    "ValidationError",
    "ValidationException",
    "ValidationResult",
    "build",
    "format",
    "generate",
    "is_valid",
    "parse",
    "strip",
    "validate",
]
