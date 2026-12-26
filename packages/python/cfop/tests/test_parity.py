"""Paridade: spec/cfop.json, lido por toda linguagem. Casos novos ou mudados só nesse JSON."""

from __future__ import annotations

import json
from pathlib import Path
from typing import Any

import pytest

from capibr import cfop


def find_spec(start: Path, file: str) -> Path:
    """Sobe a partir de ``start`` até o ``spec/<file>`` mais próximo (funciona em ``mutants/``)."""
    for directory in (start, *start.parents):
        candidate = directory / "spec" / file
        if candidate.is_file():
            return candidate
    raise FileNotFoundError(f"spec/{file} not found above {start}")


SPEC: dict[str, Any] = json.loads(
    find_spec(Path(__file__).parent, "cfop.json").read_text(encoding="utf-8")
)


def test_is_the_cfop_spec() -> None:
    assert SPEC["document"] == "cfop"
    assert SPEC["find"]


def test_find_spec_reports_a_missing_file(tmp_path: Path) -> None:
    with pytest.raises(FileNotFoundError, match=r"spec/nope\.json not found above"):
        find_spec(tmp_path, "nope.json")


def test_lists_every_entry_each_answered_by_find() -> None:
    entries = cfop.all()
    assert len(entries) == SPEC["count"]
    assert [entry.code for entry in entries] == SPEC["codes"]
    for entry in entries:
        assert cfop.find(entry.code) == entry


def ids(cases: list[Any]) -> list[str]:
    """Nomes só com o índice: o texto de um caso pode ter o que não cabe num id de teste."""
    return [f"case{i}" for i in range(len(cases))]


@pytest.mark.parametrize("case", SPEC["find"], ids=ids(SPEC["find"]))
def test_find(case: dict[str, Any]) -> None:
    info = cfop.find(case["input"])
    assert (None if info is None else info.to_dict()) == case.get("info")


@pytest.mark.parametrize("case", SPEC["isValid"], ids=ids(SPEC["isValid"]))
def test_is_valid(case: dict[str, Any]) -> None:
    if case.get("error"):
        with pytest.raises(ValueError, match=r"."):
            cfop.is_valid(case["input"], case["date"])
    else:
        assert cfop.is_valid(case["input"], case.get("date")) is case["valid"]


@pytest.mark.parametrize("case", SPEC["format"], ids=ids(SPEC["format"]))
def test_format(case: dict[str, Any]) -> None:
    assert cfop.format(case["input"]) == case["formatted"]


@pytest.mark.parametrize("case", SPEC["search"], ids=ids(SPEC["search"]))
def test_search(case: dict[str, Any]) -> None:
    assert [entry.code for entry in cfop.search(case["text"])] == case["codes"]
