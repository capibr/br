"""The boleto validator, converter and decoder."""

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

BoletoType = Literal["bancario", "arrecadacao"]
"""The two boleto families: bank collection (cobrança) and utility/tax collection (arrecadação)."""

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
"""FEBRABAN segment codes of arrecadação (position 2) and their names."""

SEGMENT_CODES = "12345679"
"""The segment codes FEBRABAN defines (0 and 8 are not defined)."""

VALUE_IDENTIFIERS = "6789"
"""Value identifiers (position 3): 6 and 7 use module 10, 8 and 9 use module 11."""

BANK_FIRST_DIGITS = "012345679"
"""First digits the generator draws for a bank code: anything but 8, which marks arrecadação."""

FACTOR_BASE = date(2025, 2, 22)
"""Day 1000 of the due-date factor cycle that started on 2025-02-22."""

LINE_47 = re.compile(
    r"([0-9]{5})([0-9]{5})([0-9]{5})([0-9]{6})([0-9]{5})([0-9]{6})([0-9])([0-9]{14})"
)
"""The bancário typeable line, split into the groups of its mask."""

LINE_48 = re.compile(r"([0-9]{11})([0-9])([0-9]{11})([0-9])([0-9]{11})([0-9])([0-9]{11})([0-9])")
"""The arrecadação typeable line, split into its four fields and their check digits."""


