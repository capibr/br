"""O validador, conversor e decodificador de boletos."""

from __future__ import annotations

import re
from dataclasses import dataclass
from datetime import date, timedelta
from typing import Literal

from capibr.core import (
    AbstractValidatableDocument,
    DocumentMeta,
    ReasonCode,
    random_digits,
    random_int,
)

BoletoType = Literal["bank", "collection"]
"""As duas famílias de boleto: cobrança bancária e arrecadação (concessionárias e tributos)."""

SEGMENTS: dict[str, str] = {
    "1": "Prefeituras",
    "2": "Saneamento",
    "3": "Energia Elétrica e Gás",
    "4": "Telecomunicações",
    "5": "Órgãos Governamentais",
    "6": "Carnes e Assemelhados ou demais",
    "7": "Multas de trânsito",
    "9": "Uso exclusivo do banco",
}
"""Os códigos de segmento da FEBRABAN na arrecadação (posição 2) e os seus nomes."""

SEGMENT_CODES = "12345679"
"""Os códigos de segmento que a FEBRABAN define (0 e 8 não são definidos)."""

VALUE_IDENTIFIERS = "6789"
"""Identificadores de valor (posição 3): 6 e 7 usam módulo 10, 8 e 9 usam módulo 11."""

BANK_CURRENCIES = "90"
"""Os códigos de moeda (posição 4) do bancário na FEBRABAN: 9 é o real e 0 é outra moeda (com
o valor em outra moeda, ou sem valor). Os demais dígitos não são definidos."""

BANK_FIRST_DIGITS = "012345679"
"""Primeiros dígitos sorteados para o código do banco: tudo menos o 8, que marca a arrecadação."""

FACTOR_BASE = date(2025, 2, 22)
"""O dia 1000 do ciclo do fator de vencimento que começou em 2025-02-22."""

LINE_47 = re.compile(
    r"([0-9]{5})([0-9]{5})([0-9]{5})([0-9]{6})([0-9]{5})([0-9]{6})([0-9])([0-9]{14})"
)
"""A linha digitável do boleto bancário, dividida nos grupos da sua máscara."""

LINE_48 = re.compile(r"([0-9]{11})([0-9])([0-9]{11})([0-9])([0-9]{11})([0-9])([0-9]{11})([0-9])")
"""A linha digitável da arrecadação, dividida nos quatro campos e nos seus DVs."""


@dataclass(frozen=True)
class BoletoInfo:
    """Tudo o que o próprio número diz de um boleto válido, como :meth:`Boleto.parse` devolve.

    Os campos espelham a interface ``BoletoInfo`` do TypeScript e a classe ``BoletoInfo``
    do PHP, em snake_case; :meth:`to_dict` dá as chaves em camelCase das outras
    linguagens (e de ``spec/``).
    """

    type: BoletoType
    """``bank`` (cobrança bancária) ou ``collection`` (concessionárias, tributos etc.)."""

    barcode: str
    """O código de barras de 44 dígitos."""

    digitable_line: str
    """A linha digitável, só os dígitos: 47 (bancário) ou 48 (arrecadação)."""

    bank_code: str | None
    """Bancário: o código do banco, de 3 dígitos (posições 1 a 3). None na arrecadação."""

    currency_code: str | None
    """Bancário: o código da moeda (posição 4): ``'9'`` é o real e ``'0'``, outra moeda; nenhum
    outro é válido. None na arrecadação."""

    due_factor: int | None
    """Bancário: o fator de vencimento (posições 6 a 9). None na arrecadação."""

    due_date: date | None
    """Bancário: a data de vencimento do fator no ciclo que começou em 2025-02-22.

    None quando o fator é menor que 1000 (0000 quer dizer sem vencimento) e na
    arrecadação.
    """

    amount_in_cents: int | None
    """O valor em centavos.

    Posições 10 a 19 no bancário; posições 5 a 15 na arrecadação quando o identificador
    de valor é 6 ou 8 (valor em reais); senão, None.
    """

    segment: int | None
    """Arrecadação: o segmento (posição 2). None no bancário."""

    segment_name: str | None
    """Arrecadação: o nome do segmento como a FEBRABAN o lista. None no bancário."""

    value_identifier: int | None
    """Arrecadação: o identificador de valor (posição 3: 6, 7, 8 ou 9). None no bancário."""

    free_field: str | None
    """Bancário: o campo livre do banco (posições 20 a 44). None na arrecadação."""

    def to_dict(self) -> dict[str, str | int | None]:
        """Todos os campos, com as chaves em camelCase do objeto TypeScript e de ``spec/``.

        A data de vencimento vem como ``YYYY-MM-DD``.
        """
        return {
            "type": self.type,
            "barcode": self.barcode,
            "digitableLine": self.digitable_line,
            "bankCode": self.bank_code,
            "currencyCode": self.currency_code,
            "dueFactor": self.due_factor,
            "dueDate": None if self.due_date is None else self.due_date.isoformat(),
            "amountInCents": self.amount_in_cents,
            "segment": self.segment,
            "segmentName": self.segment_name,
            "valueIdentifier": self.value_identifier,
            "freeField": self.free_field,
        }


