from __future__ import annotations

import re
from collections.abc import Callable, Iterator
from datetime import date
from typing import Any, cast

import pytest

from capibr import boleto
from capibr.boleto import (
    Boleto,
    BoletoInfo,
    DocumentMeta,
    ReasonCode,
    ValidationError,
    ValidationResult,
)
from capibr.boleto._boleto import (
    BANK_CURRENCIES,
    BANK_FIRST_DIGITS,
    FACTOR_BASE,
    SEGMENT_CODES,
    SEGMENTS,
    VALUE_IDENTIFIERS,
)
from capibr.core import use_source

# Exemplo resolvido do Santander (Cash Management, Código de Barras, Cobrança, v36).
SANTANDER = "033990282.7 0335666124.3 5780020101.4 8 20460000027371"
SANTANDER_LINE = "03399028270335666124357800201014820460000027371"
SANTANDER_BARCODE = "03398204600000273719028203356661245780020101"
# Exemplo resolvido do Bradesco (Manual 4008.524.0121, v17).
BRADESCO_LINE = "23790.03102 40031.772003 28009.527905 7 10010000000000"


@pytest.fixture(autouse=True)
def _restore_source() -> Iterator[None]:
    yield
    use_source(None)


def LOWEST(minimum: int, _maximum: int) -> int:  # noqa: N802
    return minimum


def HIGHEST(_minimum: int, maximum: int) -> int:  # noqa: N802
    return maximum


def identifier_source(index: int, other: Callable[[int, int], int]) -> Callable[[int, int], int]:
    """Sorteia ``index`` para o identificador de valor (faixa de 0 a 3) e ``other`` para o resto."""

    def source(minimum: int, maximum: int) -> int:
        return index if maximum == 3 else other(minimum, maximum)

    return source


def reason(value: str) -> ReasonCode | None:
    return Boleto(value).validate().reason


def test_accepts_only_the_currency_codes_9_and_0_in_a_bank_boleto() -> None:
    other = Boleto("34101150000000123451090000000000000000000001")
    assert other.is_valid()
    info = other.parse()
    assert info is not None
    assert info.currency_code == "0"
    assert Boleto("34101090070000000000000000000018115000000012345").is_valid()
    # Mesmos campos com as moedas 1, 5 e 3: os dígitos verificadores conferem, a moeda não.
    assert reason("23719204600000273719028203356661245780020101") is ReasonCode.INVALID_FORMAT
    assert reason("23756204600000273719028203356661245780020101") is ReasonCode.INVALID_FORMAT
    assert reason("23739028200335666124357800201014220460000027371") is ReasonCode.INVALID_FORMAT


def test_constants() -> None:
    assert SEGMENT_CODES == "12345679"
    assert VALUE_IDENTIFIERS == "6789"
    assert BANK_FIRST_DIGITS == "012345679"
    assert BANK_CURRENCIES == "90"
    assert date(2025, 2, 22) == FACTOR_BASE
    assert SEGMENTS == {
        "1": "Prefeituras",
        "2": "Saneamento",
        "3": "Energia Elétrica e Gás",
        "4": "Telecomunicações",
        "5": "Órgãos Governamentais",
        "6": "Carnes e Assemelhados ou demais",
        "7": "Multas de trânsito",
        "9": "Uso exclusivo do banco",
    }


def test_validates_the_banks_worked_examples() -> None:
    assert Boleto(SANTANDER_LINE).is_valid()
    assert Boleto(SANTANDER_BARCODE).is_valid()
    assert Boleto(BRADESCO_LINE).is_valid()


@pytest.mark.parametrize("length", [0, 1, 43, 45, 46, 49, 50])
def test_accepts_only_44_47_and_48_digits(length: int) -> None:
    assert reason("1" * length) is ReasonCode.WRONG_LENGTH


def test_keeps_the_digits_only() -> None:
    assert Boleto(f"linha: {SANTANDER_LINE}!").strip() == SANTANDER_LINE
    assert Boleto(f"linha: {SANTANDER_LINE}!").is_valid()
    assert Boleto(SANTANDER_LINE[:-1] + "\u0661").strip() == SANTANDER_LINE[:-1]


