"""Paridade: spec/ddd.json, lido por toda linguagem. Casos novos ou mudados só nesse JSON."""

from __future__ import annotations

import json
from pathlib import Path
from typing import Any

import pytest

from capibr import ddd


def find_spec(start: Path, file: str) -> Path:
    """Sobe a partir de ``start`` até o ``spec/<file>`` mais próximo (funciona em ``mutants/``)."""
    for directory in (start, *start.parents):
        candidate = directory / "spec" / file
        if candidate.is_file():
            return candidate
    raise FileNotFoundError(f"spec/{file} not found above {start}")


SPEC: dict[str, Any] = json.loads(
    find_spec(Path(__file__).parent, "ddd.json").read_text(encoding="utf-8")
)
CASES: list[dict[str, Any]] = SPEC["cases"]
BY_UF: list[dict[str, Any]] = SPEC["byUf"]


def test_is_the_ddd_spec() -> None:
    assert SPEC["document"] == "ddd"
    assert CASES


def test_find_spec_reports_a_missing_file(tmp_path: Path) -> None:
    with pytest.raises(FileNotFoundError, match=r"spec/nope\.json not found above"):
        find_spec(tmp_path, "nope.json")


def test_lists_every_code_each_answered_by_info() -> None:
    codes = ddd.all()
    assert len(codes) == SPEC["count"]
    for entry in codes:
        assert ddd.info(entry.ddd) == entry


@pytest.mark.parametrize("case", CASES, ids=[f"case {i}" for i in range(len(CASES))])
def test_case(case: dict[str, Any]) -> None:
    assert ddd.is_valid(case["input"]) is case["valid"]
    entry = ddd.info(case["input"])
    assert (None if entry is None else entry.to_dict()) == case.get("info")


@pytest.mark.parametrize("case", BY_UF, ids=[f"by_uf case {i}" for i in range(len(BY_UF))])
def test_by_uf_case(case: dict[str, Any]) -> None:
    assert ddd.by_uf(case["uf"]) == case["ddds"]
