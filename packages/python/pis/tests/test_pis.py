from __future__ import annotations

from typing import Any, cast

import pytest

from capibr import pis
from capibr.pis import Pis, ReasonCode, ValidationError, ValidationResult
from capibr.pis._pis import WEIGHTS


def reason(value: str) -> ReasonCode | None:
    return Pis(value).validate().reason


def test_accepts_masked_and_unmasked() -> None:
    for value in ("329.95061.58-9", "32995061589", "  329 9506..158-9 \n\t", "PIS 329.95061.58-9"):
        assert Pis(value).is_valid()


def test_rich_result_has_no_meta() -> None:
    assert Pis("329.95061.58-9").validate() == ValidationResult(True, None, "32995061589", None)


def test_weights() -> None:
    assert WEIGHTS == (3, 2, 9, 8, 7, 6, 5, 4, 3, 2)


def test_a_result_of_10_or_11_gives_0() -> None:
    assert reason("10000000008") is None  # 11 - 3 = 8
    assert reason("40000000000") is None  # 11 - 1 = 10 gives 0
    assert reason("40000000001") is ReasonCode.BAD_CHECK_DIGIT
    assert reason("76000000000") is None  # 11 - 0 = 11 gives 0
    assert reason("76000000001") is ReasonCode.BAD_CHECK_DIGIT
    assert reason("00000000019") is None  # 11 - 2 = 9


def test_rejects_bad_check_digits() -> None:
    for value in ("329.95061.58-0", "19121693120", "923.95061.58-9"):
        assert reason(value) is ReasonCode.BAD_CHECK_DIGIT


def test_rejects_the_wrong_length() -> None:
    for value in ("3299506158", "329950615890", "329.95061.58", "", "   ", ".-.-"):
        assert reason(value) is ReasonCode.WRONG_LENGTH


def test_rejects_every_all_same_digit_sequence() -> None:
    for d in "0123456789":
        assert reason(d * 11) is ReasonCode.KNOWN_INVALID
    assert reason("11111111116") is None


def test_lists_override_the_check_and_ignore_the_mask() -> None:
    assert Pis("329.95061.58-0").allow_list(["32995061580"]).is_valid()
    assert Pis("32995061589").deny_list(["329.95061.58-9"]).validate().reason is ReasonCode.DENIED


def test_validate_or_fail() -> None:
    assert Pis("32995061589").validate_or_fail() is None  # type: ignore[func-returns-value]
    with pytest.raises(ValidationError) as caught:
        Pis("329.95061.58-0").validate_or_fail()
    assert caught.value.document == "pis"
    assert caught.value.reason is ReasonCode.BAD_CHECK_DIGIT
    assert caught.value.normalized == "32995061580"


def test_raw_strip_and_format() -> None:
    doc = Pis(" 32995061589 ")
    assert doc.raw() == " 32995061589 "
    assert doc.strip() == "32995061589"
    assert doc.format() == "329.95061.58-9"


def test_format_is_best_effort() -> None:
    for value in ("3299506158", "329950615890", ""):
        assert Pis(value).format() == value
    assert Pis("3299506158\u0669").format() == "3299506158"


def test_a_value_that_is_not_a_str_is_invalid_format() -> None:
    assert pis.validate(cast(Any, None)) == ValidationResult(
        False, ReasonCode.INVALID_FORMAT, "", None
    )


def test_module_functions() -> None:
    assert pis.validate("32995061589") == ValidationResult(True, None, "32995061589", None)
    assert pis.is_valid("329.95061.58-9") is True
    assert pis.is_valid("329.95061.58-0") is False
    assert pis.format("32995061589") == "329.95061.58-9"
    assert pis.strip("329.95061.58-9") == "32995061589"


def test_exports() -> None:
    assert sorted(pis.__all__) == sorted(
        [
            "DocumentMeta",
            "Pis",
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
