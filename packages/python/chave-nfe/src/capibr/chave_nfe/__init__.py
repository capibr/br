"""Validação, formatação, leitura e geração da chave de acesso da NF-e e de outros documentos.

A versão Python de ``@capibr/chave-nfe`` (TypeScript) e ``capibr/chave-nfe`` (PHP).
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
    """Verdadeiro quando ``value`` é uma chave de acesso válida (com separadores ou sem)."""
    return ChaveNfe(value).is_valid()


def validate(value: str) -> ValidationResult:
    """Valida ``value``; ``meta`` traz o estado, o modelo e ``is_alphanumeric``."""
    return ChaveNfe(value).validate()


def format(value: str) -> str:  # noqa: A001 (o nome usado em toda linguagem da Capibr)
    """Agrupa os 44 caracteres em blocos de 4; qualquer outra coisa volta sem separadores."""
    return ChaveNfe(value).format()


def strip(value: str) -> str:
    """Remove os separadores (espaços, '.', '/' e '-') e passa as letras para maiúsculas."""
    return ChaveNfe(value).strip()


def generate(model: str = "55", *, formatted: bool = False, alphanumeric: bool = False) -> str:
    """Gera uma chave de acesso válida do modelo dado (por padrão ``55``, NF-e)."""
    return ChaveNfe.generate(model, formatted=formatted, alphanumeric=alphanumeric)


def parse(value: str) -> ChaveNfeInfo | None:
    """Os campos de uma chave válida (estado, data, emitente, modelo, série, número), ou None."""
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
