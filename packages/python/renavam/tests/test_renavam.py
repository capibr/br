from __future__ import annotations

from typing import Any, cast

import pytest

from capibr import renavam
from capibr.renavam import ReasonCode, Renavam, ValidationError, ValidationResult
from capibr.renavam._renavam import WEIGHTS


def reason(value: str) -> ReasonCode | None:
    return Renavam(value).validate().reason


def test_accepts_masked_and_unmasked() -> None:
    for value in ("60390908553", " 6039 0908-553 ", "34.118.026-873", "RENAVAM 60390908553"):
        assert Renavam(value).is_valid()


def test_rich_result_has_no_meta() -> None:
    assert Renavam("6039 0908-553").validate() == ValidationResult(True, None, "60390908553", None)


def test_weights() -> None:
    assert WEIGHTS == (3, 2, 9, 8, 7, 6, 5, 4, 3, 2)


def test_a_result_of_10_or_11_gives_0() -> None:
    assert reason("10000000008") is None  # 11 - 3 = 8
    assert reason("12629629637") is None  # 11 - 4 = 7
    assert reason("10876543210") is None  # 11 - 1 = 10 gives 0
    assert reason("10876543211") is ReasonCode.BAD_CHECK_DIGIT
    assert reason("00100000010") is None  # 11 - 0 = 11 gives 0
    assert reason("00100000011") is ReasonCode.BAD_CHECK_DIGIT


def test_rejects_bad_check_digits() -> None:
    for value in ("60390908550", "34118026870", "60390908554", "10000000000"):
        assert reason(value) is ReasonCode.BAD_CHECK_DIGIT


def test_rejects_the_wrong_length() -> None:
    for value in ("6039090855", "603909085530", "", "RENAVAM", "390908553"):
        assert reason(value) is ReasonCode.WRONG_LENGTH


def test_rejects_every_all_same_digit_sequence() -> None:
    for d in "0123456789":
        assert reason(d * 11) is ReasonCode.KNOWN_INVALID


def test_lists_override_the_check_and_ignore_the_mask() -> None:
    assert Renavam("60390908550").allow_list(["6039 0908-550"]).is_valid()
    assert Renavam("60390908553").deny_list(["6039 0908-553"]).validate().reason is (
        ReasonCode.DENIED
    )


def test_validate_or_fail() -> None:
    assert Renavam("60390908553").validate_or_fail() is None  # type: ignore[func-returns-value]
    with pytest.raises(ValidationError) as caught:
        Renavam("6039 0908-550").validate_or_fail()
    assert caught.value.document == "renavam"
    assert caught.value.reason is ReasonCode.BAD_CHECK_DIGIT
    assert caught.value.normalized == "60390908550"


def test_raw_strip_and_format() -> None:
    doc = Renavam(" 6039 0908-553 ")
    assert doc.raw() == " 6039 0908-553 "
    assert doc.strip() == "60390908553"
    assert doc.format() == "60390908553"


def test_a_value_that_is_not_a_str_is_invalid_format() -> None:
    assert renavam.validate(cast(Any, None)) == ValidationResult(
        False, ReasonCode.INVALID_FORMAT, "", None
    )


def test_module_functions() -> None:
    assert renavam.validate("60390908553") == ValidationResult(True, None, "60390908553", None)
    assert renavam.is_valid("60390908553") is True
    assert renavam.is_valid("60390908554") is False
    assert renavam.format("6039 0908-553") == "60390908553"
    assert renavam.strip("6039 0908-553") == "60390908553"


def test_exports() -> None:
    assert sorted(renavam.__all__) == sorted(
        [
            "DocumentMeta",
            "ReasonCode",
            "Renavam",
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
