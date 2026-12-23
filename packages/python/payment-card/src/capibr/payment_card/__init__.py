"""Validação, formatação e geração de números de cartão de pagamento (Luhn), com a bandeira.

A versão Python de ``@capibr/payment-card`` (TypeScript) e ``capibr/payment-card`` (PHP).
"""

from capibr.payment_card._payment_card import CardBrand, Cartao
from capibr.core import (
    DocumentMeta,
    ReasonCode,
    ValidationError,
    ValidationException,
    ValidationResult,
)


def is_valid(value: str) -> bool:
    """Verdadeiro quando ``value`` tem de 8 a 19 dígitos e passa no Luhn, com separadores ou sem."""
    return Cartao(value).is_valid()


def validate(value: str) -> ValidationResult:
    """Valida ``value`` e devolve o resultado detalhado, com a bandeira em ``meta.brand``."""
    return Cartao(value).validate()


def format(value: str) -> str:  # noqa: A001 (o nome usado em toda linguagem da Capibr)
    """Agrupa os dígitos como impressos no cartão (fora de 12 a 19 dígitos, volta sem máscara)."""
    return Cartao(value).format()


def strip(value: str) -> str:
    """Remove todo caractere que não é dígito."""
    return Cartao(value).strip()


def generate(brand: CardBrand = "visa", *, formatted: bool = False) -> str:
    """Gera um cartão de teste de ``brand`` (Visa por padrão), agrupado se ``formatted``."""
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
