from __future__ import annotations

from typing import Any, cast

import pytest

from capibr import ie
from capibr.ie import (
    DocumentMeta,
    Ie,
    InvalidStateRuleError,
    InvalidStateRuleException,
    ReasonCode,
    StateEnum,
    ValidationError,
    ValidationResult,
)
from capibr.ie._state import TRIMMED, resolve_uf


def reason(value: str, state: str) -> ReasonCode | None:
    return Ie(value, state).validate().reason


def test_state_enum_holds_the_27_ibge_codes() -> None:
    assert {state.name: state.value for state in StateEnum} == {
        "RO": 11,
        "AC": 12,
        "AM": 13,
        "RR": 14,
        "PA": 15,
        "AP": 16,
        "TO": 17,
        "MA": 21,
        "PI": 22,
        "CE": 23,
        "RN": 24,
        "PB": 25,
        "PE": 26,
        "AL": 27,
        "SE": 28,
        "BA": 29,
        "MG": 31,
        "ES": 32,
        "RJ": 33,
        "SP": 35,
        "PR": 41,
        "SC": 42,
        "RS": 43,
        "MS": 50,
        "MT": 51,
        "GO": 52,
        "DF": 53,
    }


def test_resolves_every_state_by_code_member_and_name() -> None:
    for state in StateEnum:
        assert resolve_uf(state) == state.name
        assert resolve_uf(state.value) == state.name
        assert resolve_uf(str(state.value)) == state.name
        assert resolve_uf(f"0{state.value}") == state.name
        assert resolve_uf(state.name) == state.name
        assert resolve_uf(state.name.lower()) == state.name


def test_resolves_a_trimmed_string() -> None:
    assert TRIMMED == " \t\n\r\0\v"
    assert resolve_uf(" \t\n\r\0\vsp \t\n\r\0\v") == "SP"
    assert resolve_uf(" 35\n") == "SP"
    # Só o que o trim() do PHP remove: form feed e espaços Unicode ficam.
    assert resolve_uf("\fSP") is None
    assert resolve_uf("\u00a0SP") is None
    assert resolve_uf("35\u00a0") is None


def test_uppercases_ascii_letters_only() -> None:
    assert resolve_uf("sP") == "SP"
    assert resolve_uf("\u017fp") is None  # s longo: str.upper() daria "S"


def test_reads_ascii_digits_only_as_a_code() -> None:
    assert resolve_uf("\u0663\u0665") is None  # 35 em dígitos arábico-índicos
    assert resolve_uf("\uff13\uff15") is None  # 35 em dígitos de largura total
    assert resolve_uf("0" * 5000 + "35") == "SP"
    assert resolve_uf("0") is None
    assert resolve_uf("00") is None
    assert resolve_uf("350") is None
    assert resolve_uf("3" * 5000) is None


def test_names_no_state_for_anything_else() -> None:
    for state in ("XX", "", "S P", "__members__", "name", "value", "+35", "-35", "3.5"):
        assert resolve_uf(state) is None
    for other in (0, 1, 99, -35, 350, True, None, 35.0, b"SP", ["SP"]):
        assert resolve_uf(other) is None


def test_an_unknown_state_raises_with_the_normalized_value() -> None:
    with pytest.raises(InvalidStateRuleError) as caught:
        Ie("343.173.196-450", "XX")
    assert caught.value.document == "ie"
    assert caught.value.reason is ReasonCode.UNKNOWN_UF
    assert caught.value.normalized == "343173196450"
    assert str(caught.value) == "ie: unknown_uf"
    assert isinstance(caught.value, ValidationError)
    assert InvalidStateRuleException is InvalidStateRuleError


def test_the_error_defaults() -> None:
    error = InvalidStateRuleError()
    assert error.document == "ie"
    assert error.normalized == ""
    assert error.reason is ReasonCode.UNKNOWN_UF


def test_rich_result_echoes_the_uf() -> None:
    assert Ie("343.173.196.450", 35).validate() == ValidationResult(
        True, None, "343173196450", DocumentMeta(uf="SP")
    )
    assert Ie("343173196450", StateEnum.SP).validate().meta == DocumentMeta(uf="SP")


