from __future__ import annotations

from typing import Any, cast

import pytest

from capibr import cns
from capibr.cns import Cns, DocumentMeta, ReasonCode, ValidationError, ValidationResult


def reason(value: str) -> ReasonCode | None:
    return Cns(value).validate().reason


def kind(value: str) -> str | None:
    meta = Cns(value).validate().meta
    return None if meta is None else meta.type


def test_accepts_definitive_cards() -> None:
    assert Cns("100 0000 0006 0018").validate() == ValidationResult(
        True, None, "100000000060018", DocumentMeta(type="definitive")
    )
    for value in ("100000000000007", "200000000000003", "298765432100018"):
        assert kind(value) == "definitive"


def test_handles_the_three_definitive_suffixes() -> None:
    assert reason("100000000080000") is None  # DV 11 gives 0, suffix 000
    assert reason("100000000080001") is ReasonCode.BAD_CHECK_DIGIT
    assert reason("100000000060018") is None  # DV 10: sum + 2, suffix 001
    assert reason("100000000060008") is ReasonCode.BAD_CHECK_DIGIT
    assert reason("100000000060019") is ReasonCode.BAD_CHECK_DIGIT
    assert reason("100000000000007") is None  # suffix 000 and the DV
    assert reason("100000000000107") is ReasonCode.BAD_CHECK_DIGIT


def test_accepts_provisional_cards() -> None:
    assert Cns("700 0000 0000 0005").validate() == ValidationResult(
        True, None, "700000000000005", DocumentMeta(type="provisional")
    )
    for value in ("800000000000001", "900000000000008", "799999999999994"):
        assert kind(value) == "provisional"
    for value in ("700000000000004", "800000000000002", "900000000000009"):
        assert reason(value) is ReasonCode.BAD_CHECK_DIGIT


def test_rejects_other_leading_digits() -> None:
    for first in "03456":
        assert reason(first + "0" * 14) is ReasonCode.INVALID_FORMAT


def test_rejects_the_wrong_length() -> None:
    for value in ("10000000006001", "1000000000600180", "", "   "):
        assert reason(value) is ReasonCode.WRONG_LENGTH


def test_lists_override_the_check_and_ignore_the_mask() -> None:
    assert Cns("300000000000000").allow_list(["300 0000 0000 0000"]).validate() == (
        ValidationResult(True, None, "300000000000000", None)
    )
    assert Cns("700000000000005").deny_list(["700 0000 0000 0005"]).validate().reason is (
        ReasonCode.DENIED
    )


def test_validate_or_fail() -> None:
    assert Cns("700000000000005").validate_or_fail() is None  # type: ignore[func-returns-value]
    with pytest.raises(ValidationError) as caught:
        Cns("300 0000 0000 0000").validate_or_fail()
    assert caught.value.document == "cns"
    assert caught.value.reason is ReasonCode.INVALID_FORMAT
    assert caught.value.normalized == "300000000000000"


def test_raw_strip_and_format() -> None:
    doc = Cns(" 7000-0000-0000-005 ")
    assert doc.raw() == " 7000-0000-0000-005 "
    assert doc.strip() == "700000000000005"
    assert doc.format() == "700 0000 0000 0005"


def test_format_is_best_effort() -> None:
    for value in ("70000000000000", "7000000000000050", ""):
        assert Cns(value).format() == value


def test_module_functions() -> None:
    assert cns.validate("700000000000005").valid is True
    assert cns.is_valid("700000000000005") is True
    assert cns.is_valid("700000000000004") is False
    assert cns.format("700000000000005") == "700 0000 0000 0005"
    assert cns.strip("700 0000 0000 0005") == "700000000000005"


def test_a_value_that_is_not_a_str_is_invalid_format() -> None:
    assert cns.validate(cast(Any, None)) == ValidationResult(
        False, ReasonCode.INVALID_FORMAT, "", None
    )


def test_exports() -> None:
    assert sorted(cns.__all__) == sorted(
        [
            "Cns",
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
