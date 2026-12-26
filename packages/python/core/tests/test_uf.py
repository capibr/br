"""Testes de normalize_uf() e UFS."""

from __future__ import annotations

import pytest

from capibr.core import UFS, normalize_uf


def test_ufs_lists_the_states_and_the_federal_district_in_order() -> None:
    assert len(UFS) == 27
    assert list(UFS) == sorted(UFS)
    assert UFS[0] == "AC"
    assert UFS[26] == "TO"
    assert "DF" in UFS


@pytest.mark.parametrize("uf", UFS)
def test_accepts_every_uf_in_any_case(uf: str) -> None:
    assert normalize_uf(uf) == uf
    assert normalize_uf(uf.lower()) == uf


@pytest.mark.parametrize(
    ("value", "uf"),
    [
        (" Sp ", "SP"),
        ("\t df\n", "DF"),
        ("\0mt\0", "MT"),
        ("\x0bRJ\r", "RJ"),
        ("  \t\n\r\0\x0bba\x0b\0\r\n\t  ", "BA"),
        ("sP", "SP"),
    ],
)
def test_trims_the_php_trim_set_and_uppercases_ascii(value: str, uf: str) -> None:
    assert normalize_uf(value) == uf


@pytest.mark.parametrize(
    "value",
    [
        "",
        " ",
        " \t\n\r\0\x0b",
        "\fSP",
        "SP\f",
        "S P",
        "S\u00a0P",
        "\u00a0SP",
        "SP\u2003",
        "\ufeffSP",
        "\uff33\uff30",
        "\u017fp",
        "XX",
        "S",
        "SPP",
        "SP1",
        "São Paulo",
        "constructor",
        "__proto__",
    ],
)
def test_rejects_a_value_that_names_no_state(value: str) -> None:
    assert normalize_uf(value) is None
