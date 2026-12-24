from __future__ import annotations

from typing import Any, cast

import pytest

from capibr import cnpj
from capibr.cnpj import Cnpj, DocumentMeta, ReasonCode, ValidationError, ValidationResult
from capibr.cnpj._cnpj import ALPHABET


def reason(value: str) -> ReasonCode | None:
    return Cnpj(value).validate().reason


def test_accepts_numeric_cnpj() -> None:
    for value in (
        "84.773.274/0001-03",
        "31.605.328/0001-65",
        "52838678000141",
        "40.670.922/0001-20",
    ):
        assert Cnpj(value).is_valid()


def test_accepts_alphanumeric_cnpj() -> None:
    for value in ("A0000000000032", "a0.000.000/0000-32", "12.ABC.345/01DE-35", "ABCDEFGHIJKL80"):
        assert Cnpj(value).is_valid()


def test_accepts_digits_and_letters_in_every_body_position() -> None:
    assert reason("AB12CD34EF5602") is None
    assert reason("84773274000103") is None


def test_rejects_bad_check_digits() -> None:
    for value in ("46.543.423/0001-22", "09387424300012", "A0000000000033"):
        assert reason(value) is ReasonCode.BAD_CHECK_DIGIT
    # DV1 certo com DV2 errado, e o contrário.
    for value in ("84773274000102", "84773274000113", "84773274000111"):
        assert reason(value) is ReasonCode.BAD_CHECK_DIGIT


def test_rejects_the_wrong_length() -> None:
    for value in ("9999999999999", "123456789012345", "", "847732740001030", "A@0000000000032"):
        assert reason(value) is ReasonCode.WRONG_LENGTH


def test_rejects_every_all_same_digit_sequence() -> None:
    for d in "0123456789":
        assert reason(d * 14) is ReasonCode.KNOWN_INVALID
    assert reason("22.222.222/2222-22") is ReasonCode.KNOWN_INVALID


def test_keeps_a_value_where_only_some_digits_repeat() -> None:
    assert reason("00000000000191") is None
    assert reason("11111111111112") is ReasonCode.BAD_CHECK_DIGIT


def test_rejects_letters_in_the_check_digit_positions() -> None:
    for value in ("A00000000000AA", "0000000000000A", "000000000000A0"):
        assert reason(value) is ReasonCode.INVALID_FORMAT


def test_rejects_an_invalid_character_in_the_body() -> None:
    for value in ("A@000000000032", "AA00#000000032", "84773274000_03", "_4773274000103"):
        assert reason(value) is ReasonCode.INVALID_FORMAT


def test_removes_each_separator() -> None:
    for sep in ("\t", "\n", "\v", "\f", "\r", " ", ".", "/", "-"):
        value = f"84{sep}773274{sep}0001{sep}03"
        assert Cnpj(value).strip() == "84773274000103"
        assert Cnpj(value).is_valid()
    assert Cnpj("  84 773.274//0001-03 \n\t").is_valid()


def test_keeps_any_other_character_so_it_is_invalid_format() -> None:
    for other in ("_", ",", "\\", "\0", "\u00a0", "\u2028", "\ufeff", "\x1c", "\x85"):
        value = f"8477327400010{other}"
        assert Cnpj(value).strip() == value
    assert reason("8477327400010_") is ReasonCode.INVALID_FORMAT


def test_uppercases_ascii_letters_only() -> None:
    assert Cnpj("ab.cde.fgh/ijkl-80").strip() == "ABCDEFGHIJKL80"
    assert Cnpj("ab.cde.fgh/ijkl-80").is_valid()
    assert Cnpj("é").strip() == "é"
    assert Cnpj("ß").strip() == "ß"
    assert Cnpj("\u0131").strip() == "\u0131"  # i sem pingo: str.upper() daria "I"


def test_counts_the_length_in_utf8_bytes() -> None:
    # 'é' ocupa dois bytes em UTF-8.
    assert reason("é" + "1" * 12) is ReasonCode.INVALID_FORMAT
    assert reason("é" + "1" * 13) is ReasonCode.WRONG_LENGTH
    assert reason("8477327400010é") is ReasonCode.WRONG_LENGTH
    assert reason("847732740001é") is ReasonCode.INVALID_FORMAT
    # Um surrogate solto ocupa três bytes, como o U+FFFD do TextEncoder.
    assert reason("84773274000\ud800") is ReasonCode.INVALID_FORMAT
    assert reason("847732740001\ud800") is ReasonCode.WRONG_LENGTH


def test_rich_result_with_the_cnpj_metadata() -> None:
    assert Cnpj("84.773.274/0001-03").validate() == ValidationResult(
        True, None, "84773274000103", DocumentMeta(is_head_office=True, is_alphanumeric=False)
    )
    assert Cnpj("12.abc.345/01de-35").validate() == ValidationResult(
        True, None, "12ABC34501DE35", DocumentMeta(is_head_office=False, is_alphanumeric=True)
    )


def test_is_head_office_only_for_the_order_number_0001() -> None:
    def head_office(value: str) -> bool | None:
        meta = Cnpj(value).validate().meta
        return None if meta is None else meta.is_head_office

    assert head_office("84773274000103") is True
    assert head_office("12ABC34501DE35") is False
    assert head_office("10000765432131") is False
    assert head_office("00000000000191") is True


