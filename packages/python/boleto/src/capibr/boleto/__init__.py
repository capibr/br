"""Validação, conversão e geração de boletos (bancário e de arrecadação).

A versão Python de ``@capibr/boleto`` (TypeScript) e ``capibr/boleto`` (PHP).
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
    """Verdadeiro se ``value`` é um boleto válido: código de barras (44) ou linha (47 ou 48)."""
    return Boleto(value).is_valid()


def validate(value: str) -> ValidationResult:
    """Valida ``value`` e devolve o resultado detalhado, com a família em ``meta.type``."""
    return Boleto(value).validate()


def format(value: str) -> str:  # noqa: A001 (o nome usado em toda linguagem da Capibr)
    """Aplica a máscara da linha digitável (47 ou 48 dígitos); o código de barras volta sem ela."""
    return Boleto(value).format()


def strip(value: str) -> str:
    """Remove tudo o que não é dígito."""
    return Boleto(value).strip()


def generate(boleto_type: BoletoType = "bancario", *, formatted: bool = False) -> str:
    """Gera um boleto válido e devolve a sua linha digitável (bancário por padrão)."""
    return Boleto.generate(boleto_type, formatted=formatted)


def parse(value: str) -> BoletoInfo | None:
    """Decodifica um boleto válido (tipo, barras, linha, banco, vencimento, valor), ou None."""
    return Boleto(value).parse()


def to_barcode(value: str) -> str | None:
    """O código de barras de 44 dígitos de um boleto válido, ou None."""
    return Boleto(value).to_barcode()


def to_linha_digitavel(value: str) -> str | None:
    """A linha digitável (só os dígitos) de um boleto válido, ou None."""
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