def test_checks_length_prefix_and_repetition_before_the_rule() -> None:
    assert reason("041162765", "AM") is None
    assert reason("04116276", "AM") is ReasonCode.BAD_CHECK_DIGIT  # tamanho
    assert reason("051162765", "AM") is ReasonCode.BAD_CHECK_DIGIT  # prefixo
    assert reason("000000000", "CE") is ReasonCode.BAD_CHECK_DIGIT  # um dígito repetido
    assert reason("", "CE") is ReasonCode.BAD_CHECK_DIGIT


def test_sp_rural_producer_has_only_the_first_check_digit() -> None:
    assert reason("P-01100424.3/002", "SP") is None
    assert reason("p011004243002", "SP") is None
    assert reason(" \t\0P011004243002", "SP") is None
    assert reason("011004243002", "SP") is ReasonCode.BAD_CHECK_DIGIT
    assert reason("\fP011004243002", "SP") is ReasonCode.BAD_CHECK_DIGIT
    assert reason("X011004243002", "SP") is ReasonCode.BAD_CHECK_DIGIT
    assert reason("110042490114", "SP") is None
    assert reason("P110042490114", "SP") is None
    assert reason("P110042491114", "SP") is ReasonCode.BAD_CHECK_DIGIT


def test_lists_override_the_rule() -> None:
    assert Ie("123", "SP").allow_list(["1.2.3"]).validate() == ValidationResult(
        True, None, "123", None
    )
    assert Ie("343173196450", "SP").deny_list(["343.173.196.450"]).validate().reason is (
        ReasonCode.DENIED
    )


def test_validate_or_fail() -> None:
    assert Ie("343173196450", "SP").validate_or_fail() is None  # type: ignore[func-returns-value]
    with pytest.raises(ValidationError) as caught:
        Ie("343.173.196.451", "SP").validate_or_fail()
    assert caught.value.document == "ie"
    assert caught.value.reason is ReasonCode.BAD_CHECK_DIGIT
    assert caught.value.normalized == "343173196451"


def test_raw_strip_and_format() -> None:
    doc = Ie(" 343.173.196.450 ", "sp")
    assert doc.raw() == " 343.173.196.450 "
    assert doc.strip() == "343173196450"
    assert doc.format() == "343173196450"


def test_a_value_that_is_not_a_str_is_invalid_format() -> None:
    assert ie.validate(cast(Any, None), "SP") == ValidationResult(
        False, ReasonCode.INVALID_FORMAT, "", None
    )
    assert ie.strip(cast(Any, None)) == ""
    assert ie.strip(cast(Any, 35)) == ""


def test_module_functions() -> None:
    assert ie.validate("343173196450", "SP").meta == DocumentMeta(uf="SP")
    assert ie.is_valid("343173196450", "SP") is True
    assert ie.is_valid("343173196451", "SP") is False
    assert ie.format("343.173.196.450", "SP") == "343173196450"
    assert ie.strip("343.173.196.450\u0663") == "343173196450"
    for call in (
        lambda: ie.validate("343173196450", "XX"),
        lambda: ie.is_valid("343173196450", "XX"),
        lambda: ie.format("343173196450", "XX"),
        lambda: ie.generate("XX"),
    ):
        with pytest.raises(InvalidStateRuleError):
            call()


def test_exports() -> None:
    assert sorted(ie.__all__) == sorted(
        [
            "DocumentMeta",
            "Ie",
            "InvalidStateRuleError",
            "InvalidStateRuleException",
            "ReasonCode",
            "StateEnum",
            "StateInput",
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


@pytest.mark.parametrize(
    ("state", "valid", "wrong_first_digit"),
    [
        ("AC", "0100806232010", "0100806232060"),
        ("DF", "0760562873480", "0760562873420"),
        ("MG", "4904659313320", "4904659313380"),
        ("PE", "205508120", "205508170"),
        ("PR", "3697121870", "3697121810"),
        ("BA", "150183787", "150183707"),
    ],
)
def test_checks_the_first_of_two_check_digits_on_its_own(
    state: str, valid: str, wrong_first_digit: str
) -> None:
    # Só o primeiro DV está errado: o último ainda confere com o próprio cálculo.
    assert reason(valid, state) is None
    assert reason(wrong_first_digit, state) is ReasonCode.BAD_CHECK_DIGIT
