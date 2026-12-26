"""Validação e geração de chaves PIX: CPF, CNPJ, e-mail, telefone e chave aleatória (EVP).

A versão Python de ``@capibr/pix`` (TypeScript) e ``capibr/pix`` (PHP).
"""

from capibr.core import (
    DocumentMeta,
    ReasonCode,
    ValidationError,
    ValidationException,
    ValidationResult,
)
from capibr.pix._pix import Pix, PixKeyType


def is_valid(value: str) -> bool:
    """Verdadeiro quando ``value`` é uma chave PIX válida de qualquer um dos cinco tipos."""
    return Pix(value).is_valid()


def validate(value: str) -> ValidationResult:
    """Valida ``value`` e devolve o resultado detalhado; ``meta.key_type`` traz o tipo da chave."""
    return Pix(value).validate()


def format(value: str) -> str:  # noqa: A001 (o nome usado em toda linguagem da Capibr)
    """Chave PIX não tem máscara: devolve a chave sem os espaços em branco das pontas."""
    return Pix(value).format()


def strip(value: str) -> str:
    """Remove os espaços em branco das pontas; a chave em si fica como foi digitada."""
    return Pix(value).strip()


def generate(key_type: PixKeyType = "evp") -> str:
    """Gera uma chave PIX válida do tipo dado (por padrão, uma chave aleatória, EVP)."""
    return Pix.generate(key_type)


__all__ = [
    "DocumentMeta",
    "Pix",
    "PixKeyType",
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
