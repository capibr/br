"""O validador de PIS/PASEP/NIT."""

from __future__ import annotations

import re

from capibr.core import AbstractValidatableDocument, ReasonCode, random_digits

WEIGHTS: tuple[int, ...] = (3, 2, 9, 8, 7, 6, 5, 4, 3, 2)
"""Pesos dos 10 dígitos base, da esquerda para a direita."""


class Pis(AbstractValidatableDocument):
    """Valida números de PIS/PASEP/NIT (Programa de Integração Social).

    PIS, PASEP, NIT e NIS usam o mesmo número de 11 dígitos e o mesmo DV de módulo 11,
    então esta classe valida todos eles.
    """

    @staticmethod
    def generate(*, formatted: bool = False) -> str:
        """Gera um PIS/PASEP válido, com máscara (000.00000.00-0) se ``formatted`` é verdadeiro."""
        # 10 dígitos base sorteados, sem a sequência de dígitos iguais (reservada como inválida).
        base = random_digits(10)
        while _is_repeated(base):
            base = random_digits(10)

        value = f"{base}{_check_digit(base)}"
        return Pis(value).format() if formatted else value

    def _document_name(self) -> str:
        return "pis"

    def _do_validate(self) -> ReasonCode | None:
        digits = self._sanitize(self._raw)

        if len(digits) != 11:
            return ReasonCode.WRONG_LENGTH

        # A Caixa Econômica Federal nunca emite uma sequência de 11 dígitos iguais.
        if _is_repeated(digits):
            return ReasonCode.KNOWN_INVALID

        # O 11º dígito é o DV dos 10 primeiros.
        return None if digits[10] == str(_check_digit(digits)) else ReasonCode.BAD_CHECK_DIGIT

    def _mask(self, stripped: str) -> str:
        """Máscara canônica do PIS: 000.00000.00-0."""
        match = re.fullmatch(r"([0-9]{3})([0-9]{5})([0-9]{2})([0-9])", stripped)
        return match.expand(r"\1.\2.\3-\4") if match else stripped


def _check_digit(base: str) -> int:
    """DV de módulo 11 sobre os 10 dígitos base: 11 - resto, em que 10 e 11 dão 0."""
    total = sum(int(base[i]) * weight for i, weight in enumerate(WEIGHTS))
    dv = 11 - total % 11
    return 0 if dv in (10, 11) else dv


def _is_repeated(digits: str) -> bool:
    """Verdadeiro quando todos os caracteres de ``digits`` são iguais (000..., 111... etc.)."""
    return len(set(digits)) == 1
