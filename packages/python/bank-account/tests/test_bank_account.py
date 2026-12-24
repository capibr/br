from __future__ import annotations

import re
from collections.abc import Callable, Iterator
from typing import Any, cast, get_args

import pytest

from capibr import bank_account
from capibr.bank_account import (
    BankAccountField,
    BankAccountReason,
    BankAccountResult,
    BranchAndAccount,
    ReasonCode,
    format,  # noqa: A004
    generate,
    is_supported,
    is_valid,
    strip,
    supported_banks,
    validate,
)
from capibr.bank_account._rules import (
    RULES,
    SANTANDER_WEIGHTS,
    mod10_itau,
    mod11_banco_do_brasil,
    mod11_bradesco,
    santander,
)
from capibr.core import use_source


@pytest.fixture(autouse=True)
def _restore_source() -> Iterator[None]:
    yield
    use_source(None)


def reason(bank: str | int, branch: str, account: str) -> str | None:
    result = validate(bank, branch, account)
    return None if result.reason is None else f"{result.field}:{result.reason}"


def sequence(numbers: list[int]) -> Callable[[int, int], int]:
    """Uma fonte que devolve ``numbers`` de novo e de novo."""
    calls = [0]

    def source(_minimum: int, _maximum: int) -> int:
        calls[0] += 1
        return numbers[(calls[0] - 1) % len(numbers)]

    return source


def test_types_and_rules() -> None:
    assert get_args(BankAccountReason) == (
        "invalid_format",
        "wrong_length",
        "bad_check_digit",
        "unsupported_bank",
    )
    assert get_args(BankAccountField) == ("bank", "branch", "account")
    assert SANTANDER_WEIGHTS == (9, 7, 3, 1, 0, 0, 9, 7, 1, 3, 1, 9, 7, 3)
    assert [(r.account_length, r.letter) for r in RULES.values()] == [
        (8, "X"),
        (8, ""),
        (7, "P"),
        (5, ""),
    ]
    assert RULES["033"].branch_dv is None
    assert RULES["341"].branch_dv is None


def test_check_digit_functions() -> None:
    assert mod11_banco_do_brasil("1234") == "3"
    assert mod11_banco_do_brasil("0006") == "X"
    assert mod11_banco_do_brasil("12345678") == "9"
    assert mod11_banco_do_brasil("100000000") == "9"  # peso 9 de novo depois do 2
    assert mod11_bradesco("0006") == ("0", "P")
    assert mod11_bradesco("0000") == ("0",)
    assert mod11_bradesco("9999") == ("6",)
    assert mod11_bradesco("1000000") == ("9",)  # peso 2 de novo depois do 7
    assert mod10_itau("005772192") == "0"
    assert mod10_itau("9") == "1"  # 18 conta 1 + 8
    assert mod10_itau("0") == "0"
    assert mod10_itau("50") == "5"  # peso 1 no segundo dígito
    assert santander("2001", "01038237") == "7"
    assert santander("9000", "00000000") == "9"


def test_reads_the_compe_code() -> None:
    for bank in (1, "1", "01", "001", " 001 ", "\t1\n", "\v1\f\r"):
        assert validate(bank, "1234-3", "12345678-9").bank == "001"
        assert is_supported(bank)


def test_unsupported_bank() -> None:
    for bank in ("104", 104, "260", "0001", 1000, -1, "", "abc", "1a", "0-01", "\u0661"):
        assert reason(bank, "1234", "1") == "bank:unsupported_bank"
        assert not is_supported(bank)
    assert validate("abc", "1", "2").bank is None
    assert validate("a1", "1", "2").bank is None
    assert validate(104, "1", "2").bank == "104"
    for other in (None, 1.5, 1.0, ["001"], b"001"):
        assert not is_supported(cast(Any, other))
        result = validate(cast(Any, other), "1234-3", "12345678-9")
        assert (result.valid, result.reason, result.bank) == (False, "unsupported_bank", None)


