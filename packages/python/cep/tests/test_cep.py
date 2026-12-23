from __future__ import annotations

from typing import Any, cast

import pytest

from capibr import cep
from capibr.cep import Cep, ReasonCode, ValidationError, ValidationResult


def reason(value: str) -> ReasonCode | None:
    return Cep(value).validate().reason


def test_accepts_masked_and_unmasked() -> None:
    for value in ("78000-000", "78000000", "01001-000", "78.000-000", " 78000 000 "):
        assert Cep(value).is_valid()


def test_rich_result_has_no_meta() -> None:
    assert Cep("78000-000").validate() == ValidationResult(True, None, "78000000", None)


def test_rejects_the_wrong_length() -> None:
    for value in ("78000-00", "780000000", "", "   ", "abc", "1234567"):
        assert reason(value) is ReasonCode.WRONG_LENGTH


def test_only_ascii_digits_count() -> None:
    assert Cep("7800000\u0663").strip() == "7800000"
    assert reason("7800000\uff10") is ReasonCode.WRONG_LENGTH


def test_lists_override_the_length_and_ignore_the_mask() -> None:
    assert Cep("123").allow_list(["123"]).is_valid()
    assert Cep("78000-000").deny_list(["78000000"]).validate().reason is ReasonCode.DENIED


def test_validate_or_fail() -> None:
    assert Cep("78000-000").validate_or_fail() is None  # type: ignore[func-returns-value]
    with pytest.raises(ValidationError) as caught:
        Cep("78000-00").validate_or_fail()
    assert caught.value.document == "cep"
    assert caught.value.reason is ReasonCode.WRONG_LENGTH
    assert caught.value.normalized == "7800000"


def test_raw_strip_and_format() -> None:
    doc = Cep(" 78.000-000 ")
    assert doc.raw() == " 78.000-000 "
    assert doc.strip() == "78000000"
    assert doc.format() == "78000-000"


def test_format_is_best_effort() -> None:
    for value in ("7800000", "780000000", ""):
        assert Cep(value).format() == value
    assert Cep("7800000\u0663\u0663").format() == "7800000"


def test_a_value_that_is_not_a_str_is_invalid_format() -> None:
    assert cep.validate(cast(Any, None)) == ValidationResult(
        False, ReasonCode.INVALID_FORMAT, "", None
    )


def test_module_functions() -> None:
    assert cep.validate("78000-000") == ValidationResult(True, None, "78000000", None)
    assert cep.is_valid("78000-000") is True
    assert cep.is_valid("78000-00") is False
    assert cep.format("78000000") == "78000-000"
    assert cep.strip("78.000-000") == "78000000"


def test_exports() -> None:
    assert sorted(cep.__all__) == sorted(
        [
            "Cep",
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
