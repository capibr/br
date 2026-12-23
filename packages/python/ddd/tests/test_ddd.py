from __future__ import annotations

import json
from decimal import Decimal
from pathlib import Path
from typing import Any, cast

import pytest

from capibr import ddd
from capibr.ddd import DddInfo, all, by_uf, info, is_valid  # noqa: A004
from capibr.ddd._codes import CODES
from capibr.ddd._ddd import AROUND, BY_CODE, DDD, WHITESPACE


def find_source(start: Path) -> Path:
    """Walks up from ``start`` to packages/js/ddd/scripts/codigos-nacionais.json."""
    for directory in (start, *start.parents):
        candidate = directory / "js" / "ddd" / "scripts" / "codigos-nacionais.json"
        if candidate.is_file():
            return candidate
    raise FileNotFoundError(f"codigos-nacionais.json not found above {start}")


def test_codes_are_the_json_regenerated() -> None:
    source = json.loads(find_source(Path(__file__).parent).read_text(encoding="utf-8"))
    assert [entry.to_dict() for entry in CODES] == source["codes"]


def test_find_source_reports_a_missing_file(tmp_path: Path) -> None:
    with pytest.raises(FileNotFoundError, match=r"codigos-nacionais\.json not found above"):
        find_source(tmp_path)


def test_constants() -> None:
    assert list(BY_CODE) == [entry.ddd for entry in CODES]
    assert AROUND.pattern == r"[\t\n\v\f\r ()]"
    assert DDD.pattern == "0?([0-9]{2})"
    assert WHITESPACE.pattern == r"[\t\n\v\f\r ]"


def test_info() -> None:
    assert info("11") == DddInfo(
        "11",
        "SP",
        ("SP",),
        ("São Paulo", "Guarulhos", "Osasco", "Santo André", "São Bernardo do Campo"),
    )
    assert info(61) == DddInfo(
        "61", "DF", ("DF", "GO"), ("Brasília", "Luziânia", "Valparaíso de Goiás")
    )
    entry = info(" (061) ")
    assert entry is not None
    assert entry.to_dict() == {
        "ddd": "61",
        "uf": "DF",
        "ufs": ["DF", "GO"],
        "cities": ["Brasília", "Luziânia", "Valparaíso de Goiás"],
    }
    assert info("10") is None
    assert info(10) is None


def test_reads_a_ddd_as_typed() -> None:
    for value in ("11", "(11)", " ( 11 ) ", "011", "0 11", "\t11\n", "\v\f\r11", "(011)", 11):
        assert is_valid(value), value
    for value in (
        "",
        "1",
        "111",
        "0011",
        "1a",
        "a1",
        "+55",
        "11.",
        "1-1",
        "\u0661\u0661",
        "11\u00a0",
    ):
        assert not is_valid(value), value
    for other in (11.0, True, None, b"11", -11, 0, 100, Decimal(11)):
        assert not is_valid(cast(Any, other)), other


def test_by_uf() -> None:
    assert by_uf("GO") == ["61", "62", "64"]
    assert by_uf("DF") == ["61"]
    assert by_uf("sp") == [f"{n}" for n in range(11, 20)]
    assert by_uf(" g o\t\n\v\f\r") == ["61", "62", "64"]
    assert by_uf("XX") == []
    assert by_uf("") == []
    assert by_uf("S\u00e3o") == []
    assert by_uf("\u017fP") == []  # the long s is not an ASCII letter
    assert by_uf("SP\u00a0") == []
    assert by_uf(cast(Any, None)) == []


def test_all() -> None:
    codes = all()
    assert len(codes) == 67
    assert codes == list(CODES)
    assert [entry.ddd for entry in codes] == sorted(entry.ddd for entry in codes)
    codes.clear()
    assert len(all()) == 67


def test_exports() -> None:
    assert sorted(ddd.__all__) == ["DddInfo", "all", "by_uf", "info", "is_valid"]
