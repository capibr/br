from __future__ import annotations

from typing import Any, cast

import pytest

from capibr import titulo_eleitor
from capibr.titulo_eleitor import ReasonCode, TituloEleitor, ValidationError, ValidationResult


def reason(value: str) -> ReasonCode | None:
    return TituloEleitor(value).validate().reason


def test_accepts_masked_and_unmasked() -> None:
    for value in ("123456781295", "1234 5678 1295", "3141.5926.12-60", "Título 1234 5678 1295"):
        assert TituloEleitor(value).is_valid()


def test_rich_result_has_no_meta() -> None:
    assert TituloEleitor("1234 5678 1295").validate() == ValidationResult(
        True, None, "123456781295", None
    )


def test_a_check_digit_of_10_gives_0() -> None:
    assert reason("000000060400") is None  # DV1: 6 * 8 = 48, 48 % 11 = 4
    assert reason("100000000124") is None
    assert reason("100000002720") is None  # DV2 igual a 10 dá 0
    assert reason("000000000108") is None


def test_accepts_every_state_code_from_01_to_28() -> None:
    assert reason("123456780191") is None
    assert reason("123456782895") is None
    assert reason("999999992801") is None


def test_rejects_a_state_code_outside_01_to_28() -> None:
    for value in ("123456780094", "000000009903", "123456782992", "123456783093"):
        assert reason(value) is ReasonCode.UNKNOWN_UF


def test_checks_the_digits_before_the_state_code() -> None:
    assert reason("123456780095") is ReasonCode.BAD_CHECK_DIGIT


def test_rejects_bad_check_digits() -> None:
    for value in ("123456781294", "123456781290", "100000000037", "314159261261"):
        assert reason(value) is ReasonCode.BAD_CHECK_DIGIT


def test_rejects_the_wrong_length() -> None:
    for value in ("12345678129", "1234567812950", "1234 5678 12", "", "   "):
        assert reason(value) is ReasonCode.WRONG_LENGTH


def test_rejects_every_all_same_digit_sequence() -> None:
    for d in "0123456789":
        assert reason(d * 12) is ReasonCode.KNOWN_INVALID


def test_lists_override_the_check_and_ignore_the_mask() -> None:
    assert TituloEleitor("123456780094").allow_list(["1234 5678 0094"]).is_valid()
    assert TituloEleitor("123456781295").deny_list(["1234 5678 1295"]).validate().reason is (
        ReasonCode.DENIED
    )


def test_validate_or_fail() -> None:
    doc = TituloEleitor("123456781295")
    assert doc.validate_or_fail() is None  # type: ignore[func-returns-value]
    with pytest.raises(ValidationError) as caught:
        TituloEleitor("1234 5678 0094").validate_or_fail()
    assert caught.value.document == "titulo-eleitor"
    assert caught.value.reason is ReasonCode.UNKNOWN_UF
    assert caught.value.normalized == "123456780094"


def test_raw_strip_and_format() -> None:
    doc = TituloEleitor(" 1234 5678 1295 ")
    assert doc.raw() == " 1234 5678 1295 "
    assert doc.strip() == "123456781295"
    assert doc.format() == "123456781295"


def test_module_functions() -> None:
    assert titulo_eleitor.validate("123456781295").valid is True
    assert titulo_eleitor.is_valid("1234 5678 1295") is True
    assert titulo_eleitor.is_valid("123456781294") is False
    assert titulo_eleitor.format("1234 5678 1295") == "123456781295"
    assert titulo_eleitor.strip("1234 5678 1295") == "123456781295"


def test_a_value_that_is_not_a_str_is_invalid_format() -> None:
    assert titulo_eleitor.validate(cast(Any, None)) == ValidationResult(
        False, ReasonCode.INVALID_FORMAT, "", None
    )


def test_exports() -> None:
    assert sorted(titulo_eleitor.__all__) == sorted(
        [
            "DocumentMeta",
            "ReasonCode",
            "TituloEleitor",
            "ValidationError",
            "ValidationException",
            "ValidationResult",
            "format",
            "generate",
            "is_valid",
            "strip",
            "validate",
        ]
    )
