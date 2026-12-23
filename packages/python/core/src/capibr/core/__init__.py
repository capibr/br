"""Shared base of the Capibr validators: ReasonCode, ValidationResult and the document base class.

The Python counterpart of ``@capibr/core`` (TypeScript) and ``capibr/core`` (PHP).
"""

from capibr.core._document import AbstractValidatableDocument, ValidatableDocument
from capibr.core._errors import ValidationError, ValidationException
from capibr.core._random import RandomSource, random_digits, random_int, use_source
from capibr.core._reason import ReasonCode
from capibr.core._result import DocumentMeta, ValidationResult

__all__ = [
    "AbstractValidatableDocument",
    "DocumentMeta",
    "RandomSource",
    "ReasonCode",
    "ValidatableDocument",
    "ValidationError",
    "ValidationException",
    "ValidationResult",
    "random_digits",
    "random_int",
    "use_source",
]
