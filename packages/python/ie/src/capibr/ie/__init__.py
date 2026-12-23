"""Validation and generation of IE (Inscrição Estadual) for the 27 Brazilian states.

The Python counterpart of ``@capibr/ie`` (TypeScript) and ``capibr/ie`` (PHP).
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
    """True when ``value`` is a valid IE of ``state``, masked or not.

    Raises :class:`InvalidStateRuleError` when the state is not a Brazilian UF.
    """
    return Ie(value, state).is_valid()


def validate(value: str, state: StateInput) -> ValidationResult:
    """Validates ``value`` as an IE of ``state`` and returns the rich result.

    Raises :class:`InvalidStateRuleError` when the state is not a Brazilian UF.
    """
    return Ie(value, state).validate()


def format(value: str, state: StateInput) -> str:  # noqa: A001 (the name every Capibr language uses)
    """Returns the IE without separators (there is no IE mask yet); the state is still checked.

    Raises :class:`InvalidStateRuleError` when the state is not a Brazilian UF.
    """
    return Ie(value, state).format()


def strip(value: str) -> str:
    """Removes every character that is not a digit (the state plays no part, so it is not asked).

    A value that is not a ``str`` gives ``''``.
    """
    return re.sub("[^0-9]", "", value) if isinstance(value, str) else ""


def generate(state: StateInput) -> str:
    """Generates a valid IE for ``state``, unmasked.

    Raises :class:`InvalidStateRuleError` when the state is not a Brazilian UF.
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
