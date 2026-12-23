from __future__ import annotations

from capibr.ie._rules import (
    MG_WEIGHTS,
    PE_OLD_WEIGHTS,
    RR_WEIGHTS,
    RULES,
    SP_WEIGHTS,
    cyclic,
    descending,
    ends_with,
    mod10,
    mod11,
    mod11_drop_ten,
    weighted_digit_sum,
    weighted_sum,
)
from capibr.ie._state import StateEnum


def test_weights() -> None:
    assert descending(8) == [9, 8, 7, 6, 5, 4, 3, 2]
    assert descending(1) == [2]
    assert cyclic(11, 9) == [4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2]
    assert cyclic(12, 11) == [3, 2, 11, 10, 9, 8, 7, 6, 5, 4, 3, 2]
    assert cyclic(8, 7) == [3, 2, 7, 6, 5, 4, 3, 2]
    assert MG_WEIGHTS == (1, 2, 1, 1, 2, 1, 2, 1, 2, 1, 2)
    assert PE_OLD_WEIGHTS == (5, 4, 3, 2, 1, 9, 8, 7, 6, 5, 4, 3, 2)
    assert RR_WEIGHTS == (1, 2, 3, 4, 5, 6, 7, 8)
    assert SP_WEIGHTS == (1, 3, 4, 5, 6, 7, 8, 10)


def test_sums() -> None:
    assert weighted_sum("123", [3, 2]) == 7
    assert weighted_sum("99", [9, 9]) == 162
    assert weighted_digit_sum("96", [2, 2]) == 1 + 8 + 1 + 2
    assert weighted_digit_sum("5", [1]) == 5


def test_modules() -> None:
    assert [mod11(n) for n in range(12)] == [0, 0, 9, 8, 7, 6, 5, 4, 3, 2, 1, 0]
    assert [mod11_drop_ten(n) for n in range(12)] == [1, 0, 9, 8, 7, 6, 5, 4, 3, 2, 1, 1]
    assert [mod10(n) for n in range(11)] == [0, 9, 8, 7, 6, 5, 4, 3, 2, 1, 0]


def test_ends_with() -> None:
    assert ends_with("12345", 4, 5)
    assert not ends_with("12345", 5, 4)
    assert ends_with("12345", 5)


def test_rules_lengths_and_prefixes() -> None:
    assert set(RULES) == {state.name for state in StateEnum}
    assert {uf: (rule.lengths, rule.prefix) for uf, rule in RULES.items()} == {
        "RO": ((9, 14), ""),
        "AC": ((13,), "01"),
        "AM": ((9,), "04"),
        "RR": ((9,), ""),
        "PA": ((9,), "15"),
        "AP": ((9,), "03"),
        "TO": ((9, 11), ""),
        "MA": ((9,), "12"),
        "PI": ((9,), ""),
        "CE": ((9,), ""),
        "RN": ((9, 10), "20"),
        "PB": ((9,), ""),
        "PE": ((9, 14), ""),
        "AL": ((9,), "24"),
        "SE": ((9,), ""),
        "BA": ((8, 9), ""),
        "MG": ((13,), ""),
        "ES": ((9,), ""),
        "RJ": ((8,), ""),
        "SP": ((12,), ""),
        "PR": ((10,), ""),
        "SC": ((9,), ""),
        "RS": ((10,), ""),
        "MS": ((9,), "28"),
        "MT": ((11,), ""),
        "GO": ((9,), ""),
        "DF": ((13,), "07"),
    }
