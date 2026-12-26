from __future__ import annotations

from typing import Any, cast

import pytest

from capibr import cnh
from capibr.cnh import Cnh, ReasonCode, ValidationError, ValidationResult


def reason(value: str) -> ReasonCode | None:
    return Cnh(value).validate().reason


def test_accepts_masked_and_unmasked() -> None:
    for value in ("22522791508", "225.227.915-08", "  225227915-08 ", "CNH 225227915/08"):
        assert Cnh(value).is_valid()


def test_rich_result_has_no_meta() -> None:
    assert Cnh("225.227.915-08").validate() == ValidationResult(True, None, "22522791508", None)


def test_handles_the_overflow_of_both_check_digits() -> None:
    assert reason("10005500000") is None  # o DV1 estoura (sum1 % 11 == 10)
    assert reason("00000000994") is None  # o DV1 estoura e o DV2 dá a volta até 9
    assert reason("90000000049") is None
    assert reason("00000001460") is None
    assert reason("73000000000") is None  # DV2 igual a 10 dá 0
    assert reason("10005500009") is ReasonCode.BAD_CHECK_DIGIT


def test_rejects_bad_check_digits() -> None:
    for value in ("22522791509", "22522791518", "22522791500", "92079525000"):
        assert reason(value) is ReasonCode.BAD_CHECK_DIGIT


def test_rejects_the_wrong_length() -> None:
    for value in ("2252279150", "225227915080", "", "CNH", "1111111111"):
        assert reason(value) is ReasonCode.WRONG_LENGTH


def test_rejects_every_all_same_digit_sequence() -> None:
    for d in "0123456789":
        assert reason(d * 11) is ReasonCode.KNOWN_INVALID
    assert reason("00000000001") is ReasonCode.BAD_CHECK_DIGIT


def test_lists_override_the_check_and_ignore_the_mask() -> None:
    assert Cnh("22522791509").allow_list(["225.227.915-09"]).is_valid()
    assert Cnh("225.227.915-08").deny_list(["22522791508"]).validate().reason is ReasonCode.DENIED


def test_validate_or_fail() -> None:
    assert Cnh("22522791508").validate_or_fail() is None  # type: ignore[func-returns-value]
    with pytest.raises(ValidationError) as caught:
        Cnh("225.227.915-09").validate_or_fail()
    assert caught.value.document == "cnh"
    assert caught.value.reason is ReasonCode.BAD_CHECK_DIGIT
    assert caught.value.normalized == "22522791509"


def test_raw_strip_and_format() -> None:
    doc = Cnh(" 225.227.915-08 ")
    assert doc.raw() == " 225.227.915-08 "
    assert doc.strip() == "22522791508"
    assert doc.format() == "22522791508"


def test_only_ascii_digits_count() -> None:
    assert reason("2252279150\u0668") is ReasonCode.WRONG_LENGTH


def test_a_value_that_is_not_a_str_is_invalid_format() -> None:
    assert cnh.validate(cast(Any, None)) == ValidationResult(
        False, ReasonCode.INVALID_FORMAT, "", None
    )


def test_module_functions() -> None:
    assert cnh.validate("22522791508") == ValidationResult(True, None, "22522791508", None)
    assert cnh.is_valid("22522791508") is True
    assert cnh.is_valid("22522791509") is False
    assert cnh.format("225.227.915-08") == "22522791508"
    assert cnh.strip("225.227.915-08") == "22522791508"


def test_exports() -> None:
    assert sorted(cnh.__all__) == sorted(
        [
            "Cnh",
            "DocumentMeta",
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