@dataclass(frozen=True)
class BoletoInfo:
    """Everything the number itself says about a valid boleto, as :meth:`Boleto.parse` returns it.

    The fields mirror the TypeScript ``BoletoInfo`` interface and the PHP ``BoletoInfo``
    class, in snake_case; :meth:`to_dict` gives the camelCase keys the other languages
    (and ``spec/``) use.
    """

    type: BoletoType
    """``bancario`` (bank collection) or ``arrecadacao`` (utilities, taxes and agreements)."""

    barcode: str
    """The 44-digit barcode."""

    linha_digitavel: str
    """The typeable line, digits only: 47 digits (bancário) or 48 (arrecadação)."""

    bank_code: str | None
    """Bancário: the 3-digit bank code (barcode positions 1 to 3). None for arrecadação."""

    currency_code: str | None
    """Bancário: the currency code (position 4, 9 is the real). None for arrecadação."""

    due_factor: int | None
    """Bancário: the due-date factor (positions 6 to 9). None for arrecadação."""

    due_date: date | None
    """Bancário: the due date of the factor in the cycle that started on 2025-02-22.

    None when the factor is below 1000 (0000 means no due date) and for arrecadação.
    """

    amount_in_cents: int | None
    """The amount in cents.

    Positions 10 to 19 for bancário; positions 5 to 15 for arrecadação when the value
    identifier is 6 or 8 (an amount in reais), else None.
    """

    segment: int | None
    """Arrecadação: the segment (position 2). None for bancário."""

    segment_name: str | None
    """Arrecadação: the segment name as FEBRABAN lists it. None for bancário."""

    value_identifier: int | None
    """Arrecadação: the value identifier (position 3: 6, 7, 8 or 9). None for bancário."""

    free_field: str | None
    """Bancário: the free field of the bank (positions 20 to 44). None for arrecadação."""

    def to_dict(self) -> dict[str, str | int | None]:
        """Every field, under the camelCase key the TypeScript object and ``spec/`` use.

        The due date comes as ``YYYY-MM-DD``.
        """
        return {
            "type": self.type,
            "barcode": self.barcode,
            "linhaDigitavel": self.linha_digitavel,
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
    """Validates, converts and decodes Brazilian boletos.

    Bancário (bank collection, Banco Central Carta-Circular 2.926): a 44-digit barcode or
    a 47-digit typeable line (linha digitável), with three module 10 field check digits
    and a module 11 general check digit. Arrecadação (FEBRABAN collection layout): a
    44-digit barcode starting with 8 or a 48-digit typeable line, with module 10 or 11
    check digits chosen by the value identifier.
    """

    @staticmethod
    def generate(boleto_type: BoletoType = "bancario", *, formatted: bool = False) -> str:
        """Generates a valid boleto and returns its typeable line.

        ``bancario`` (47 digits, the default) or ``arrecadacao`` (48 digits); with
        separators when ``formatted`` is true. Raises :class:`ValueError` when
        ``boleto_type`` is not one of the two :data:`BoletoType` values.
        """
        if boleto_type == "bancario":
            bank = BANK_FIRST_DIGITS[random_int(0, len(BANK_FIRST_DIGITS) - 1)]
            rest = random_digits(3, bank) + "9"
            tail = str(random_int(1000, 9999)) + random_digits(35)
            barcode = f"{rest}{_mod11_bancario(rest + tail)}{tail}"
        elif boleto_type == "arrecadacao":
            head = (
                "8"
                + SEGMENT_CODES[random_int(0, len(SEGMENT_CODES) - 1)]
                + VALUE_IDENTIFIERS[random_int(0, len(VALUE_IDENTIFIERS) - 1)]
            )
            tail = random_digits(40)
            barcode = f"{head}{_arrecadacao_check_digit(head + tail)}{tail}"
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
        if _type_of(value) == "arrecadacao":
            # A typeable line of 47 digits is bancário only, and a bank code never takes
            # the 8 that identifies arrecadação, so such a line cannot convert to a barcode.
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
        elif length == 47:
            for start, end in ((0, 9), (10, 20), (21, 31)):
                if str(_mod10(value[start:end])) != value[end]:
                    return ReasonCode.BAD_CHECK_DIGIT

        return None if _general_check_digit_ok(_barcode_of(value)) else ReasonCode.BAD_CHECK_DIGIT

    def parse(self) -> BoletoInfo | None:
        """Decodes the boleto: type, barcode, typeable line, bank, due date, amount and segment.

        Returns None when the value is not a valid boleto. The allow and deny lists are
        not consulted: this reads the number itself.
        """
        if self._do_validate() is not None:
            return None
        barcode = _barcode_of(self._sanitize(self._raw))
        linha_digitavel = _line_of(barcode)

        if barcode[0] == "8":
            identifier = int(barcode[2])
            return BoletoInfo(
                type="arrecadacao",
                barcode=barcode,
                linha_digitavel=linha_digitavel,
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
            type="bancario",
            barcode=barcode,
            linha_digitavel=linha_digitavel,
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
        """The 44-digit barcode, or None when the value is not a valid boleto."""
        info = self.parse()
        return None if info is None else info.barcode

    def to_linha_digitavel(self) -> str | None:
        """The typeable line (digits only), or None when the value is not a valid boleto."""
        info = self.parse()
        return None if info is None else info.linha_digitavel

    def _extract_meta(self, normalized: str) -> DocumentMeta:
        """The boleto family."""
        return DocumentMeta(type=_type_of(normalized))

    def _mask(self, stripped: str) -> str:
        """Masks of the typeable line.

        ``00000.00000 00000.000000 00000.000000 0 00000000000000`` (bancário, 47 digits)
        and ``00000000000-0 00000000000-0 00000000000-0 00000000000-0`` (arrecadação, 48
        digits). A barcode (44 digits) has no mask.
        """
        match = LINE_47.fullmatch(stripped)
        if match:
            return match.expand(r"\1.\2 \3.\4 \5.\6 \7 \8")
        match = LINE_48.fullmatch(stripped)
        return match.expand(r"\1-\2 \3-\4 \5-\6 \7-\8") if match else stripped


def _mod10(digits: str) -> int:
    """Module 10 check digit.

    Weights 2, 1, 2, 1, ... from the rightmost digit, the digits of each product added
    up, and 10 minus the remainder of the sum by 10 (0 when it is 0).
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
    """Weighted sum of module 11: weights 2, 3, ..., 9 from the rightmost digit, then 2 again."""
    total = 0
    weight = 2
    for digit in reversed(digits):
        total += int(digit) * weight
        weight = 2 if weight == 9 else weight + 1
    return total % 11


def _mod11_arrecadacao(digits: str) -> int:
    """Arrecadação module 11: 11 minus the remainder, 0 when the remainder is 0 or 1."""
    rest = _sum11(digits)
    return 0 if rest < 2 else 11 - rest


def _mod11_bancario(digits: str) -> int:
    """Bancário module 11 (general check digit): 11 minus the remainder, 1 for 0, 10 or 11."""
    rest = _sum11(digits)
    return 1 if rest < 2 else 11 - rest


def _type_of(value: str) -> BoletoType:
    """The boleto family.

    A value that starts with 8 (the FEBRABAN product identifier of arrecadação) or has
    48 digits is arrecadação, anything else is bancário.
    """
    return "arrecadacao" if value.startswith("8") or len(value) == 48 else "bancario"


def _field_check_digit(value: str, field: str) -> int:
    """Module 10 for value identifiers 6 and 7, module 11 for 8 and 9."""
    return _mod10(field) if value[2] in ("6", "7") else _mod11_arrecadacao(field)


def _arrecadacao_check_digit(digits: str) -> int:
    """The general check digit of an arrecadação barcode, over its 43 other digits."""
    return _field_check_digit(digits, digits)


def _general_check_digit_ok(barcode: str) -> bool:
    """Whether the general check digit of a 44-digit barcode verifies."""
    if barcode[0] == "8":
        return str(_arrecadacao_check_digit(barcode[0:3] + barcode[4:])) == barcode[3]
    return str(_mod11_bancario(barcode[0:4] + barcode[5:])) == barcode[4]


def _barcode_of(value: str) -> str:
    """The 44-digit barcode of a barcode or typeable line (47 or 48 digits)."""
    if len(value) == 47:
        return value[0:4] + value[32:] + value[4:9] + value[10:20] + value[21:31]
    if len(value) == 48:
        return value[0:11] + value[12:23] + value[24:35] + value[36:47]
    return value


def _line_of(barcode: str) -> str:
    """The typeable line (digits only) of a valid 44-digit barcode."""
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