class Boleto(AbstractValidatableDocument):
    """Valida, converte e decodifica boletos brasileiros.

    Bancário (cobrança, Carta-Circular 2.926 do Banco Central): código de barras de 44
    dígitos ou linha digitável de 47, com o código da moeda 9 (real) ou 0 (outra moeda) na
    posição 4, três DVs de campo em módulo 10 e um DV geral em módulo 11. Arrecadação
    (leiaute da FEBRABAN): código de barras de 44 dígitos começando com 8 ou linha
    digitável de 48, com DVs em módulo 10 ou 11 conforme o identificador de valor.
    """

    @staticmethod
    def generate(boleto_type: BoletoType = "bank", *, formatted: bool = False) -> str:
        """Gera um boleto válido e devolve a sua linha digitável.

        ``bank`` (47 dígitos, o padrão) ou ``collection`` (48 dígitos); com
        separadores quando ``formatted`` é verdadeiro. Lança :class:`ValueError` quando
        ``boleto_type`` não é um dos dois valores de :data:`BoletoType`.
        """
        if boleto_type == "bank":
            bank = BANK_FIRST_DIGITS[random_int(0, len(BANK_FIRST_DIGITS) - 1)]
            rest = random_digits(3, bank) + "9"
            tail = str(random_int(1000, 9999)) + random_digits(35)
            barcode = f"{rest}{_mod11_bank(rest + tail)}{tail}"
        elif boleto_type == "collection":
            head = (
                "8"
                + SEGMENT_CODES[random_int(0, len(SEGMENT_CODES) - 1)]
                + VALUE_IDENTIFIERS[random_int(0, len(VALUE_IDENTIFIERS) - 1)]
            )
            tail = random_digits(40)
            barcode = f"{head}{_collection_check_digit(head + tail)}{tail}"
        else:
            raise ValueError(f"Unknown boleto type: {boleto_type}")
        line = _line_of(barcode)
        return Boleto(line).format() if formatted else line

    def _document_name(self) -> str:
        return "boleto"

    def _do_validate(self) -> ReasonCode | None:
        value = self._sanitize(self._raw)
        length = len(value)

        if length not in (44, 47, 48):
            return ReasonCode.WRONG_LENGTH
        if _type_of(value) == "collection":
            # Linha digitável de 47 dígitos é só do bancário, e código de banco nunca usa o
            # 8 que identifica a arrecadação, então essa linha não vira código de barras.
            if (
                length == 47
                or value[0] != "8"
                or value[1] not in SEGMENT_CODES
                or value[2] not in VALUE_IDENTIFIERS
            ):
                return ReasonCode.INVALID_FORMAT
            if length == 48:
                for i in range(0, 48, 12):
                    if str(_field_check_digit(value, value[i : i + 11])) != value[i + 11]:
                        return ReasonCode.BAD_CHECK_DIGIT
        elif value[3] not in BANK_CURRENCIES:
            # A posição 4 do código de barras (e da linha digitável) é o código da moeda.
            return ReasonCode.INVALID_FORMAT
        elif length == 47:
            for start, end in ((0, 9), (10, 20), (21, 31)):
                if str(_mod10(value[start:end])) != value[end]:
                    return ReasonCode.BAD_CHECK_DIGIT

        return None if _general_check_digit_ok(_barcode_of(value)) else ReasonCode.BAD_CHECK_DIGIT

    def parse(self) -> BoletoInfo | None:
        """Decodifica o boleto: tipo, código de barras, linha, banco, vencimento, valor e segmento.

        Devolve None quando o valor não é um boleto válido. As listas de permissão e de
        bloqueio não são consultadas: aqui se lê o próprio número.
        """
        if self._do_validate() is not None:
            return None
        barcode = _barcode_of(self._sanitize(self._raw))
        digitable_line = _line_of(barcode)

        if barcode[0] == "8":
            identifier = int(barcode[2])
            return BoletoInfo(
                type="collection",
                barcode=barcode,
                digitable_line=digitable_line,
                bank_code=None,
                currency_code=None,
                due_factor=None,
                due_date=None,
                amount_in_cents=int(barcode[4:15]) if identifier % 2 == 0 else None,
                segment=int(barcode[1]),
                segment_name=SEGMENTS[barcode[1]],
                value_identifier=identifier,
                free_field=None,
            )

        due_factor = int(barcode[5:9])
        return BoletoInfo(
            type="bank",
            barcode=barcode,
            digitable_line=digitable_line,
            bank_code=barcode[0:3],
            currency_code=barcode[3],
            due_factor=due_factor,
            due_date=(
                None if due_factor < 1000 else FACTOR_BASE + timedelta(days=due_factor - 1000)
            ),
            amount_in_cents=int(barcode[9:19]),
            segment=None,
            segment_name=None,
            value_identifier=None,
            free_field=barcode[19:],
        )

    def to_barcode(self) -> str | None:
        """O código de barras de 44 dígitos, ou None quando o valor não é um boleto válido."""
        info = self.parse()
        return None if info is None else info.barcode

    def to_digitable_line(self) -> str | None:
        """A linha digitável (só os dígitos), ou None quando o valor não é um boleto válido."""
        info = self.parse()
        return None if info is None else info.digitable_line

    def _extract_meta(self, normalized: str) -> DocumentMeta:
        """A família do boleto."""
        return DocumentMeta(type=_type_of(normalized))

    def _mask(self, stripped: str) -> str:
        """Máscaras da linha digitável.

        ``00000.00000 00000.000000 00000.000000 0 00000000000000`` (bancário, 47 dígitos)
        e ``00000000000-0 00000000000-0 00000000000-0 00000000000-0`` (arrecadação, 48
        dígitos). O código de barras (44 dígitos) não tem máscara.
        """
        match = LINE_47.fullmatch(stripped)
        if match:
            return match.expand(r"\1.\2 \3.\4 \5.\6 \7 \8")
        match = LINE_48.fullmatch(stripped)
        return match.expand(r"\1-\2 \3-\4 \5-\6 \7-\8") if match else stripped


