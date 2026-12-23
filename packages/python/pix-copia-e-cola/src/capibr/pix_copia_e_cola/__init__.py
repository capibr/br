"""Leitura, validação e geração do PIX copia e cola (BR Code).

A versão Python de ``@capibr/pix-copia-e-cola`` (TypeScript) e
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
    """Verdadeiro quando ``value`` é um PIX copia e cola (BR Code) válido."""
    return PixCopiaECola(value).is_valid()


def validate(value: str) -> ValidationResult:
    """Valida ``value``; ``meta.type`` diz se é estático ou dinâmico, ``meta.key_type`` a chave."""
    return PixCopiaECola(value).validate()


def format(value: str) -> str:  # noqa: A001 (o nome usado em toda linguagem da Capibr)
    """O BR Code não tem máscara: devolve o código sem os espaços em branco das pontas."""
    return PixCopiaECola(value).format()


def strip(value: str) -> str:
    """Remove os espaços em branco das pontas; o código em si fica como foi digitado."""
    return PixCopiaECola(value).strip()


def generate(key_type: PixKeyType = "evp") -> str:
    """Gera um BR Code estático válido com uma chave gerada do tipo dado (EVP por padrão)."""
    return PixCopiaECola.generate(key_type)


def parse(value: str) -> PixCopiaEColaInfo | None:
    """Os campos de um BR Code válido (chave, valor, recebedor, txid e os demais), ou None."""
    return PixCopiaECola(value).parse()


def build(  # noqa: PLR0913 (os campos do BR Code)
    key: str,
    merchant_name: str,
    merchant_city: str,
    *,
    amount_in_cents: int | None = None,
    txid: str = "***",
    additional_info: str | None = None,
    postal_code: str | None = None,
    merchant_category_code: str = "0000",
    unique: bool = False,
) -> str:
    """Monta um BR Code estático a partir dos campos; lança ValueError se um campo não cabe."""
    return PixCopiaECola.build(
        key,
        merchant_name,
        merchant_city,
        amount_in_cents=amount_in_cents,
        txid=txid,
        additional_info=additional_info,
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
