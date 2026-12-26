"""O validador de número de cartão de pagamento."""

from __future__ import annotations

import re
from typing import Literal

from capibr.core import (
    AbstractValidatableDocument,
    DocumentMeta,
    ReasonCode,
    random_digits,
    random_int,
)

CardBrand = Literal["visa", "mastercard", "amex", "elo", "hipercard"]
"""As bandeiras que :meth:`PaymentCard.generate` sabe gerar."""

BRAND_RULES: tuple[tuple[str, tuple[re.Pattern[str], ...]], ...] = (
    (
        "elo",
        (
            re.compile("401178|401179|431274|438935|451416|457393|457631|457632|504175"),
            re.compile("627780|636297|636368"),
            re.compile("506699|5067[0-6][0-9]|50677[0-8]"),
            re.compile("509"),
            re.compile("65003[1-3]|65003[5-9]|6500[45][0-9]"),
            re.compile("65040[5-9]|6504[1-3][0-9]|65048[5-9]|65049[0-9]|6505[0-2][0-9]|65053[0-8]"),
            re.compile(
                "65054[1-9]|6505[5-8][0-9]|65059[0-8]|6507[0-6][0-9]|65077[0-8]|65081[0-9]"
                "|6508[2-8][0-9]"
            ),
            re.compile("65165[2-9]|6516[6-7][0-9]|65500[0-9]|6550[1-4][0-9]|65505[0-8]"),
        ),
    ),
    (
        "hipercard",
        (re.compile("384100|384140|384160|606282|637095|637568|637599|637609|637612"),),
    ),
    ("amex", (re.compile("3[47]"),)),
    ("visa", (re.compile("4"),)),
    ("mastercard", (re.compile("5[1-5]|222[1-9]|22[3-9][0-9]|2[3-6]|27[01][0-9]|2720"),)),
)
"""Detecção da bandeira pelo BIN, avaliada em ordem, cada padrão casado no início.

Elo e Hipercard vêm antes de Visa, Mastercard e Amex porque as suas faixas começam
com 4, 5 ou 6 e ficariam encobertas. Os padrões só veem um número já validado (8
dígitos ou mais), então cada faixa é escrita com o mínimo de dígitos que a distingue:
'509' vale por 509000-509999 e '2[3-6]' por 2300-2699.
"""

DOUBLED: tuple[int, ...] = (0, 2, 4, 6, 8, 1, 3, 5, 7, 9)
"""O valor dobrado de cada dígito no Luhn: 2 x d, menos 9 quando passa de 9."""

GENERATE_BRANDS: dict[str, tuple[tuple[str, ...], int]] = {
    "visa": (("47", "48", "49"), 16),
    "mastercard": (("51", "52", "53", "54"), 16),
    "amex": (("34", "37"), 15),
    "elo": (("636368", "504175", "627780"), 16),
    "hipercard": (("606282", "637095"), 16),
}
"""O leiaute do gerador por bandeira: os prefixos de BIN e o tamanho total.

Os prefixos são escolhidos para que as regras de BIN sempre detectem a bandeira
pretendida (nenhum prefixo Visa cai numa faixa Elo, e nenhum prefixo é um só dígito
repetido).
"""


class PaymentCard(AbstractValidatableDocument):
    """Valida números de cartão de pagamento (PAN) pelo algoritmo de Luhn (módulo 10, ISO/IEC 7812).

    A validação confere só a integridade: prova que o número é bem formado e passa no
    dígito verificador, não que o cartão existe, está ativo ou foi emitido.
    ``meta.brand`` é uma dedução pelo BIN, sem garantia, que pode envelhecer quando os
    emissores mudam as faixas; não conte com ela para autorizar pagamentos.
    """

    @staticmethod
    def generate(brand: CardBrand = "visa", *, formatted: bool = False) -> str:
        """Gera um número de cartão de teste que passa no Luhn e cujo BIN é o de ``brand``.

        Só para dados de teste: não é um cartão real. ``formatted`` agrupa os dígitos
        como impressos no cartão. Lança :class:`ValueError` quando ``brand`` não é um
        dos valores de :data:`CardBrand`.
        """
        layout = GENERATE_BRANDS.get(brand) if isinstance(brand, str) else None
        if layout is None:
            raise ValueError(f"Unknown card brand: {brand}")

        prefixes, length = layout
        body = random_digits(length - 1, prefixes[random_int(0, len(prefixes) - 1)])
        value = f"{body}{_luhn_digit(body)}"
        return PaymentCard(value).format() if formatted else value

    def _document_name(self) -> str:
        return "payment-card"

    def _do_validate(self) -> ReasonCode | None:
        digits = self._sanitize(self._raw)

        # A ISO/IEC 7812 permite de 8 a 19 dígitos.
        if not 8 <= len(digits) <= 19:
            return ReasonCode.WRONG_LENGTH

        # Um só dígito repetido (todos zeros, por exemplo) pode passar no Luhn, mas nunca
        # é um PAN real, como nos outros validadores de documento.
        if len(set(digits)) == 1:
            return ReasonCode.KNOWN_INVALID

        return None if _luhn_sum(digits) % 10 == 0 else ReasonCode.BAD_CHECK_DIGIT

    def _mask(self, stripped: str) -> str:
        """Agrupa os dígitos do jeito que são impressos no cartão.

        4-6-5 para um American Express de 15 dígitos (34, 37), 4-6-4 para um Diners
        Club de 14 dígitos (30, 36, 38) e grupos de quatro para qualquer outro de 12 a
        19 dígitos. Valores mais curtos ou mais longos voltam intactos.
        """
        if re.fullmatch("3[47][0-9]{13}|3[068][0-9]{12}", stripped):
            return f"{stripped[:4]} {stripped[4:10]} {stripped[10:]}"
        if re.fullmatch("[0-9]{12,19}", stripped):
            return " ".join(re.findall("[0-9]{1,4}", stripped))
        return stripped

    def _extract_meta(self, normalized: str) -> DocumentMeta:
        """Bandeira deduzida do BIN, sem garantia; ``brand`` é None quando nenhuma regra casa."""
        for brand, patterns in BRAND_RULES:
            if any(pattern.match(normalized) for pattern in patterns):
                return DocumentMeta(brand=brand)
        return DocumentMeta()


def _luhn_digit(body: str) -> int:
    """O dígito verificador que, depois de ``body``, faz o número passar no Luhn.

    Um 0 no fim faz as vezes do dígito verificador: não soma nada e desloca a dobra
    para os dígitos de ``body`` como o dígito verificador deslocará.
    """
    return (10 - _luhn_sum(f"{body}0") % 10) % 10


def _luhn_sum(digits: str) -> int:
    """Soma ponderada do Luhn a partir do dígito mais à direita, dobrando um sim, um não.

    O dígito mais à direita (o verificador) fica como está, o anterior é dobrado e
    assim por diante; um dígito dobrado acima de 9 perde 9 (veja :data:`DOUBLED`).
    """
    return sum(
        DOUBLED[int(char)] if i % 2 else int(char) for i, char in enumerate(reversed(digits))
    )