def test_lists_the_supported_banks_as_a_copy() -> None:
    banks = supported_banks()
    assert banks == ["001", "033", "237", "341"]
    banks.append("104")
    assert len(supported_banks()) == 4


def test_validation_order() -> None:
    assert reason("001", "1234-4", "12345678-0") == "branch:bad_check_digit"
    assert reason("001", "12A4-3", "12345678-0") == "branch:invalid_format"
    assert reason("001", "1234-3", "1A") == "account:invalid_format"
    assert reason("001", "1234-4", "1A") == "account:invalid_format"
    assert reason("001", "1234-4", "") == "account:wrong_length"
    assert reason("001", "12A", "1-9") == "branch:invalid_format"
    assert reason("341", "0057", "1234567A-0") == "account:invalid_format"


def test_branch_length() -> None:
    assert reason("341", "0057", "72192-0") is None
    assert reason("341", "057", "72192-0") == "branch:wrong_length"
    assert reason("341", "00057", "72192-0") == "branch:wrong_length"
    assert reason("341", "", "72192-0") == "branch:wrong_length"
    assert reason("001", "1234-3", "1-9") is None
    assert reason("001", "234-3", "1-9") == "branch:wrong_length"
    assert reason("001", "01234-3", "1-9") == "branch:wrong_length"
    assert reason("001", "", "1-9") == "branch:wrong_length"


def test_account_length() -> None:
    assert reason("341", "0057", "0") == "account:wrong_length"
    assert reason("341", "0057", "00072192-0") == "account:wrong_length"
    assert reason("341", "0057", "072192-0") == "account:wrong_length"
    assert reason("237", "9999-6", "01234567-4") == "account:wrong_length"
    assert reason("033", "2001", "001038237-7") == "account:wrong_length"
    assert reason("001", "1234-3", "012345678-9") == "account:wrong_length"
    assert reason("341", "0057", "2-8") is None  # um dígito, completado com zeros


def test_letter_only_where_the_bank_uses_it() -> None:
    assert reason("001", "0006-X", "1-9") is None
    assert reason("001", "0006-P", "1-9") == "branch:invalid_format"
    assert reason("237", "0006-P", "1-8") == "account:bad_check_digit"
    assert reason("237", "0006-X", "1-9") == "branch:invalid_format"
    assert reason("341", "0057", "72192-X") == "account:invalid_format"
    assert reason("033", "2001", "01038237-P") == "account:invalid_format"
    assert reason("341", "0057", "72192-S") == "account:invalid_format"
    assert reason("341", "0057", "72192-e") == "account:invalid_format"
    assert reason("001", "X006-X", "1-9") == "branch:invalid_format"
    assert reason("001", "0006-X", "X1-9") == "account:invalid_format"


def test_rejects_characters_that_strip_keeps() -> None:
    assert reason("001", "1234/3", "1-9") == "branch:invalid_format"
    assert reason("001", "1234-3", "1_9") == "account:invalid_format"
    assert reason("001", "1234-3", "\u0661-9") == "account:invalid_format"
    assert reason("341", "0\u06617", "72192-0") == "branch:invalid_format"


def test_values_that_are_not_strings_are_empty() -> None:
    result = validate("001", cast(Any, None), "1-9")
    assert (result.reason, result.field, result.branch) == ("wrong_length", "branch", "")
    result = validate("001", "1234-3", cast(Any, 123))
    assert (result.reason, result.field, result.account) == ("wrong_length", "account", "")


def test_result() -> None:
    assert validate("001", "1234-3", "12345678-9") == BankAccountResult(
        True, None, None, "001", "12343", "123456789"
    )
    bad = validate("001", "1234-3", "12345678-0")
    assert bad.reason == ReasonCode.BAD_CHECK_DIGIT.value
    assert bad.to_dict() == {
        "valid": False,
        "reason": "bad_check_digit",
        "field": "account",
        "bank": "001",
        "branch": "12343",
        "account": "123456780",
    }


