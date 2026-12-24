from __future__ import annotations

import re
from collections.abc import Iterator
from typing import Any, cast, get_args

import pytest

from capibr import rg
from capibr.core import UFS, use_source
from capibr.rg import (
    DocumentMeta,
    ReasonCode,
    Rg,
    RgInfo,
    RgType,
    ValidationError,
    ValidationResult,
)
from capibr.rg._rg import SEPARATORS, SHAPE


@pytest.fixture(autouse=True)
def _restore_source() -> Iterator[None]:
    yield
    use_source(None)


def reason(value: str, *, uf: str | None = None, cin: bool = False) -> ReasonCode | None:
    return Rg(value, uf=uf, cin=cin).validate().reason


def test_constants() -> None:
    assert SEPARATORS.pattern == r"[\t\n\v\f\r ./-]"
    assert SHAPE.pattern == "[0-9]*X?"
    assert get_args(RgType) == ("rg", "cin")


def test_accepts_digits_optionally_ending_in_x_from_5_to_14_characters() -> None:
    assert reason("1234") is ReasonCode.WRONG_LENGTH
    assert reason("12345") is None
    assert reason("1234X") is None
    assert reason("12345678901234") is None
    assert reason("123456789012345") is ReasonCode.WRONG_LENGTH
    assert reason("1234567890123X") is None
    assert reason("1234567890123XX") is ReasonCode.INVALID_FORMAT
    assert reason("") is ReasonCode.WRONG_LENGTH


def test_takes_x_at_the_end_only_in_any_case() -> None:
    assert reason("12345678x") is None
    assert Rg("12345678x").strip() == "12345678X"
    for value in ("X12345678", "1234X5678", "12345678Y", "ABCDEFGH"):
        assert reason(value) is ReasonCode.INVALID_FORMAT


def test_drops_ascii_whitespace_dots_hyphens_and_slashes() -> None:
    for sep in ("\t", "\n", "\v", "\f", "\r", " ", ".", "-", "/"):
        assert Rg(f"12{sep}345{sep}678{sep}9").strip() == "123456789"


def test_keeps_any_other_character() -> None:
    for other in ("_", ",", "\\", "(", "\0", "\u00a0", "\u2028", "\uff11", "\u00e9", "\u0661"):
        value = f"12345678{other}"
        assert Rg(value).strip() == value
        assert reason(value) is ReasonCode.INVALID_FORMAT
    assert Rg("ab").strip() == "AB"
    assert Rg("\u017f").strip() == "\u017f"


def test_has_no_mask() -> None:
    assert Rg("12.345.678-9").format() == "123456789"
    assert Rg("12.345.678-9", uf="SP").format() == "123456789"


def test_accepts_the_27_ufs_in_any_case() -> None:
    for uf in UFS:
        assert Rg("123456789", uf=uf).validate().meta == DocumentMeta(uf=uf, type="rg")
        assert Rg("123456789", uf=uf.lower()).validate().meta == DocumentMeta(uf=uf, type="rg")
    for sep in ("\t", "\n", "\v", "\0", "\r", " "):
        assert Rg("123456789", uf=f"{sep}sp{sep}").info() == RgInfo("rg", "SP", False)


def test_inner_whitespace_and_the_form_feed_are_unknown_uf() -> None:
    for sep in ("\t", "\n", "\v", "\f", "\r", " "):
        assert reason("123456789", uf=f"s{sep}p") is ReasonCode.UNKNOWN_UF
    assert reason("123456789", uf="\fsp") is ReasonCode.UNKNOWN_UF


def test_a_value_that_names_no_state_is_unknown_uf_after_the_shape() -> None:
    for uf in ("XX", "", "35", "\u017fp", "S\u00a0P", "\u00dfP"):
        assert reason("123456789", uf=uf) is ReasonCode.UNKNOWN_UF
    assert reason("1234", uf="XX") is ReasonCode.WRONG_LENGTH


def test_a_missing_or_non_string_state_is_none() -> None:
    assert Rg("123456789").info() == RgInfo("rg", None, False)
    assert Rg("123456789", uf=None).info() == RgInfo("rg", None, False)
    assert Rg("123456789", uf=cast(Any, 35)).info() == RgInfo("rg", None, False)


