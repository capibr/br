"""O validador de RENAVAM."""

from __future__ import annotations

from capibr.core import AbstractValidatableDocument, ReasonCode, random_digits

WEIGHTS: tuple[int, ...] = (3, 2, 9, 8, 7, 6, 5, 4, 3, 2)
"""Pesos dos 10 dígitos base, da esquerda para a direita (2, 3, ..., 9, 2, 3 a partir do último)."""


class Renavam(AbstractValidatableDocument):
    """Valida números de RENAVAM (Registro Nacional de Veículos Automotores).

    O número tem 10 dígitos base e 1 dígito verificador: a soma ponderada da base
    (pesos 2, 3, 4, 5, 6, 7, 8, 9, 2, 3 do último dígito da base ao primeiro), e então
    11 menos a soma módulo 11; resultado 10 ou 11 dá 0.

    O RENAVAM não tem máscara canônica: ``format()`` devolve os dígitos.
    """

    @staticmethod
    def generate() -> str:
        """Gera um RENAVAM válido (11 dígitos, sem máscara).

        O TypeScript e o PHP aceitam uma opção ``formatted`` que não muda nada; sem
        máscara a aplicar, o gerador em Python não recebe argumento, como o da CNH.
        """
        base = random_digits(10)
        while _is_repeated(base):
            base = random_digits(10)
        return f"{base}{_check_digit(base)}"

    def _document_name(self) -> str:
        return "renavam"

    def _do_validate(self) -> ReasonCode | None:
        digits = self._sanitize(self._raw)

        if len(digits) != 11:
            return ReasonCode.WRONG_LENGTH

        # O registro nacional não atribui número feito de um só dígito repetido.
        if _is_repeated(digits):
            return ReasonCode.KNOWN_INVALID

        return None if digits[10] == str(_check_digit(digits)) else ReasonCode.BAD_CHECK_DIGIT


def _check_digit(digits: str) -> int:
    """DV dos 10 primeiros dígitos de ``digits`` (a base); os dígitos seguintes são ignorados."""
    total = sum(int(digits[i]) * weight for i, weight in enumerate(WEIGHTS))
    dv = 11 - total % 11
    return 0 if dv >= 10 else dv


def _is_repeated(digits: str) -> bool:
    """Verdadeiro quando todos os caracteres de ``digits`` são iguais (000..., 111... etc.)."""
    return len(set(digits)) == 1
