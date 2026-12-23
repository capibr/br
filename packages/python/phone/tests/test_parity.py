"""Paridade: spec/telefone.json, lido por toda linguagem. Casos novos ou mudados só nesse JSON."""

from __future__ import annotations

import json
from pathlib import Path
from typing import Any

import pytest

from capibr import telefone
from capibr.telefone import DocumentMeta


def find_spec(start: Path, file: str) -> Path:
    """Sobe a partir de ``start`` até o ``spec/<file>`` mais próximo (funciona em ``mutants/``)."""
    for directory in (start, *start.parents):
        candidate = directory / "spec" / file
        if candidate.is_file():
            return candidate
    raise FileNotFoundError(f"spec/{file} not found above {start}")


SPEC: dict[str, Any] = json.loads(
    find_spec(Path(__file__).parent, "telefone.json").read_text(encoding="utf-8")
)
CASES: list[dict[str, Any]] = SPEC["cases"]


def test_is_the_telefone_spec() -> None:
    assert SPEC["document"] == "telefone"
    assert CASES


def test_find_spec_reports_a_missing_file(tmp_path: Path) -> None:
    with pytest.raises(FileNotFoundError, match=r"spec/nope\.json not found above"):
        find_spec(tmp_path, "nope.json")


@pytest.mark.parametrize("case", CASES, ids=[f"case {i}" for i in range(len(CASES))])
def test_case(case: dict[str, Any]) -> None:
    result = telefone.validate(case["input"])
    assert result.valid is case["valid"]
    assert (None if result.reason is None else result.reason.value) == case.get("reason")
    assert result.normalized == case["normalized"]
    assert telefone.strip(case["input"]) == case["normalized"]
    assert telefone.format(case["input"]) == case["formatted"]
    assert telefone.format_e164(case["input"]) == case["e164"]
    found = telefone.info(case["input"])
    assert (None if found is None else found.to_dict()) == case.get("info")
    expected = case.get("info")
    assert result.meta == (
        None if expected is None else DocumentMeta(type=expected["type"], uf=expected["uf"])
    )