def test_is_alphanumeric_when_any_letter_is_present() -> None:
    def alpha(value: str) -> bool | None:
        meta = Cnpj(value).validate().meta
        return None if meta is None else meta.is_alphanumeric

    assert alpha("84773274000103") is False
    assert alpha("A0000000000032") is True
    assert alpha("12ABC34501DE35") is True
    assert alpha("00000000000A04") is True


def test_meta_is_none_for_an_invalid_or_allow_listed_value() -> None:
    assert Cnpj("84773274000104").validate().meta is None
    assert Cnpj("123").allow_list(["123"]).validate() == ValidationResult(True, None, "123", None)


def test_handles_the_remainder_edge_cases_of_both_check_digits() -> None:
    assert Cnpj("00000000001406").is_valid()  # rest1 == 0
    assert Cnpj("00000000000604").is_valid()  # rest1 == 1
    assert Cnpj("00000000001910").is_valid()  # rest2 == 0
    assert Cnpj("00000000001830").is_valid()  # rest2 == 1
    assert Cnpj("00000000000191").is_valid()  # rest1 == 2 (dv1 = 9)
    assert Cnpj("00000000000949").is_valid()  # rest2 == 2 (dv2 = 9)


def test_lists_override_the_check_and_ignore_mask_and_case() -> None:
    assert Cnpj("46.543.423/0001-22").allow_list(["46543423000122"]).is_valid()
    assert reason_with_deny("a0000000000032", ["A0.000.000/0000-32"]) is ReasonCode.DENIED
    raw = "84.773.274/0001-03"
    assert Cnpj(raw).deny_list([raw]).allow_list([raw]).is_valid()


def reason_with_deny(value: str, deny: list[str]) -> ReasonCode | None:
    return Cnpj(value).deny_list(deny).validate().reason


def test_validate_or_fail() -> None:
    assert Cnpj("A0000000000032").validate_or_fail() is None  # type: ignore[func-returns-value]
    with pytest.raises(ValidationError) as caught:
        Cnpj("09.387.424/3000-12").validate_or_fail()
    assert caught.value.document == "cnpj"
    assert caught.value.reason is ReasonCode.BAD_CHECK_DIGIT
    assert caught.value.normalized == "09387424300012"
    assert str(caught.value) == "cnpj: bad_check_digit"


def test_raw_strip_and_format() -> None:
    doc = Cnpj(" a0.000.000/0000-32 ")
    assert doc.raw() == " a0.000.000/0000-32 "
    assert doc.strip() == "A0000000000032"
    assert doc.format() == "A0.000.000/0000-32"


def test_format_applies_the_mask() -> None:
    assert Cnpj("84773274000103").format() == "84.773.274/0001-03"
    assert Cnpj("12abc34501de35").format() == "12.ABC.345/01DE-35"
    assert Cnpj("ABCDEFGHIJKL80").format() == "AB.CDE.FGH/IJKL-80"
    assert Cnpj("84.773.274/0001-03").format() == "84.773.274/0001-03"


def test_format_is_best_effort() -> None:
    for value in (
        "847",
        "X84773274000103",
        "847732740001030",
        "8477327400010A",
        "847732740001A3",
        "8477327400_103",
        "84773274_00103",
        "84773_74000103",
        "8_773274000103",
        "84773274000\u0663\u0663",
    ):
        assert Cnpj(value).format() == value


def test_unicode_digits_are_not_digits() -> None:
    assert reason("84773274000\u0661\u0660\u0663") is ReasonCode.WRONG_LENGTH
    assert reason("847732740001\u0660\u0663") is ReasonCode.WRONG_LENGTH
    assert reason("847732740001\uff10\uff13") is ReasonCode.WRONG_LENGTH


def test_a_value_that_is_not_a_str_is_invalid_format() -> None:
    assert cnpj.validate(cast(Any, None)) == ValidationResult(
        False, ReasonCode.INVALID_FORMAT, "", None
    )


def test_answers_a_1_mb_input_in_linear_time() -> None:
    mb = 1024 * 1024
    for value in ("1" * mb, "a" * mb, "1." * (mb // 2), " " * mb, "\xff" * mb):
        doc = Cnpj(value).deny_list(["0"]).allow_list(["1"])
        result = doc.validate()
        assert result.reason is ReasonCode.WRONG_LENGTH
        assert doc.format() == result.normalized


def test_module_functions() -> None:
    assert cnpj.validate("12.ABC.345/01DE-35") == ValidationResult(
        True, None, "12ABC34501DE35", DocumentMeta(is_head_office=False, is_alphanumeric=True)
    )
    assert cnpj.validate("11.111.111/1111-11").reason is ReasonCode.KNOWN_INVALID
    assert cnpj.is_valid("84.773.274/0001-03") is True
    assert cnpj.is_valid("84.773.274/0001-04") is False
    assert cnpj.format("12abc34501de35") == "12.ABC.345/01DE-35"
    assert cnpj.strip("12.abc.345/01de-35") == "12ABC34501DE35"


def test_alphabet() -> None:
    assert ALPHABET == "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ"


def test_exports() -> None:
    assert sorted(cnpj.__all__) == sorted(
        [
            "Cnpj",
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
