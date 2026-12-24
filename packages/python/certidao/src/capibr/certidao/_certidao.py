"""O validador da matrícula das certidões do registro civil."""

from __future__ import annotations

import time

from capibr.core import (
    AbstractValidatableDocument,
    DocumentMeta,
    ReasonCode,
    random_digits,
    random_int,
)

BOOK_TYPES: dict[str, str] = {
    "1": "birth",  # Livro A
    "2": "marriage",  # Livro B
    "3": "marriage",  # Livro B-Auxiliar
    "4": "death",  # Livro C
    "5": "stillbirth",  # Livro C-Auxiliar (natimorto)
    "7": "other",  # Livro E
}
"""Do dígito do tipo de livro (posição 15) para o tipo de certidão."""


class Certidao(AbstractValidatableDocument):
    """Valida a matrícula das certidões do registro civil brasileiro.

    As certidões de nascimento, casamento e óbito trazem o número nacional de 32
    dígitos do Provimento CNJ 63/2017, consolidado pelo Provimento 149/2023. Leiaute:
    CNS da serventia (6), acervo (2), RCPN (2), ano (4), tipo do livro (1), livro (5),
    folha (3), termo (7), D1 (1), D2 (1).

    Os dígitos verificadores usam módulo 11 com um passo x10: cada dígito é (soma
    ponderada x 10) % 11, em que resto 10 dá 1. Não confundir com o número de processo
    judicial de 20 dígitos nem com o CNM dos imóveis, que usam módulo 97.
    """

    @staticmethod
    def generate() -> str:
        """Gera uma matrícula válida de 32 dígitos, só para dados de teste.

        Um código de serventia sorteado, acervo 01, RCPN 55, um ano de 1976 até o ano
        corrente (pelo relógio, em UTC), um dos tipos de livro conhecidos, livro, folha e
        termo sorteados e então os dois dígitos verificadores. Não aponta para um registro
        real.
        """
        book_types = list(BOOK_TYPES)
        base = (
            random_digits(6)
            + "01"
            + "55"
            + str(random_int(1976, time.gmtime(time.time()).tm_year))
            + book_types[random_int(0, len(book_types) - 1)]
            + random_digits(5)
            + random_digits(3)
            + random_digits(7)
        )
        d1 = _check_digit(base, 31)
        return f"{base}{d1}{_check_digit(f'{base}{d1}', 32)}"

    def _document_name(self) -> str:
        return "certidao"

    def _do_validate(self) -> ReasonCode | None:
        digits = self._sanitize(self._raw)

        if len(digits) != 32:
            return ReasonCode.WRONG_LENGTH

        d1 = _check_digit(digits[:30], 31)
        d2 = _check_digit(digits[:31], 32)
        return None if digits[30:] == f"{d1}{d2}" else ReasonCode.BAD_CHECK_DIGIT

    def _extract_meta(self, normalized: str) -> DocumentMeta:
        """Tipo de certidão pelo dígito do tipo de livro (posição 15); None se não mapeado."""
        return DocumentMeta(type=BOOK_TYPES.get(normalized[14]))


def _check_digit(digits: str, start_weight: int) -> int:
    """DV de módulo 11 com passo x10, pesos decrescentes desde ``start_weight``; 10 dá 1."""
    dv = sum(int(d) * (start_weight - i) for i, d in enumerate(digits)) * 10 % 11
    return 1 if dv == 10 else dv
