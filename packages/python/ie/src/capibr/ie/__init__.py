"""Validação e geração de IE (Inscrição Estadual) dos 27 estados brasileiros.

A versão Python de ``@capibr/ie`` (TypeScript) e ``capibr/ie`` (PHP).
"""

import re

from capibr.core import (
    DocumentMeta,
    ReasonCode,
    ValidationError,
    ValidationException,
    ValidationResult,
)
from capibr.ie._errors import InvalidStateRuleError, InvalidStateRuleException
from capibr.ie._ie import Ie
from capibr.ie._state import StateEnum, StateInput


def is_valid(value: str, state: StateInput) -> bool:
    """Verdadeiro quando ``value`` é uma IE válida de ``state``, com máscara ou sem.

    Lança :class:`InvalidStateRuleError` quando o estado não é uma UF do Brasil.
    """
    return Ie(value, state).is_valid()


def validate(value: str, state: StateInput) -> ValidationResult:
    """Valida ``value`` como IE de ``state`` e devolve o resultado detalhado.

    Lança :class:`InvalidStateRuleError` quando o estado não é uma UF do Brasil.
    """
    return Ie(value, state).validate()


def format(value: str, state: StateInput) -> str:  # noqa: A001 (o nome usado em toda linguagem da Capibr)
    """Devolve a IE sem separadores (ainda não há máscara de IE), mas confere o estado.

    Lança :class:`InvalidStateRuleError` quando o estado não é uma UF do Brasil.
    """
    return Ie(value, state).format()


def strip(value: str) -> str:
    """Remove todo caractere que não é dígito (o estado não influi, por isso não é pedido).

    Um valor que não é ``str`` dá ``''``.
    """
    return re.sub("[^0-9]", "", value) if isinstance(value, str) else ""


def generate(state: StateInput) -> str:
    """Gera uma IE válida de ``state``, sem máscara.

    Lança :class:`InvalidStateRuleError` quando o estado não é uma UF do Brasil.
    """
    return Ie.generate(state)


__all__ = [
    "DocumentMeta",
    "Ie",
    "InvalidStateRuleError",
    "InvalidStateRuleException",
    "ReasonCode",
    "StateEnum",
    "StateInput",
    "ValidationError",
    "ValidationException",
    "ValidationResult",
    "format",
    "generate",
    "is_valid",
    "strip",
    "validate",
]