def _mod10(digits: str) -> int:
    """Dígito verificador de módulo 10.

    Pesos 2, 1, 2, 1, ... a partir do dígito mais à direita, somando os algarismos de
    cada produto, e 10 menos o resto da soma por 10 (0 quando o resto é 0).
    """
    total = 0
    weight = 2
    for digit in reversed(digits):
        product = int(digit) * weight
        total += product - 9 if product > 9 else product
        weight = 3 - weight
    rest = total % 10
    return 0 if rest == 0 else 10 - rest


def _sum11(digits: str) -> int:
    """Soma ponderada do módulo 11: pesos 2, 3, ..., 9 a partir da direita, e de novo 2."""
    total = 0
    weight = 2
    for digit in reversed(digits):
        total += int(digit) * weight
        weight = 2 if weight == 9 else weight + 1
    return total % 11


def _mod11_collection(digits: str) -> int:
    """Módulo 11 da arrecadação: 11 menos o resto, e 0 quando o resto é 0 ou 1."""
    rest = _sum11(digits)
    return 0 if rest < 2 else 11 - rest


def _mod11_bank(digits: str) -> int:
    """Módulo 11 do bancário (DV geral): 11 menos o resto, e 1 no lugar de 0, 10 ou 11."""
    rest = _sum11(digits)
    return 1 if rest < 2 else 11 - rest


def _type_of(value: str) -> BoletoType:
    """A família do boleto.

    Um valor que começa com 8 (o identificador de produto da arrecadação na FEBRABAN)
    ou que tem 48 dígitos é arrecadação; qualquer outro é bancário.
    """
    return "collection" if value.startswith("8") or len(value) == 48 else "bank"


def _field_check_digit(value: str, field: str) -> int:
    """Módulo 10 para os identificadores de valor 6 e 7, módulo 11 para 8 e 9."""
    return _mod10(field) if value[2] in ("6", "7") else _mod11_collection(field)


def _collection_check_digit(digits: str) -> int:
    """O DV geral de um código de barras de arrecadação, sobre os outros 43 dígitos."""
    return _field_check_digit(digits, digits)


def _general_check_digit_ok(barcode: str) -> bool:
    """Se o DV geral de um código de barras de 44 dígitos confere."""
    if barcode[0] == "8":
        return str(_collection_check_digit(barcode[0:3] + barcode[4:])) == barcode[3]
    return str(_mod11_bank(barcode[0:4] + barcode[5:])) == barcode[4]


def _barcode_of(value: str) -> str:
    """O código de barras de 44 dígitos de um código de barras ou linha digitável (47 ou 48)."""
    if len(value) == 47:
        return value[0:4] + value[32:] + value[4:9] + value[10:20] + value[21:31]
    if len(value) == 48:
        return value[0:11] + value[12:23] + value[24:35] + value[36:47]
    return value


def _line_of(barcode: str) -> str:
    """A linha digitável (só os dígitos) de um código de barras válido de 44 dígitos."""
    if barcode[0] == "8":
        line = ""
        for i in range(0, 44, 11):
            field = barcode[i : i + 11]
            line += f"{field}{_field_check_digit(barcode, field)}"
        return line
    field1 = barcode[0:4] + barcode[19:24]
    field2 = barcode[24:34]
    field3 = barcode[34:]
    return (
        f"{field1}{_mod10(field1)}{field2}{_mod10(field2)}{field3}{_mod10(field3)}" + barcode[4:19]
    )
