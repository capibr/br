from __future__ import annotations

from typing import Any, cast

import pytest

from capibr import cpf
from capibr.cpf import Cpf, DocumentMeta, ReasonCode, ValidationError, ValidationResult
from capibr.cpf._cpf import FISCAL_REGIONS


def reason(value: str) -> ReasonCode | None:
    return Cpf(value).validate().reason


def test_accepts_masked_and_unmasked() -> None:
    assert Cpf("529.982.247-25").is_valid()
    assert Cpf("52998224725").is_valid()
    assert Cpf("12345678909").is_valid()


def test_rich_result_on_success() -> None:
    assert Cpf("529.982.247-25").validate() == ValidationResult(
        True, None, "52998224725", DocumentMeta(uf="ES-RJ")
    )


def test_maps_every_ninth_digit_to_its_fiscal_region() -> None:
    expected = [
        "RS",
        "DF-GO-MS-MT-TO",
        "AC-AM-AP-PA-RO-RR",
        "CE-MA-PI",
        "AL-PB-PE-RN",
        "BA-SE",
        "MG",
        "ES-RJ",
        "SP",
        "PR-SC",
    ]
    assert list(FISCAL_REGIONS) == expected
    cpfs = [
        "12345678062",
        "12345678143",
        "12345678224",
        "12345678305",
        "12345678496",
        "12345678577",
        "12345678658",
        "12345678739",
        "12345678810",
        "12345678909",
    ]
    for number, region in zip(cpfs, expected, strict=True):
        meta = Cpf(number).validate().meta
        assert meta == DocumentMeta(uf=region)


def test_allow_listed_values_carry_no_meta() -> None:
    assert Cpf("52998224724").allow_list(["529.982.247-24"]).validate() == ValidationResult(
        True, None, "52998224724", None
    )


def test_rejects_bad_check_digits() -> None:
    assert reason("529.982.247-24") is ReasonCode.BAD_CHECK_DIGIT
    assert reason("529.982.247-35") is ReasonCode.BAD_CHECK_DIGIT
    # Right DV1 with a wrong DV2, and the other way round.
    assert reason("86460012023") is ReasonCode.BAD_CHECK_DIGIT
    assert reason("86460012008") is ReasonCode.BAD_CHECK_DIGIT


def test_rejects_the_wrong_length() -> None:
    for value in ("5299822472", "529982247250", "", "   ", "abc", ".-"):
        assert reason(value) is ReasonCode.WRONG_LENGTH


def test_rejects_every_all_same_digit_sequence() -> None:
    for d in "0123456789":
        assert reason(d * 11) is ReasonCode.KNOWN_INVALID


def test_keeps_a_value_where_only_some_digits_repeat() -> None:
    assert reason("11111111112") is ReasonCode.BAD_CHECK_DIGIT
    assert reason("00000000191") is None


def test_ignores_non_digits_before_validating() -> None:
    assert Cpf(" 529 982 247 25 ").is_valid()
    assert Cpf("529-982-247/25").is_valid()
    assert Cpf("5a2b9c9d8e2f2g4h7i2j5").is_valid()


def test_handles_the_remainder_edge_cases_of_both_check_digits() -> None:
    assert Cpf("00000001406").is_valid()  # rest1 == 0
    assert Cpf("00000000604").is_valid()  # rest1 == 1
    assert Cpf("00000001910").is_valid()  # rest2 == 0
    assert Cpf("00000001830").is_valid()  # rest2 == 1
    assert Cpf("00000000191").is_valid()  # rest1 == 2 (dv1 = 9)
    assert Cpf("00000000949").is_valid()  # rest2 == 2 (dv2 = 9)


def test_validates_diverse_cpfs_to_kill_weight_mutations() -> None:
    for number in (
        "10000000019",
        "10087654300",
        "10175308667",
        "10262962934",
        "10350617244",
        "10438271530",
    ):
        assert Cpf(number).is_valid()


def test_lists_override_the_check_and_compare_without_mask() -> None:
    assert Cpf("111.111.111-11").allow_list(["11111111111"]).is_valid()
    assert Cpf("529.982.247-25").deny_list(["52998224725"]).validate() == ValidationResult(
        False, ReasonCode.DENIED, "52998224725", None
    )


def test_validate_or_fail() -> None:
    assert Cpf("52998224725").validate_or_fail() is None  # type: ignore[func-returns-value]
    with pytest.raises(ValidationError) as caught:
        Cpf("111.111.111-11").validate_or_fail()
    assert caught.value.document == "cpf"
    assert caught.value.reason is ReasonCode.KNOWN_INVALID
    assert caught.value.normalized == "11111111111"
    assert str(caught.value) == "cpf: known_invalid"


def test_raw_strip_and_format() -> None:
    doc = Cpf(" 529.982.247-25 ")
    assert doc.raw() == " 529.982.247-25 "
    assert doc.strip() == "52998224725"
    assert doc.format() == "529.982.247-25"


def test_format_is_best_effort() -> None:
    assert Cpf("529").format() == "529"
    assert Cpf("529982247250000").format() == "529982247250000"
    assert Cpf("5299822472").format() == "5299822472"


def test_a_value_that_is_not_a_str_is_invalid_format() -> None:
    assert cpf.validate(cast(Any, None)) == ValidationResult(
        False, ReasonCode.INVALID_FORMAT, "", None
    )
    assert cpf.is_valid(cast(Any, 52998224725)) is False


def test_answers_a_1_mb_input_in_linear_time() -> None:
    mb = 1024 * 1024
    for value in ("1" * mb, "a" * mb, "1." * (mb // 2), "\xff" * mb):
        doc = Cpf(value).deny_list(["0"]).allow_list(["1"])
        digits = "".join(c for c in value if c in "0123456789")
        assert doc.validate().reason is ReasonCode.WRONG_LENGTH
        assert doc.validate().normalized == digits
        assert doc.format() == digits


def test_module_functions() -> None:
    assert cpf.validate("529.982.247-24").reason is ReasonCode.BAD_CHECK_DIGIT
    assert cpf.is_valid("529.982.247-25") is True
    assert cpf.is_valid("529.982.247-24") is False
    assert cpf.format("52998224725") == "529.982.247-25"
    assert cpf.strip("529.982.247-25") == "52998224725"


def test_exports() -> None:
    assert sorted(cpf.__all__) == sorted(
        [
            "Cpf",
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
