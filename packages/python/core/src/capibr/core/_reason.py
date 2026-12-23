"""Machine-readable reasons a validation fails."""

from __future__ import annotations

from enum import Enum


class ReasonCode(str, Enum):
    """Machine-readable reason a validation failed.

    Stable, language-independent snake_case codes intended for programmatic
    handling and as i18n message keys; never localize the code itself. The values
    are identical to the TypeScript ``ReasonCode`` and the PHP ``ReasonCode`` enum
    and are asserted by the cross-language parity suite (``spec/`` at the
    repository root). Being a ``str`` enum, a member compares equal to its code:
    ``ReasonCode.DENIED == "denied"``.

    The members are listed in the order of ``spec/schema/reasons.json``. When more
    than one could apply, the result is deterministic and identical in every
    language:

    1. A value that is not a ``str`` is ``invalid_format``, before the lists
       (as in TypeScript, where plain JavaScript callers can pass anything).
    2. The caller's lists come next: an allow-listed value is valid and a
       deny-listed one is ``denied``, whatever the checks below would say.
    3. Then each validator runs its own checks and reports the first that fails.
       A document may order them as its rule needs (CPF checks ``known_invalid``
       before the check digits, which every all-same-digit CPF happens to satisfy).
    """

    INVALID_FORMAT = "invalid_format"
    """Characters or shape are wrong (non-digits, bad separators, wrong charset)."""

    WRONG_LENGTH = "wrong_length"
    """Right character class, wrong number of characters."""

    BAD_CHECK_DIGIT = "bad_check_digit"
    """Shape and length are fine, but the check digit(s) do not verify."""

    UNKNOWN_UF = "unknown_uf"
    """The referenced UF (state) is not a valid Brazilian federative unit."""

    KNOWN_INVALID = "known_invalid"
    """A reserved sequence that is never issued (e.g., 111.111.111-11)."""

    DENIED = "denied"
    """The value matched a user-provided deny list."""

    def __str__(self) -> str:
        """The code itself, the same on every Python version (3.11 changed the default)."""
        return self.value
