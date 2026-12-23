"""The exception raised for a state that is not a Brazilian UF."""

from __future__ import annotations

from capibr.core import ReasonCode, ValidationError


class InvalidStateRuleError(ValidationError):
    """Raised by :class:`Ie` (constructor and ``generate()``) for a state that is not a UF.

    Always carries the reason ``unknown_uf``. It extends :class:`ValidationError`, so
    a single ``except`` handles it with every other validation error. It is the
    ``InvalidStateRuleException`` of the TypeScript and PHP packages, and that name is
    exported as an alias.
    """

    def __init__(self, document: str = "ie", normalized: str = "") -> None:
        super().__init__(document, ReasonCode.UNKNOWN_UF, normalized)


InvalidStateRuleException = InvalidStateRuleError
"""The name the TypeScript and PHP packages use."""
