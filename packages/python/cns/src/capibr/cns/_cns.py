"""O validador de CNS."""

from __future__ import annotations

import re

from capibr.core import (
    AbstractValidatableDocument,
    DocumentMeta,
    ReasonCode,
    random_digits,
    random_int,
)


class Cns(AbstractValidatableDocument):
    """Valida números de CNS (Cartão Nacional de Saúde).

    Segue a rotina do Ministério da Saúde: o cartão que começa com 1 ou 2 é definitivo
    e derivado de um PIS; o que começa com 7, 8 ou 9 é provisório e só precisa que a
    soma ponderada seja divisível por 11.
    """

    @staticmethod
    def generate(*, formatted: bool = False) -> str:
        """Gera um CNS válido (do tipo provisório, começando com 7, 8 ou 9).

        O cartão provisório só exige que a soma ponderada (pesos de 15 a 1) seja
        divisível por 11, então os 14 primeiros dígitos são sorteados e o último é
        calculado; quando nenhum dígito fecha a soma, sorteia de novo. ``formatted``
        devolve com máscara (000 0000 0000 0000).
        """
        while True:
            head = random_digits(14, str(random_int(7, 9)))
            # O 15º peso é 1, então o último dígito tem de deixar o total divisível por 11.
            last = (11 - _weighted_sum(head) % 11) % 11
            if last < 10:
                value = f"{head}{last}"
                return Cns(value).format() if formatted else value
            # Não existe último dígito 10: sorteia de novo.

    def _document_name(self) -> str:
        return "cns"

    def _do_validate(self) -> ReasonCode | None:
        digits = self._sanitize(self._raw)

        if len(digits) != 15:
            return ReasonCode.WRONG_LENGTH

        first = digits[0]

        # Definitivo (1 ou 2): montado do PIS nos 11 primeiros dígitos (pesos de 15 a
        # 5). DV = 11 - resto, com as regras do Ministério da Saúde:
        #   - DV 11 vira 0, sufixo '000';
        #   - DV 10: soma 2 à soma, DV = 11 - novo resto, sufixo '001';
        #   - nos outros casos, sufixo '000'.
        if first in ("1", "2"):
            pis = digits[:11]
            total = _weighted_sum(pis)
            dv = 11 - total % 11
            if dv == 11:
                expected = f"{pis}0000"
            elif dv == 10:
                total += 2
                dv = 11 - total % 11
                expected = f"{pis}001{dv}"
            else:
                expected = f"{pis}000{dv}"
            return None if digits == expected else ReasonCode.BAD_CHECK_DIGIT

        # Provisório (7, 8 ou 9): a soma ponderada (pesos de 15 a 1) tem de ser divisível por 11.
        if first in ("7", "8", "9"):
            return None if _weighted_sum(digits) % 11 == 0 else ReasonCode.BAD_CHECK_DIGIT

        # Qualquer outro primeiro dígito está fora das faixas do CNS.
        return ReasonCode.INVALID_FORMAT

    def _extract_meta(self, normalized: str) -> DocumentMeta:
        """Tipo do CNS pelo primeiro dígito: 1 e 2 definitivo; 7, 8 e 9 provisório."""
        return DocumentMeta(type="definitive" if normalized[0] in ("1", "2") else "provisional")

    def _mask(self, stripped: str) -> str:
        """Máscara canônica do CNS: 000 0000 0000 0000."""
        match = re.fullmatch("([0-9]{3})([0-9]{4})([0-9]{4})([0-9]{4})", stripped)
        return match.expand(r"\1 \2 \3 \4") if match else stripped


def _weighted_sum(digits: str) -> int:
    """Soma de cada dígito de ``digits`` vezes o seu peso, de 15 para baixo."""
    return sum(int(d) * (15 - i) for i, d in enumerate(digits))
