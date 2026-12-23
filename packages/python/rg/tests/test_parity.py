"""Paridade: spec/rg.json, lido por toda linguagem. Casos novos ou mudados só nesse JSON."""

from __future__ import annotations

import json
from pathlib import Path
from typing import Any

import pytest

from capibr import rg
from capibr.rg import DocumentMeta


def find_spec(start: Path, file: str) -> Path:
    """Sobe a partir de ``start`` até o ``spec/<file>`` mais próximo (funciona em ``mutants/``)."""
    for directory in (start, *start.parents):
        candidate = directory / "spec" / file
        if candidate.is_file():
            return candidate
    raise FileNotFoundError(f"spec/{file} not found above {start}")


SPEC: dict[str, Any] = json.loads(
    find_spec(Path(__file__).parent, "rg.json").read_text(encoding="utf-8")
)
CASES: list[dict[str, Any]] = SPEC["cases"]


def test_is_the_rg_spec() -> None:
    assert SPEC["document"] == "rg"
    assert CASES


def test_find_spec_reports_a_missing_file(tmp_path: Path) -> None:
    with pytest.raises(FileNotFoundError, match=r"spec/nope\.json not found above"):
        find_spec(tmp_path, "nope.json")


@pytest.mark.parametrize("case", CASES, ids=[f"case {i}" for i in range(len(CASES))])
def test_case(case: dict[str, Any]) -> None:
    options = {"uf": case.get("uf"), "cin": case.get("cin", False)}
    result = rg.validate(case["input"], **options)
    assert result.valid is case["valid"]
    assert (None if result.reason is None else result.reason.value) == case.get("reason")
    assert result.normalized == case["normalized"]
    assert rg.strip(case["input"], cin=options["cin"]) == case["normalized"]
    assert rg.format(case["input"], cin=options["cin"]) == case["formatted"]
    found = rg.info(case["input"], **options)
    expected = case.get("info")
    assert (None if found is None else found.to_dict()) == expected
    assert result.meta == (
        None if expected is None else DocumentMeta(uf=expected["uf"], type=expected["type"])
    )
