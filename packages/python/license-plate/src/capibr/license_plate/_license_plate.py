"""O validador de placas de veículo."""

from __future__ import annotations

import re
import string

from capibr.core import AbstractValidatableDocument, DocumentMeta, ReasonCode, random_int

LETTERS = string.ascii_uppercase
"""As letras de uma placa, na ordem em que o gerador as sorteia."""

MERCOSUL = re.compile("[A-Z]{3}[0-9][A-Z][0-9]{2}")
"""Padrão Mercosul, LLLNLNN (como em BRA1A23)."""

OLD = re.compile("[A-Z]{3}[0-9]{4}")
"""Padrão antigo, LLLNNNN (como em ABC1234, escrita ABC-1234)."""


class LicensePlate(AbstractValidatableDocument):
    """Valida placas de veículos brasileiros nos dois padrões em uso.

    - Mercosul: três letras, um dígito, uma letra e dois dígitos (LLLNLNN, como em
      BRA1A23), escrita sem separador.
    - Antigo (a placa cinza, válida até o veículo trocar de placa): três letras e
      quatro dígitos (LLLNNNN), escrita com hífen (ABC-1234).

    ``meta.pattern`` diz qual padrão uma placa válida usa: ``'mercosul'`` ou ``'old'``.
    """

    @staticmethod
    def generate(*, formatted: bool = False, old: bool = False) -> str:
        """Gera uma placa válida.

        ``old`` usa o padrão antigo (LLLNNNN); sem ele, o Mercosul (LLLNLNN).
        ``formatted`` escreve a placa antiga com o hífen (ABC-1234); a placa Mercosul
        não tem separador, então sai igual de qualquer jeito.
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
        return LicensePlate(plate).format() if formatted else plate

    def _document_name(self) -> str:
        return "license-plate"

    def _sanitize(self, value: str) -> str:
        """Passa as letras ASCII para maiúsculas e remove tudo o que não é A-Z ou 0-9.

        A placa mantém as letras, então não basta ficar só com os dígitos.
        ``str.upper()`` também mudaria letras como 'ß' e o i sem pingo, que o TypeScript
        e o PHP deixam como estão (e depois removem).
        """
        upper = value.translate(str.maketrans(string.ascii_lowercase, LETTERS))
        return re.sub("[^A-Z0-9]", "", upper)

    def _do_validate(self) -> ReasonCode | None:
        value = self._sanitize(self._raw)

        if len(value) != 7:
            return ReasonCode.WRONG_LENGTH

        if not MERCOSUL.fullmatch(value) and not OLD.fullmatch(value):
            return ReasonCode.INVALID_FORMAT

        return None

    def _extract_meta(self, normalized: str) -> DocumentMeta:
        """O padrão de uma placa válida em ``meta.pattern``: 'old' ou 'mercosul'."""
        return DocumentMeta(pattern="old" if OLD.fullmatch(normalized) else "mercosul")

    def _mask(self, stripped: str) -> str:
        """A placa antiga é escrita com hífen (ABC-1234); a Mercosul não tem."""
        match = re.fullmatch("([A-Z]{3})([0-9]{4})", stripped)
        return match.expand(r"\1-\2") if match else stripped


def _letter() -> str:
    """Uma letra de A a Z."""
    return LETTERS[random_int(0, 25)]


def _digit() -> str:
    """Um dígito de 0 a 9."""
    return str(random_int(0, 9))
