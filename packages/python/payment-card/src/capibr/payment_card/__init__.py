"""Validação, formatação e geração de números de cartão de pagamento (Luhn), com a bandeira.

A versão Python de ``@capibr/payment-card`` (TypeScript) e ``capibr/payment-card`` (PHP).
"""

from capibr.core import (
    DocumentMeta,
    ReasonCode,
    ValidationError,
    ValidationException,
    ValidationResult,
)
from capibr.payment_card._payment_card import CardBrand, PaymentCard


def is_valid(value: str) -> bool:
    """Verdadeiro quando ``value`` tem de 8 a 19 dígitos e passa no Luhn, com separadores ou sem."""
    return PaymentCard(value).is_valid()


def validate(value: str) -> ValidationResult:
    """Valida ``value`` e devolve o resultado detalhado, com a bandeira em ``meta.brand``."""
    return PaymentCard(value).validate()


def format(value: str) -> str:  # noqa: A001 (o nome usado em toda linguagem da Capibr)
    """Agrupa os dígitos como impressos no cartão (fora de 12 a 19 dígitos, volta sem máscara)."""
    return PaymentCard(value).format()


def strip(value: str) -> str:
    """Remove todo caractere que não é dígito."""
    return PaymentCard(value).strip()


def generate(brand: CardBrand = "visa", *, formatted: bool = False) -> str:
    """Gera um cartão de teste de ``brand`` (Visa por padrão), agrupado se ``formatted``."""
    return PaymentCard.generate(brand, formatted=formatted)


__all__ = [
    "CardBrand",
    "DocumentMeta",
    "PaymentCard",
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