def test_reports_the_family_in_meta() -> None:
    assert Boleto(SANTANDER_LINE).validate() == ValidationResult(
        True, None, SANTANDER_LINE, DocumentMeta(type="bank")
    )
    assert Boleto(SANTANDER_BARCODE).validate().meta == DocumentMeta(type="bank")
    line = Boleto.generate("collection")
    assert Boleto(line).validate().meta == DocumentMeta(type="collection")
    assert Boleto(boleto.to_barcode(line) or "").validate().meta == DocumentMeta(type="collection")


def test_validate_or_fail() -> None:
    Boleto(SANTANDER_LINE).validate_or_fail()
    with pytest.raises(ValidationError) as caught:
        Boleto("123").validate_or_fail()
    assert caught.value.document == "boleto"
    assert caught.value.reason is ReasonCode.WRONG_LENGTH
    assert caught.value.normalized == "123"


def test_allow_and_deny_lists() -> None:
    formatted = Boleto(SANTANDER_LINE).format()
    assert Boleto(SANTANDER_LINE).deny_list([formatted]).validate().reason is ReasonCode.DENIED
    assert Boleto("123").allow_list(["1.2.3"]).validate() == ValidationResult(True, None, "123")


def test_parse_reads_the_number_itself() -> None:
    denied = Boleto(SANTANDER_LINE).deny_list([SANTANDER_LINE])
    assert not denied.is_valid()
    info = denied.parse()
    assert info is not None
    assert info.barcode == SANTANDER_BARCODE
    assert Boleto("123").allow_list(["123"]).parse() is None


def test_parses_a_bank_boleto() -> None:
    assert Boleto(SANTANDER).parse() == BoletoInfo(
        type="bank",
        barcode=SANTANDER_BARCODE,
        digitable_line=SANTANDER_LINE,
        bank_code="033",
        currency_code="9",
        due_factor=2046,
        due_date=date(2028, 1, 4),
        amount_in_cents=27371,
        segment=None,
        segment_name=None,
        value_identifier=None,
        free_field="9028203356661245780020101",
    )


def barcode_with_factor(factor: int) -> str:
    """Um código de barras bancário válido com o fator de vencimento dado."""
    rest = "0019"
    tail = f"{factor:04d}" + "0" * 35
    for digit in range(10):
        barcode = f"{rest}{digit}{tail}"
        if Boleto(barcode).is_valid():
            return barcode
    raise AssertionError


def test_due_date_of_the_factor() -> None:
    def due(factor: int) -> date | None:
        info = Boleto(barcode_with_factor(factor)).parse()
        assert info is not None
        assert info.due_factor == factor
        return info.due_date

    assert due(0) is None
    assert due(999) is None
    assert due(1000) == date(2025, 2, 22)
    assert due(1001) == date(2025, 2, 23)
    assert due(9999) == date(2049, 10, 13)


def test_parses_a_collection_boleto() -> None:
    use_source(LOWEST)
    info = Boleto(Boleto.generate("collection")).parse()
    assert info == BoletoInfo(
        type="collection",
        barcode="81690000000" + "0" * 33,
        digitable_line="816900000000000000000000000000000000000000000000",
        bank_code=None,
        currency_code=None,
        due_factor=None,
        due_date=None,
        amount_in_cents=0,
        segment=1,
        segment_name="Prefeituras",
        value_identifier=6,
        free_field=None,
    )
    assert info.to_dict()["digitableLine"] == info.digitable_line


def test_amount_only_for_identifiers_6_and_8() -> None:
    amounts = {}
    for identifier in range(4):
        use_source(identifier_source(identifier, LOWEST))
        line = Boleto.generate("collection")
        info = Boleto(line).parse()
        assert info is not None
        amounts[info.value_identifier] = info.amount_in_cents
    assert amounts == {6: 0, 7: None, 8: 0, 9: None}


