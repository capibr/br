"""The CEP validator."""

from __future__ import annotations

import re

from capibr.core import AbstractValidatableDocument, ReasonCode, random_digits


class Cep(AbstractValidatableDocument):
    """Validates Brazilian CEP (Código de Endereçamento Postal) numbers.

    Format-only: a CEP is valid when exactly 8 digits remain once every other
    character is removed. There is no check digit. Use it as an object
    (``Cep(value).validate()``, with allow and deny lists) or through the module
    functions, which mirror the TypeScript helpers.
    """

    @staticmethod
    def generate(*, formatted: bool = False) -> str:
        """Generates a valid CEP (8 random digits), masked (00000-000) when ``formatted``."""
        value = random_digits(8)
        return Cep(value).format() if formatted else value

    def _document_name(self) -> str:
        return "cep"

    def _do_validate(self) -> ReasonCode | None:
        # A CEP has exactly 8 digits. This is a format check only: range and locality
        # rules belong to the consuming application, since Correios (ECT) may assign new
        # ranges after this release.
        return None if len(self._sanitize(self._raw)) == 8 else ReasonCode.WRONG_LENGTH

    def _mask(self, stripped: str) -> str:
        """Canonical CEP mask: 00000-000."""
        match = re.fullmatch(r"([0-9]{5})([0-9]{3})", stripped)
        return match.expand(r"\1-\2") if match else stripped
