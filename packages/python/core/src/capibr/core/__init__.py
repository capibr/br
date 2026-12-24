"""Base comum dos validadores da Capibr: ReasonCode, ValidationResult e a classe base.

A versão Python de ``@capibr/core`` (TypeScript) e ``capibr/core`` (PHP).
"""

from capibr.core._document import AbstractValidatableDocument, ValidatableDocument
from capibr.core._errors import ValidationError, ValidationException
from capibr.core._random import RandomSource, random_digits, random_int, use_source
from capibr.core._reason import ReasonCode
from capibr.core._result import DocumentMeta, ValidationResult
from capibr.core._uf import UFS, normalize_uf

__all__ = [
    "UFS",
    "AbstractValidatableDocument",
    "DocumentMeta",
    "RandomSource",
    "ReasonCode",
    "ValidatableDocument",
    "ValidationError",
    "ValidationException",
    "ValidationResult",
    "normalize_uf",
    "random_digits",
    "random_int",
    "use_source",
]