def test_rejects_a_collection_shape_that_cannot_convert() -> None:
    line = Boleto.generate("collection")
    assert reason(line[:47]) is ReasonCode.INVALID_FORMAT
    assert reason("7" + line[1:]) is ReasonCode.INVALID_FORMAT  # 48 dígitos sem começar com 8
    assert reason(line[0] + "0" + line[2:]) is ReasonCode.INVALID_FORMAT
    assert reason(line[0] + "8" + line[2:]) is ReasonCode.INVALID_FORMAT
    assert reason(line[:2] + "5" + line[3:]) is ReasonCode.INVALID_FORMAT
    assert reason("8" + "1" * 46) is ReasonCode.INVALID_FORMAT


def test_checks_each_field_of_a_collection_line() -> None:
    for identifier in range(4):
        use_source(identifier_source(identifier, HIGHEST))
        line = Boleto.generate("collection")
        use_source(None)
        assert Boleto(line).is_valid()
        for position in (11, 23, 35, 47):
            wrong = str((int(line[position]) + 1) % 10)
            changed = line[:position] + wrong + line[position + 1 :]
            assert reason(changed) is ReasonCode.BAD_CHECK_DIGIT


def test_checks_each_field_of_a_bank_line() -> None:
    assert reason(SANTANDER_LINE) is None
    for position in (9, 20, 31, 32):
        wrong = str((int(SANTANDER_LINE[position]) + 1) % 10)
        changed = SANTANDER_LINE[:position] + wrong + SANTANDER_LINE[position + 1 :]
        assert reason(changed) is ReasonCode.BAD_CHECK_DIGIT


def test_checks_the_general_digit_of_barcodes() -> None:
    wrong = SANTANDER_BARCODE[:4] + "9" + SANTANDER_BARCODE[5:]
    assert reason(wrong) is ReasonCode.BAD_CHECK_DIGIT
    barcode = boleto.to_barcode(Boleto.generate("collection")) or ""
    changed = barcode[:3] + str((int(barcode[3]) + 1) % 10) + barcode[4:]
    assert reason(changed) is ReasonCode.BAD_CHECK_DIGIT


def test_converts_between_barcode_and_line() -> None:
    assert Boleto(SANTANDER_LINE).to_barcode() == SANTANDER_BARCODE
    assert Boleto(SANTANDER_BARCODE).to_digitable_line() == SANTANDER_LINE
    assert Boleto(SANTANDER_LINE).to_digitable_line() == SANTANDER_LINE
    assert Boleto("1").to_barcode() is None
    assert Boleto("1").to_digitable_line() is None


def test_masks_digitable_lines_only() -> None:
    assert Boleto("1" * 47).format() == "11111.11111 11111.111111 11111.111111 1 11111111111111"
    assert Boleto("1" * 48).format() == "11111111111-1 11111111111-1 11111111111-1 11111111111-1"
    assert Boleto("1" * 44).format() == "1" * 44
    assert Boleto("1" * 46).format() == "1" * 46
    assert Boleto("1" * 49).format() == "1" * 49
    assert Boleto("0123456789" * 4 + "0123456").format() == (
        "01234.56789 01234.567890 12345.678901 2 34567890123456"
    )
    assert Boleto("0123456789" * 4 + "01234567").format() == (
        "01234567890-1 23456789012-3 45678901234-5 67890123456-7"
    )


def test_not_a_string_is_invalid_format() -> None:
    assert Boleto(cast(Any, None)).validate().reason is ReasonCode.INVALID_FORMAT


def test_generates_valid_boletos_of_both_families() -> None:
    for _ in range(200):
        bank = Boleto.generate()
        collection = Boleto.generate("collection")
        info = Boleto(bank).parse()
        assert info is not None
        assert info.type == "bank"
        assert not bank.startswith("8")
        assert info.due_factor is not None
        assert 1000 <= info.due_factor <= 9999
        other = Boleto(collection).parse()
        assert other is not None
        assert other.type == "collection"


