"""Paridade: spec/ncm.json, lido por toda linguagem. Casos novos ou mudados só nesse JSON."""

from __future__ import annotations

import json
from pathlib import Path
from typing import Any

import pytest

from capibr import ncm
from capibr.ncm import _data


def find_spec(start: Path, file: str) -> Path:
    """Sobe a partir de ``start`` até o ``spec/<file>`` mais próximo (funciona em ``mutants/``)."""
    for directory in (start, *start.parents):
        candidate = directory / "spec" / file
        if candidate.is_file():
            return candidate
    raise FileNotFoundError(f"spec/{file} not found above {start}")


def numbered(cases: list[Any]) -> list[str]:
    """Ids simples (``case0``, ``case1``...), que o mutmut consegue repassar ao pytest."""
    return [f"case{i}" for i in range(len(cases))]


SPEC: dict[str, Any] = json.loads(
    find_spec(Path(__file__).parent, "ncm.json").read_text(encoding="utf-8")
)


def test_find_spec_reports_a_missing_file(tmp_path: Path) -> None:
    with pytest.raises(FileNotFoundError, match=r"spec/nope\.json not found above"):
        find_spec(tmp_path, "nope.json")


def test_is_the_ncm_spec_with_the_counts_of_the_embedded_data() -> None:
    counts = SPEC["counts"]
    assert SPEC["document"] == "ncm"
    assert len(_data.ROWS) == counts["items"]
    assert len(_data.LEAVES) == counts["codes"]
    assert len([code for code in _data.ROWS if len(code) == 2]) == counts["chapters"]
    assert sum(len(periods) for periods in _data.PERIODS.values()) == counts["endedPeriods"]


@pytest.mark.parametrize("case", SPEC["cases"], ids=numbered(SPEC["cases"]))
def test_is_valid_and_find(case: dict[str, Any]) -> None:
    assert ncm.is_valid(case["input"]) is case["valid"]
    found = ncm.find(case["input"])
    assert (None if found is None else found.to_dict()) == case.get("find")


@pytest.mark.parametrize("case", SPEC["format"], ids=numbered(SPEC["format"]))
def test_format(case: dict[str, Any]) -> None:
    assert ncm.format(case["input"]) == case["formatted"]


@pytest.mark.parametrize("case", SPEC["chapter"], ids=numbered(SPEC["chapter"]))
def test_chapter(case: dict[str, Any]) -> None:
    found = ncm.chapter(case["input"])
    assert (None if found is None else found.to_dict()) == case["chapter"]


@pytest.mark.parametrize("case", SPEC["search"], ids=numbered(SPEC["search"]))
def test_search(case: dict[str, Any]) -> None:
    found = (
        ncm.search(case["text"]) if "limit" not in case else ncm.search(case["text"], case["limit"])
    )
    assert [info.code for info in found] == case["codes"]


@pytest.mark.parametrize("limit", SPEC["searchLimitErrors"])
def test_search_rejects_the_limit(limit: int) -> None:
    with pytest.raises(ValueError, match="The limit must be a positive integer"):
        ncm.search("cavalos", limit)


@pytest.mark.parametrize("case", SPEC["isValidOn"], ids=numbered(SPEC["isValidOn"]))
def test_is_valid_on(case: dict[str, Any]) -> None:
    assert ncm.is_valid_on(case["input"], case["date"]) is case["valid"]


@pytest.mark.parametrize("date", SPEC["dateErrors"], ids=numbered(SPEC["dateErrors"]))
def test_is_valid_on_rejects_the_date(date: str) -> None:
    with pytest.raises(ValueError):  # noqa: PT011 (a mensagem muda conforme o erro)
        ncm.is_valid_on("01012100", date)
