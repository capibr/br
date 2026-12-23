from __future__ import annotations

from typing import Any, cast

import pytest

from capibr import pix
from capibr.pix import DocumentMeta, Pix, ReasonCode, ValidationError, ValidationResult
from capibr.pix._pix import DDDS, EMAIL, EMAIL_MAX_LENGTH, EVP, PHONE, TRIMMED


def reason(value: str) -> ReasonCode | None:
    return Pix(value).validate().reason


def key_type(value: str) -> str | None:
    meta = Pix(value).validate().meta
    return None if meta is None else meta.key_type


def test_detects_each_key_type() -> None:
    assert key_type("52998224725") == "cpf"
    assert key_type("84773274000103") == "cnpj"
    assert key_type("pix@bcb.gov.br") == "email"
    assert key_type("+5511987654321") == "phone"
    assert key_type("550e8400-e29b-41d4-a716-446655440000") == "evp"


def test_rich_result_with_the_key_type() -> None:
    assert Pix(" pix@bcb.gov.br ").validate() == ValidationResult(
        True, None, "pix@bcb.gov.br", DocumentMeta(key_type="email")
    )


def test_cpf_and_cnpj_keys_go_through_their_validators() -> None:
    assert reason("52998224724") is ReasonCode.BAD_CHECK_DIGIT
    assert reason("11111111111") is ReasonCode.BAD_CHECK_DIGIT
    assert reason("84773274000104") is ReasonCode.BAD_CHECK_DIGIT
    assert reason("00000000000000") is ReasonCode.BAD_CHECK_DIGIT


def test_cpf_and_cnpj_keys_are_unmasked_digits() -> None:
    for value in ("529.982.247-25", "84.773.274/0001-03", "12ABC34501DE35", "5299822472"):
        assert reason(value) is ReasonCode.INVALID_FORMAT
    assert reason("5299822472\u0665") is ReasonCode.INVALID_FORMAT
    assert reason("847732740001030") is ReasonCode.INVALID_FORMAT


def test_email_shape_and_length() -> None:
    assert reason("a.b+c@d-e.f.g") is None
    assert reason("jo\u00e3o@exemplo.com.br") is None
    for value in (
        "notanemail@",
        "@bcb.gov.br",
        "pix@bcb",
        "pix@bcb.",
        "a@b@c.d",
        "pix @bcb.gov.br",
    ):
        assert reason(value) is ReasonCode.INVALID_FORMAT
    for space in ("\t", "\n", "\v", "\f", "\r"):
        assert reason(f"pix@bcb{space}gov.br") is ReasonCode.INVALID_FORMAT
    assert reason("pix@bcb.gov\u00a0br") is None  # só espaço em branco ASCII é recusado
    assert reason("a" * 71 + "@x.com") is None
    assert reason("a" * 72 + "@x.com") is ReasonCode.INVALID_FORMAT


def test_counts_the_email_length_in_utf8_bytes() -> None:
    assert reason("\u00e9" + "a" * 69 + "@x.com") is None
    assert reason("\u00e9\u00e9" + "a" * 68 + "@x.com") is ReasonCode.INVALID_FORMAT
    # Um surrogate solto ocupa três bytes, como o U+FFFD do TextEncoder.
    assert reason("\ud800" + "a" * 68 + "@x.com") is None
    assert reason("\ud800" + "a" * 69 + "@x.com") is ReasonCode.INVALID_FORMAT


def test_phone_in_e164() -> None:
    for value in ("+5511987654321", "+12025550123", "+551", "+111111111111111"):
        assert reason(value) is None
    for value in ("+55", "+1111111111111111", "+0511987654321", "++55119", "+55 11 98765-4321"):
        assert reason(value) is ReasonCode.INVALID_FORMAT
    assert reason("+5511\u0669") is ReasonCode.INVALID_FORMAT
    assert reason("5511987654321") is ReasonCode.INVALID_FORMAT


def test_random_key_is_a_uuid_in_any_case() -> None:
    assert reason("F81D4FAE-7DEC-11D0-A765-00A0C91E6BF6") is None
    assert reason("f81d4fae-7dec-11d0-a765-00a0c91e6bf6") is None
    for value in (
        "550e8400-e29b-41d4-a716-44665544000g",
        "550e8400e29b41d4a716446655440000",
        "550e8400-e29b-41d4-a716-4466554400000",
        "not-a-uuid-value",
    ):
        assert reason(value) is ReasonCode.INVALID_FORMAT


def test_trims_what_php_trims_and_nothing_else() -> None:
    assert TRIMMED == " \t\n\r\0\v"
    assert Pix("\0\v 52998224725 \t\n\r").strip() == "52998224725"
    assert Pix("\f52998224725").strip() == "\f52998224725"
    assert Pix("\u00a052998224725").strip() == "\u00a052998224725"
    assert reason("   ") is ReasonCode.INVALID_FORMAT
    assert reason("") is ReasonCode.INVALID_FORMAT


def test_patterns_and_limits() -> None:
    hexa = "[0-9a-fA-F]"
    assert EVP.pattern == f"{hexa}{{8}}-{hexa}{{4}}-{hexa}{{4}}-{hexa}{{4}}-{hexa}{{12}}"
    assert PHONE.pattern == r"\+[1-9][0-9]{2,14}"
    assert EMAIL.pattern == r"[^@\t\n\v\f\r ]+@[^@\t\n\v\f\r ]+\.[^@\t\n\v\f\r ]+"
    assert EMAIL_MAX_LENGTH == 77
    assert len(DDDS) == 67
    assert len(set(DDDS)) == 67
    assert DDDS[0] == "11"
    assert DDDS[-1] == "99"
    assert all(len(ddd) == 2 and "1" <= ddd[0] <= "9" and ddd[1] != "0" for ddd in DDDS)


def test_lists_override_the_check() -> None:
    assert Pix("abc").allow_list([" abc "]).validate() == ValidationResult(True, None, "abc", None)
    assert Pix("pix@bcb.gov.br").deny_list(["  pix@bcb.gov.br"]).validate().reason is (
        ReasonCode.DENIED
    )


def test_validate_or_fail() -> None:
    assert Pix("52998224725").validate_or_fail() is None  # type: ignore[func-returns-value]
    with pytest.raises(ValidationError) as caught:
        Pix(" 52998224724 ").validate_or_fail()
    assert caught.value.document == "pix"
    assert caught.value.reason is ReasonCode.BAD_CHECK_DIGIT
    assert caught.value.normalized == "52998224724"


def test_raw_strip_and_format() -> None:
    doc = Pix("  Pix@Bcb.Gov.Br \n")
    assert doc.raw() == "  Pix@Bcb.Gov.Br \n"
    assert doc.strip() == "Pix@Bcb.Gov.Br"
    assert doc.format() == "Pix@Bcb.Gov.Br"


def test_module_functions() -> None:
    assert pix.validate("+5511987654321").meta == DocumentMeta(key_type="phone")
    assert pix.is_valid("52998224725") is True
    assert pix.is_valid("52998224724") is False
    assert pix.format(" 52998224725 ") == "52998224725"
    assert pix.strip(" 52998224725 ") == "52998224725"


def test_a_value_that_is_not_a_str_is_invalid_format() -> None:
    assert pix.validate(cast(Any, None)) == ValidationResult(
        False, ReasonCode.INVALID_FORMAT, "", None
    )


def test_exports() -> None:
    assert sorted(pix.__all__) == sorted(
        [
            "DocumentMeta",
            "Pix",
            "PixKeyType",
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
