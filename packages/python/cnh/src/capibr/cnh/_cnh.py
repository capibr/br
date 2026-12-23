"""O validador de CNH."""

from __future__ import annotations

from capibr.core import AbstractValidatableDocument, ReasonCode, random_digits


class Cnh(AbstractValidatableDocument):
    """Valida o número de registro da CNH (Carteira Nacional de Habilitação).

    O número tem 9 dígitos base e 2 dígitos verificadores, os dois sobre os 9 da base:

    1. DV1: soma ponderada com pesos de 9 a 1, módulo 11. Resto 10 dá 0 e marca que o
       DV1 estourou.
    2. DV2: soma ponderada com pesos de 1 a 9, módulo 11. Se o DV1 estourou, subtrai 2,
       somando 11 a um resultado negativo (então 0 vira 9 e 1 vira 10). Resultado 10
       dá 0.

    A CNH não tem máscara canônica: ``format()`` devolve os dígitos.
    """

    @staticmethod
    def generate() -> str:
        """Gera um número de registro de CNH válido (11 dígitos, sem máscara)."""
        # Uma base de um dígito repetido nove vezes dá esse dígito onze vezes, que a
        # validação recusa como known_invalid, então é sorteada de novo.
        base = random_digits(9)
        while _is_repeated(base):
            base = random_digits(9)
        return base + _check_digits(base)

    def _document_name(self) -> str:
        return "cnh"

    def _do_validate(self) -> ReasonCode | None:
        digits = self._sanitize(self._raw)

        if len(digits) != 11:
            return ReasonCode.WRONG_LENGTH

        # O órgão emissor não usa número feito de um só dígito repetido.
        if _is_repeated(digits):
            return ReasonCode.KNOWN_INVALID

        return None if digits[9:] == _check_digits(digits) else ReasonCode.BAD_CHECK_DIGIT


def _check_digits(digits: str) -> str:
    """Os dois DVs dos 9 primeiros dígitos de ``digits`` (a base), como texto."""
    sum1 = 0
    sum2 = 0
    for i in range(9):
        digit = int(digits[i])
        sum1 += digit * (9 - i)
        sum2 += digit * (i + 1)

    dv1 = sum1 % 11
    dv2 = sum2 % 11
    if dv1 == 10:
        dv1 = 0
        # Subtrai 2, somando 11 quando o resultado é negativo: o mesmo que (dv2 + 9) % 11
        # para um resto de 0 a 10.
        dv2 = (dv2 + 9) % 11
    if dv2 == 10:
        dv2 = 0

    return f"{dv1}{dv2}"


def _is_repeated(digits: str) -> bool:
    """Verdadeiro quando todos os caracteres de ``digits`` são iguais (000..., 111... etc.)."""
    return len(set(digits)) == 1