def test_check_digits() -> None:
    assert is_valid("237", "0006-P", "0000006-P")
    assert is_valid("237", "0006-0", "0000006-0")
    assert not is_valid("237", "0006-1", "0000006-0")
    assert is_valid("237", "9999-6", "0000014-0")
    assert not is_valid("237", "9999-P", "0000014-0")
    assert is_valid("341", "0057", "72192-0")
    assert not is_valid("341", "0058", "72192-0")
    assert is_valid("341", "0058", "72192-9")
    assert is_valid("033", "2001", "01038237-7")
    assert not is_valid("033", "2002", "01038237-7")
    assert is_valid("001", "1234-3", "12345678-9")
    assert is_valid("001", "0001-9", "12345678-9")
    assert is_valid("237", "9999-6", "1234567-4")
    assert is_valid("237", "0001-9", "1234567-4")


def test_strip() -> None:
    assert strip(" 12.345-x\t") == "12345X"
    assert strip("\v1\n2\f3\r") == "123"
    assert strip("1234-p") == "1234P"
    assert strip("\u00f11") == "\u00f11"
    assert strip("1/2_3") == "1/2_3"
    assert strip(cast(Any, None)) == ""


def test_format() -> None:
    assert format("001", "1234-3", "1-9") == BranchAndAccount("1234-3", "00000001-9")
    assert format("341", "57", "72192-0") == BranchAndAccount("57", "72192-0")
    assert format("341", "0057", "72192-0") == BranchAndAccount("0057", "72192-0")
    assert format("237", "9999-6", "14-0") == BranchAndAccount("9999-6", "0000014-0")
    assert format("033", "2001", "1038237-7").to_dict() == {
        "branch": "2001",
        "account": "01038237-7",
    }
    assert format("001", "1234-0", "1-0") == BranchAndAccount("1234-0", "00000001-0")
    assert format("001", "12", "1A-0") == BranchAndAccount("12", "1A0")
    assert format("104", "1234", "1-0") == BranchAndAccount("1234", "10")
    assert format(1, " 1234-3 ", "1.9") == BranchAndAccount("1234-3", "00000001-9")


def test_generates_valid_accounts_of_each_bank() -> None:
    for bank in supported_banks():
        for _ in range(50):
            generated = generate(bank)
            assert is_valid(bank, generated.branch, generated.account), generated
            assert re.fullmatch("[0-9]{4}[0-9XP]?", generated.branch)
            assert re.fullmatch("[0-9]+[0-9XP]", generated.account)


def test_draws_the_branch_and_the_full_length_account() -> None:
    use_source(lambda minimum, _maximum: minimum)
    assert generate("001") == BranchAndAccount("00000", "000000000")
    assert generate(1, formatted=True) == BranchAndAccount("0000-0", "00000000-0")
    assert generate("033") == BranchAndAccount("0000", "000000000")
    assert generate("237", formatted=True) == BranchAndAccount("0000-0", "0000000-0")
    assert generate("341", formatted=True) == BranchAndAccount("0000", "00000-0")
    assert generate("341", formatted=False) == BranchAndAccount("0000", "000000")


def test_gives_a_bradesco_remainder_of_1_as_0() -> None:
    draws = [0, 0, 0, 6, 0, 0, 0, 0, 0, 0, 6]
    use_source(sequence(draws))
    assert generate("237") == BranchAndAccount("00060", "00000060")
    use_source(sequence(draws))
    assert generate("001", formatted=True) == BranchAndAccount("0006-X", "00000060-4")


def test_raises_for_a_bank_that_is_not_supported() -> None:
    with pytest.raises(ValueError, match=r"^conta-bancaria: unsupported bank '104'$"):
        generate("104")
    with pytest.raises(ValueError, match=r"^conta-bancaria: unsupported bank 104$"):
        generate(104)


def test_exports() -> None:
    assert sorted(bank_account.__all__) == sorted(
        [
            "BranchAndAccount",
            "BankAccountField",
            "BankAccountReason",
            "BankAccountResult",
            "ReasonCode",
            "format",
            "generate",
            "is_supported",
            "is_valid",
            "strip",
            "supported_banks",
            "validate",
        ]
    )
