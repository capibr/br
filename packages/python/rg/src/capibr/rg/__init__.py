"""Validação, formatação e geração de RG e da Carteira de Identidade Nacional.

A versão Python de ``@capibr/rg`` (TypeScript) e ``capibr/rg`` (PHP).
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
    """Verdadeiro quando ``value`` é um RG válido (ou CIN, com ``cin=True``), com máscara ou sem."""
    return Rg(value, uf=uf, cin=cin).is_valid()


def validate(value: str, *, uf: str | None = None, cin: bool = False) -> ValidationResult:
    """Valida ``value`` e devolve o resultado detalhado (valid, reason, normalized, meta)."""
    return Rg(value, uf=uf, cin=cin).validate()


def info(value: str, *, uf: str | None = None, cin: bool = False) -> RgInfo | None:
    """Tipo, estado e se os dígitos verificadores foram conferidos, ou None se não for válido."""
    return Rg(value, uf=uf, cin=cin).info()


def format(value: str, *, cin: bool = False) -> str:  # noqa: A001 (o nome usado em toda linguagem da Capibr)
    """A CIN recebe a máscara do CPF; o RG volta sem separadores (não há máscara nacional)."""
    return Rg(value, cin=cin).format()


def strip(value: str, *, cin: bool = False) -> str:
    """Remove os separadores (a CIN fica só com dígitos; o RG, com dígitos, letras e o resto)."""
    return Rg(value, cin=cin).strip()


def generate(*, cin: bool = False, formatted: bool = False) -> str:
    """Gera um número para dados de teste: um CPF com ``cin=True``; senão, 9 dígitos sorteados."""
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