def test_draws_every_part_from_its_range() -> None:
    use_source(LOWEST)
    assert Boleto.generate() == "00090000010000000000000000000000110000000000000"
    assert Boleto.generate("collection") == "816900000000000000000000000000000000000000000000"
    use_source(HIGHEST)
    assert Boleto.generate() == "99999999999999999999099999999990799999999999999"
    assert Boleto.generate("collection") == "899099999994999999999997999999999997999999999997"
    assert Boleto.generate("bank", formatted=True) == (
        "99999.99999 99999.999990 99999.999990 7 99999999999999"
    )
    assert Boleto.generate("collection", formatted=True) == (
        "89909999999-4 99999999999-7 99999999999-7 99999999999-7"
    )


def test_draw_order() -> None:
    calls: list[tuple[int, int]] = []

    def source(minimum: int, maximum: int) -> int:
        calls.append((minimum, maximum))
        return minimum

    use_source(source)
    Boleto.generate()
    assert calls == [(0, 8), (0, 9), (0, 9), (1000, 9999)] + [(0, 9)] * 35
    calls.clear()
    Boleto.generate("collection")
    assert calls == [(0, 7), (0, 3)] + [(0, 9)] * 40


def test_rejects_an_unknown_type() -> None:
    with pytest.raises(ValueError, match=r"^Unknown boleto type: cobranca$"):
        Boleto.generate(cast(Any, "cobranca"))


def test_module_functions() -> None:
    assert boleto.is_valid(SANTANDER)
    assert boleto.is_valid(SANTANDER_BARCODE)
    assert not boleto.is_valid("03399028280335666124357800201014820460000027371")
    assert boleto.validate(SANTANDER).meta == DocumentMeta(type="bank")
    assert boleto.validate("123").reason is ReasonCode.WRONG_LENGTH
    assert boleto.format(SANTANDER_LINE) == "03399.02827 03356.661243 57800.201014 8 20460000027371"
    assert boleto.format(SANTANDER_BARCODE) == SANTANDER_BARCODE
    assert boleto.strip(SANTANDER) == SANTANDER_LINE
    info = boleto.parse(SANTANDER)
    assert info is not None
    assert info.amount_in_cents == 27371
    assert boleto.parse("123") is None
    assert boleto.to_barcode(SANTANDER) == SANTANDER_BARCODE
    assert boleto.to_digitable_line(SANTANDER_BARCODE) == SANTANDER_LINE
    assert boleto.to_barcode("123") is None
    assert boleto.to_digitable_line("123") is None
    assert re.fullmatch("[0-9]{47}", boleto.generate())
    assert re.fullmatch("8[0-9]{47}", boleto.generate("collection"))
    assert re.fullmatch(
        r"[0-9]{5}\.[0-9]{5} [0-9]{5}\.[0-9]{6} [0-9]{5}\.[0-9]{6} [0-9] [0-9]{14}",
        boleto.generate(formatted=True),
    )
    assert re.fullmatch(
        r"([0-9]{11}-[0-9] ){3}[0-9]{11}-[0-9]", boleto.generate("collection", formatted=True)
    )


def test_exports() -> None:
    assert sorted(boleto.__all__) == sorted(
        [
            "Boleto",
            "BoletoInfo",
            "BoletoType",
            "DocumentMeta",
            "ReasonCode",
            "ValidationError",
            "ValidationException",
            "ValidationResult",
            "format",
            "generate",
            "is_valid",
            "parse",
            "strip",
            "to_barcode",
            "to_digitable_line",
            "validate",
        ]
    )


def test_reads_every_digit_of_the_amount() -> None:
    use_source(HIGHEST)
    info = Boleto(Boleto.generate()).parse()
    assert info is not None
    assert info.amount_in_cents == 9_999_999_999
    use_source(identifier_source(2, HIGHEST))
    info = Boleto(Boleto.generate("collection")).parse()
    assert info is not None
    assert info.value_identifier == 8
    assert info.amount_in_cents == 99_999_999_999
