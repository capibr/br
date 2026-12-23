"""Validação, formatação e geração de telefones brasileiros, pelas regras da Anatel.

A versão Python de ``@capibr/telefone`` (TypeScript) e ``capibr/telefone`` (PHP).
"""

from capibr.core import (
    DocumentMeta,
    ReasonCode,
    ValidationError,
    ValidationException,
    ValidationResult,
)
from capibr.telefone._telefone import (
    ShortCodeType,
    Telefone,
    TelefoneInfo,
    TelefoneType,
)


def is_valid(value: str) -> bool:
    """Verdadeiro quando ``value`` é um telefone brasileiro válido, com máscara ou sem."""
    return Telefone(value).is_valid()


def validate(value: str) -> ValidationResult:
    """Valida ``value`` e devolve o resultado detalhado (valid, reason, normalized, meta)."""
    return Telefone(value).validate()


def info(value: str) -> TelefoneInfo | None:
    """Tipo, DDD e estado de um número válido, ou None quando ele não é válido."""
    return Telefone(value).info()


def format(value: str) -> str:  # noqa: A001 (o nome usado em toda linguagem da Capibr)
    """Forma nacional: ``(11) 2345-6789``, ``(11) 98765-4321``, ``0800 123 4567``.

    Sem validar: um valor que não cabe em nenhuma máscara volta sem máscara.
    """
    return Telefone(value).format()


def format_e164(value: str) -> str:
    """Forma E.164 (``+5511987654321``) para números com DDD; os outros voltam sem máscara."""
    return Telefone(value).format_e164()


def strip(value: str) -> str:
    """Forma nacional sem separadores.

    Descarta espaços em branco, pontos, hífens, parênteses, o código do país e o prefixo
    nacional (com ou sem código de seleção de prestadora).
    """
    return Telefone(value).strip()


def generate(
    telefone_type: TelefoneType = "mobile",
    ddd: str | int | None = None,
    *,
    formatted: bool = False,
) -> str:
    """Gera um número válido de ``telefone_type``, com ``ddd`` quando o tipo tem DDD."""
    return Telefone.generate(telefone_type, ddd, formatted=formatted)


__all__ = [
    "DocumentMeta",
    "ReasonCode",
    "ShortCodeType",
    "Telefone",
    "TelefoneInfo",
    "TelefoneType",
    "ValidationError",
    "ValidationException",
    "ValidationResult",
    "format",
    "format_e164",
    "generate",
    "info",
    "is_valid",
    "strip",
    "validate",
]
