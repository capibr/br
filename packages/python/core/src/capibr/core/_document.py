"""The validator contract and the base class every document package extends."""

from __future__ import annotations

import re
from abc import ABC, abstractmethod
from collections.abc import Iterable
from typing import Protocol, TypeVar, runtime_checkable

from capibr.core._errors import ValidationError
from capibr.core._reason import ReasonCode
from capibr.core._result import DocumentMeta, ValidationResult

_Doc = TypeVar("_Doc", bound="AbstractValidatableDocument")


@runtime_checkable
class ValidatableDocument(Protocol):
    """Contract for document validators.

    Rich validation, a boolean shortcut, raising validation, format-agnostic
    allow and deny lists, and access to the raw input.
    """

    def validate(self) -> ValidationResult:
        """Validates the current value and returns a rich result."""
        ...

    def is_valid(self) -> bool:
        """Boolean shortcut for :meth:`validate`: true when valid."""
        ...

    def validate_or_fail(self) -> None:
        """Validates or raises a :class:`ValidationError` carrying the reason."""
        ...

    def deny_list(self, values: Iterable[str]) -> ValidatableDocument:
        """Force-rejects the given values regardless of checksum (format-agnostic)."""
        ...

    def allow_list(self, values: Iterable[str]) -> ValidatableDocument:
        """Force-accepts the given values regardless of checksum (format-agnostic)."""
        ...

    def raw(self) -> str:
        """Returns the raw (as provided) input value."""
        ...

    def strip(self) -> str:
        """Returns the canonical, unformatted value (all mask characters removed)."""
        ...

    def format(self) -> str:
        """Returns the value with its canonical mask applied (best-effort)."""
        ...


class AbstractValidatableDocument(ABC):
    """Base implementation for document validators.

    Subclasses implement :meth:`_do_validate` with document-specific logic,
    returning ``None`` when valid or the :class:`ReasonCode` that applies
    otherwise. This class owns the allow and deny lists, metadata assembly and the
    validate / is_valid / validate_or_fail flow. Each Capibr document package
    extends it, as in TypeScript and PHP.
    """

    def __init__(self, value: str) -> None:
        """Keeps ``value`` as typed.

        Python does not enforce the annotation, so a value that is not a ``str``
        (``None``, a number) is kept as an empty raw value and always reported as
        ``invalid_format`` instead of raising, the same as the TypeScript package.
        """
        self._is_string = isinstance(value, str)
        self._raw = value if isinstance(value, str) else ""
        self._deny_list: list[str] = []
        self._allow_list: list[str] = []

    def raw(self) -> str:
        """Returns the raw input as originally provided."""
        return self._raw

    def strip(self) -> str:
        """Returns the canonical, unformatted value (all mask characters removed)."""
        return self._sanitize(self._raw)

    def format(self) -> str:
        """Returns the value with its canonical mask applied (best-effort).

        Presentation helper, does not validate. Delegates to :meth:`_mask`, which
        returns the stripped value unchanged when it does not fit the mask.
        """
        return self._mask(self._sanitize(self._raw))

    def deny_list(self: _Doc, values: Iterable[str]) -> _Doc:
        """Force-rejects the given values regardless of checksum (format-agnostic)."""
        self._deny_list = list(values)
        return self

    def allow_list(self: _Doc, values: Iterable[str]) -> _Doc:
        """Force-accepts the given values regardless of checksum (format-agnostic)."""
        self._allow_list = list(values)
        return self

    def validate(self) -> ValidationResult:
        """Validates the current value and returns a rich result."""
        normalized = self._sanitize(self._raw)

        # A value that is not a str is never a document, whatever the lists say.
        if not self._is_string:
            return ValidationResult.failure(ReasonCode.INVALID_FORMAT, normalized)

        # The allow list wins over everything, including the checksum. The value was
        # force-accepted by the caller, not proven to be a well-formed document, so
        # no metadata is extracted (_extract_meta() assumes a validated shape).
        if self._is_allowed(self._raw):
            return ValidationResult.success(normalized)

        if self._is_denied(self._raw):
            return ValidationResult.failure(ReasonCode.DENIED, normalized)

        reason = self._do_validate()
        if reason is not None:
            return ValidationResult.failure(reason, normalized)

        return ValidationResult.success(normalized, self._extract_meta(normalized))

    def is_valid(self) -> bool:
        """Boolean shortcut for :meth:`validate`: true when valid."""
        return self.validate().valid

    def validate_or_fail(self) -> None:
        """Validates or raises a :class:`ValidationError` carrying the reason."""
        result = self.validate()
        if result.reason is not None:
            raise ValidationError(self._document_name(), result.reason, result.normalized)

    @abstractmethod
    def _do_validate(self) -> ReasonCode | None:
        """Document-specific validation.

        Returns ``None`` when valid, otherwise the reason that applies (respecting
        the :class:`ReasonCode` precedence order).
        """

    @abstractmethod
    def _document_name(self) -> str:
        """Short identifier of the document type, used in exceptions ("cpf", "cnpj").

        Must match the TypeScript and PHP counterparts.
        """

    def _extract_meta(self, normalized: str) -> DocumentMeta | None:
        """Extracts metadata from a valid, normalized value. Default: no metadata."""
        return None

    def _sanitize(self, value: str) -> str:
        """Normalizes a value for comparison and validation.

        Default: removes every character that is not an ASCII digit. A Unicode-aware
        "not a digit" class would keep other digits (Arabic-Indic, full-width), which
        TypeScript and PHP remove. Validators whose format keeps letters (alphanumeric
        CNPJ, Mercosul plate) override this.
        """
        return re.sub(r"[^0-9]", "", value)

    def _mask(self, stripped: str) -> str:
        """Applies the document's canonical mask to an already-stripped value.

        Default: no mask. Validators with a mask override this and must return the
        input unchanged when it does not fit the mask (best-effort).
        """
        return stripped

    def _is_denied(self, value: str) -> bool:
        """Deny-list comparison is format-agnostic: both sides are sanitized first."""
        return self._in_list(value, self._deny_list)

    def _is_allowed(self, value: str) -> bool:
        """Allow-list comparison is format-agnostic: both sides are sanitized first."""
        return self._in_list(value, self._allow_list)

    def _in_list(self, value: str, entries: list[str]) -> bool:
        """True when a ``str`` entry of ``entries`` sanitizes to the same value as ``value``."""
        target = self._sanitize(value)
        return any(isinstance(e, str) and self._sanitize(e) == target for e in entries)
