from __future__ import annotations

import re
from typing import Any, cast

import pytest

from capibr import license_plate
from capibr.license_plate import (
    DocumentMeta,
    LicensePlate,
    ReasonCode,
    ValidationError,
    ValidationResult,
)
from capibr.license_plate._license_plate import LETTERS, MERCOSUL, OLD


def reason(value: str) -> ReasonCode | None:
    return LicensePlate(value).validate().reason


def pattern(value: str) -> str | None:
    meta = LicensePlate(value).validate().meta
    return None if meta is None else meta.pattern


def test_accepts_both_layouts() -> None:
    assert pattern("BRA1A23") == "mercosul"
    assert pattern("bra-1a23") == "mercosul"
    assert pattern("ABC-1234") == "old"
    assert pattern(" abc 1234 ") == "old"


def test_rich_result_with_the_pattern() -> None:
    assert LicensePlate("abc-1234").validate() == ValidationResult(
        True, None, "ABC1234", DocumentMeta(pattern="old")
    )
    assert LicensePlate("BRA1A23").validate() == ValidationResult(
        True, None, "BRA1A23", DocumentMeta(pattern="mercosul")
    )


def test_constants() -> None:
    assert LETTERS == "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
    assert MERCOSUL.pattern == "[A-Z]{3}[0-9][A-Z][0-9]{2}"
    assert OLD.pattern == "[A-Z]{3}[0-9]{4}"


def test_rejects_the_wrong_length() -> None:
    for value in ("BRA1A2", "BRA1A234", "", "BR", "ABC-12345", "ABC-123"):
        assert reason(value) is ReasonCode.WRONG_LENGTH


def test_rejects_a_layout_that_is_neither() -> None:
    for value in ("AB1CD23", "ABCD123", "1234567", "BRA1AA3", "BRA11A3", "BRAAA23", "1RA1A23"):
        assert reason(value) is ReasonCode.INVALID_FORMAT
    for value in ("1BC1234", "AB11234", "ABC123A", "ABC12A4"):
        assert reason(value) is ReasonCode.INVALID_FORMAT


def test_uppercases_ascii_letters_only_and_removes_everything_else() -> None:
    assert LicensePlate("b.r.a-1.a.2.3").strip() == "BRA1A23"
    assert LicensePlate("ß\u0131Á\uff21٣é\u00a0BRA1A23").strip() == "BRA1A23"
    assert reason("ßB1C23") is ReasonCode.WRONG_LENGTH
    assert reason("\u0131BC1D23") is ReasonCode.WRONG_LENGTH  # i sem pingo


def test_lists_override_the_check_and_ignore_mask_and_case() -> None:
    assert LicensePlate("1234567").allow_list(["1234567"]).validate() == ValidationResult(
        True, None, "1234567", None
    )
    assert LicensePlate("abc-1234").deny_list(["ABC1234"]).validate().reason is ReasonCode.DENIED


def test_validate_or_fail() -> None:
    assert LicensePlate("BRA1A23").validate_or_fail() is None  # type: ignore[func-returns-value]
    with pytest.raises(ValidationError) as caught:
        LicensePlate("ab1-cd23").validate_or_fail()
    assert caught.value.document == "license-plate"
    assert caught.value.reason is ReasonCode.INVALID_FORMAT
    assert caught.value.normalized == "AB1CD23"


def test_format_adds_the_hyphen_to_an_old_plate_only() -> None:
    assert LicensePlate("abc1234").format() == "ABC-1234"
    assert LicensePlate("ABC-1234").format() == "ABC-1234"
    assert LicensePlate("bra-1a23").format() == "BRA1A23"
    for value in ("ABC123", "ABC12345", "AB11234", "ABCD234"):
        assert LicensePlate(value).format() == value


def test_raw() -> None:
    assert LicensePlate(" abc-1234 ").raw() == " abc-1234 "


def test_a_value_that_is_not_a_str_is_invalid_format() -> None:
    assert license_plate.validate(cast(Any, None)) == ValidationResult(
        False, ReasonCode.INVALID_FORMAT, "", None
    )


def test_answers_a_1_mb_input_in_linear_time() -> None:
    value = "a" * 1024 * 1024
    assert reason(value) is ReasonCode.WRONG_LENGTH
    assert re.fullmatch("A+", LicensePlate(value).format())


def test_module_functions() -> None:
    assert license_plate.validate("BRA1A23") == ValidationResult(
        True, None, "BRA1A23", DocumentMeta(pattern="mercosul")
    )
    assert license_plate.is_valid("ABC-1234") is True
    assert license_plate.is_valid("ABC-123") is False
    assert license_plate.format("abc1234") == "ABC-1234"
    assert license_plate.strip("bra-1a23") == "BRA1A23"


def test_exports() -> None:
    assert sorted(license_plate.__all__) == sorted(
        [
            "DocumentMeta",
            "LicensePlate",
            "ReasonCode",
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