def test_cin() -> None:
    cin = Rg("529.982.247-25", cin=True, uf="SP")
    assert cin.validate() == ValidationResult(
        True, None, "52998224725", DocumentMeta(uf="SP", type="cin")
    )
    assert cin.info() == RgInfo("cin", "SP", True)
    assert cin.info() is not None
    assert RgInfo("cin", "SP", True).to_dict() == {"type": "cin", "uf": "SP", "checked": True}
    assert cin.format() == "529.982.247-25"
    assert cin.strip() == "52998224725"
    assert Rg("529 982 247 25x", cin=True).strip() == "52998224725"


def test_cin_gives_the_cpf_reasons() -> None:
    assert reason("529.982.247-24", cin=True) is ReasonCode.BAD_CHECK_DIGIT
    assert reason("000.000.000-00", cin=True) is ReasonCode.KNOWN_INVALID
    assert reason("529.982.247", cin=True) is ReasonCode.WRONG_LENGTH
    assert reason("529.982.247-25", cin=True, uf="XX") is ReasonCode.UNKNOWN_UF


def test_cin_is_off_unless_true() -> None:
    assert Rg("529.982.247-24").is_valid()
    assert Rg("529.982.247-24", cin=cast(Any, "yes")).is_valid()
    found = Rg("529.982.247-24", cin=False).info()
    assert found is not None
    assert not found.checked


def test_info_lists_and_exceptions() -> None:
    assert Rg("1234").info() is None
    allowed = Rg("12").allow_list(["12"])
    assert allowed.is_valid()
    assert allowed.info() is None
    assert Rg("12.345.678-x").deny_list(["12345678X"]).validate().reason is ReasonCode.DENIED
    denied = Rg("52998224725", cin=True).deny_list(["529.982.247-25"])
    assert denied.validate().reason is ReasonCode.DENIED
    Rg("123456789").validate_or_fail()
    with pytest.raises(ValidationError) as caught:
        Rg("1234").validate_or_fail()
    assert caught.value.document == "rg"
    assert caught.value.reason is ReasonCode.WRONG_LENGTH
    assert reason(cast(Any, None)) is ReasonCode.INVALID_FORMAT
    assert not Rg(cast(Any, 123456789)).is_valid()


def test_generates_9_random_digits_for_an_rg() -> None:
    for _ in range(500):
        value = Rg.generate()
        assert re.fullmatch("[0-9]{9}", value)
        assert Rg(value).is_valid()
    use_source(lambda minimum, _maximum: minimum)
    assert Rg.generate(cin=False, formatted=True) == "000000000"
    assert Rg.generate(cin=cast(Any, "yes")) == "000000000"


def test_generates_a_cpf_for_a_cin() -> None:
    for _ in range(500):
        value = Rg.generate(cin=True)
        assert re.fullmatch("[0-9]{11}", value)
        assert Rg(value, cin=True).is_valid()
        masked = Rg.generate(cin=True, formatted=True)
        assert re.fullmatch(r"[0-9]{3}\.[0-9]{3}\.[0-9]{3}-[0-9]{2}", masked)
        assert Rg(masked, cin=True).is_valid()


def test_module_functions() -> None:
    assert rg.is_valid("12.345.678-9")
    assert rg.is_valid("12.345.678-9", uf="sp")
    assert not rg.is_valid("12.345.678-9", uf="XX")
    assert rg.is_valid("529.982.247-25", cin=True)
    assert not rg.is_valid("529.982.247-24", cin=True)
    assert rg.validate("1234").reason is ReasonCode.WRONG_LENGTH
    assert rg.validate("12345", uf="RJ").meta == DocumentMeta(uf="RJ", type="rg")
    assert rg.validate("52998224725", cin=True).meta == DocumentMeta(type="cin")
    assert rg.info("12345", uf="RJ") == RgInfo("rg", "RJ", False)
    assert rg.info("52998224725", uf="RJ", cin=True) == RgInfo("cin", "RJ", True)
    assert rg.format("52998224725", cin=True) == "529.982.247-25"
    assert rg.format("52998224725") == "52998224725"
    assert rg.strip("12.345-x") == "12345X"
    assert rg.strip("529.982.247-25x", cin=True) == "52998224725"
    assert re.fullmatch("[0-9]{9}", rg.generate())
    assert re.fullmatch("[0-9]{11}", rg.generate(cin=True))
    assert "." in rg.generate(cin=True, formatted=True)


def test_exports() -> None:
    assert sorted(rg.__all__) == sorted(
        [
            "DocumentMeta",
            "ReasonCode",
            "Rg",
            "RgInfo",
            "RgType",
            "ValidationError",
            "ValidationException",
            "ValidationResult",
            "format",
            "generate",
            "info",
            "is_valid",
            "strip",
            "validate",
        ]
    )
