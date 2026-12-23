"""Exceptions raised by Capibr validators."""

from __future__ import annotations

from capibr.core._reason import ReasonCode


class ValidationError(ValueError):
    """Root exception for all validation errors.

    Catch it to handle any failure coming out of a Capibr validator. It carries
    structured context (the document type, the machine-readable
    :class:`ReasonCode` and the normalized input) so callers can branch
    programmatically instead of parsing the message. It is the
    ``ValidationException`` of the TypeScript and PHP packages, and that name is
    exported as an alias.
    """

    def __init__(self, document: str, reason: ReasonCode, normalized: str) -> None:
        super().__init__(f"{document}: {reason.value}")
        self.document = document
        self.reason = reason
        self.normalized = normalized


ValidationException = ValidationError
"""The name the TypeScript and PHP packages use."""
