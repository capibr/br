from __future__ import annotations

from typing import Any, cast

import pytest

from capibr import certidao
from capibr.certidao import Certidao, DocumentMeta, ReasonCode, ValidationError, ValidationResult
from capibr.certidao._certidao import BOOK_TYPES

VALID = "00188301551987100018050000056665"


def reason(value: str) -> ReasonCode | None:
    return Certidao(value).validate().reason


def kind(value: str) -> str | None:
    meta = Certidao(value).validate().meta
    return None if meta is None else meta.type


def test_accepts_masked_and_unmasked() -> None:
    for value in (VALID, "001883.01.55.1987.1.00018.050.0000566-65", f"Matrícula: {VALID}"):
        assert Certidao(value).is_valid()


def test_rich_result_with_the_certificate_kind() -> None:
    assert Certidao("001883 01 55 1987 1 00018 050 0000566 65").validate() == ValidationResult(
        True, None, VALID, DocumentMeta(type="birth")
    )


def test_book_types() -> None:
    assert BOOK_TYPES == {
        "1": "birth",
        "2": "marriage",
        "3": "marriage",
        "4": "death",
        "5": "stillbirth",
        "7": "other",
    }


def test_maps_the_book_type_digit_to_the_kind() -> None:
    assert kind("00188301551987200018050000056601") == "marriage"
    assert kind("00188301551987300018050000056654") == "marriage"
    assert kind("00188301551987400018050000056615") == "death"
    assert kind("00188301551987500018050000056643") == "stillbirth"
    assert kind("00188301551987700018050000056632") == "other"
    assert Certidao("00188301551987600018050000056698").validate().meta == DocumentMeta()


def test_a_remainder_of_10_gives_1() -> None:
    assert reason("00000101551987100018050000056615") is None
    assert reason("00000101551987100018050000056605") is ReasonCode.BAD_CHECK_DIGIT
    assert reason("00000501551987100018050000056651") is None
    assert reason("00000501551987100018050000056650") is ReasonCode.BAD_CHECK_DIGIT


def test_rejects_bad_check_digits() -> None:
    for value in (
        "00188301551987100018050000056600",
        "00188301551987100018050000056673",
        "00188301551987100018050000056666",
        "00188301551987100018050000065665",
    ):
        assert reason(value) is ReasonCode.BAD_CHECK_DIGIT


def test_rejects_the_wrong_length() -> None:
    for value in ("", "123", VALID[:-1], VALID + "0", "0018830155198710001805000005666A"):
        assert reason(value) is ReasonCode.WRONG_LENGTH


def test_lists_override_the_check() -> None:
    assert Certidao("123").allow_list(["1.2.3"]).validate() == ValidationResult(
        True, None, "123", None
    )
    assert Certidao(VALID).deny_list([VALID]).validate().reason is ReasonCode.DENIED


def test_validate_or_fail() -> None:
    assert Certidao(VALID).validate_or_fail() is None  # type: ignore[func-returns-value]
    with pytest.raises(ValidationError) as caught:
        Certidao("123").validate_or_fail()
    assert caught.value.document == "certidao"
    assert caught.value.reason is ReasonCode.WRONG_LENGTH
    assert caught.value.normalized == "123"


def test_raw_strip_and_format() -> None:
    doc = Certidao(f" {VALID[:6]}-{VALID[6:]} ")
    assert doc.raw() == f" {VALID[:6]}-{VALID[6:]} "
    assert doc.strip() == VALID
    assert doc.format() == VALID


def test_module_functions() -> None:
    assert certidao.validate(VALID).valid is True
    assert certidao.is_valid(VALID) is True
    assert certidao.is_valid(VALID[:-1] + "6") is False
    assert certidao.format(f"{VALID[:6]}.{VALID[6:]}") == VALID
    assert certidao.strip(f"{VALID[:6]}.{VALID[6:]}") == VALID


def test_a_value_that_is_not_a_str_is_invalid_format() -> None:
    assert certidao.validate(cast(Any, None)) == ValidationResult(
        False, ReasonCode.INVALID_FORMAT, "", None
    )


def test_exports() -> None:
    assert sorted(certidao.__all__) == sorted(
        [
            "Certidao",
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
