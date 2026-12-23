"""The vehicle plate validator."""

from __future__ import annotations

import re
import string

from capibr.core import AbstractValidatableDocument, DocumentMeta, ReasonCode, random_int

LETTERS = string.ascii_uppercase
"""Letters a plate draws from, in the order the generator draws them."""

MERCOSUL = re.compile("[A-Z]{3}[0-9][A-Z][0-9]{2}")
"""Mercosul layout, LLLNLNN (as in BRA1A23)."""

OLD = re.compile("[A-Z]{3}[0-9]{4}")
"""Old layout, LLLNNNN (as in ABC1234, written ABC-1234)."""


class Placa(AbstractValidatableDocument):
    """Validates Brazilian vehicle plates in both layouts in use.

    - Mercosul: three letters, a digit, a letter and two digits (LLLNLNN, as in
      BRA1A23), written without a separator.
    - Old (the gray plate, still valid until the vehicle changes plates): three
      letters and four digits (LLLNNNN), written with a hyphen (ABC-1234).

    ``meta.pattern`` says which one a valid plate uses: ``'mercosul'`` or ``'old'``.
    """

    @staticmethod
    def generate(*, formatted: bool = False, old: bool = False) -> str:
        """Generates a valid plate.

        ``old`` uses the old layout (LLLNNNN), otherwise the Mercosul one (LLLNLNN).
        ``formatted`` writes an old plate with its hyphen (ABC-1234); a Mercosul
        plate has no separator, so it is the same either way.
        """
        plate = (
            _letter()
            + _letter()
            + _letter()
            + _digit()
            + (_digit() if old else _letter())
            + _digit()
            + _digit()
        )
        return Placa(plate).format() if formatted else plate

    def _document_name(self) -> str:
        return "placa"

    def _sanitize(self, value: str) -> str:
        """Uppercases ASCII letters and removes every character that is not A-Z or 0-9.

        A plate keeps its letters, so it cannot strip to digits only. ``str.upper()``
        would also change letters such as 'ß' and the dotless i, which TypeScript and PHP
        leave alone (and then remove).
        """
        upper = value.translate(str.maketrans(string.ascii_lowercase, LETTERS))
        return re.sub("[^A-Z0-9]", "", upper)

    def _do_validate(self) -> ReasonCode | None:
        value = self._sanitize(self._raw)

        # A plate has exactly 7 characters.
        if len(value) != 7:
            return ReasonCode.WRONG_LENGTH

        # Mercosul (LLLNLNN) or old (LLLNNNN) layout.
        if not MERCOSUL.fullmatch(value) and not OLD.fullmatch(value):
            return ReasonCode.INVALID_FORMAT

        return None

    def _extract_meta(self, normalized: str) -> DocumentMeta:
        """Layout of a valid plate in ``meta.pattern``: 'old' or 'mercosul'."""
        return DocumentMeta(pattern="old" if OLD.fullmatch(normalized) else "mercosul")

    def _mask(self, stripped: str) -> str:
        """The old plate is written with a hyphen (ABC-1234); the Mercosul plate has none."""
        match = re.fullmatch("([A-Z]{3})([0-9]{4})", stripped)
        return match.expand(r"\1-\2") if match else stripped


def _letter() -> str:
    """One letter from A to Z."""
    return LETTERS[random_int(0, 25)]


def _digit() -> str:
    """One digit from 0 to 9."""
    return str(random_int(0, 9))
