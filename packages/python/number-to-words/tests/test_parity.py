"""Paridade: spec/number-to-words.json, lido por toda linguagem. Casos novos ou mudados só nesse JSON."""

from __future__ import annotations

import json
from pathlib import Path
from typing import Any

import pytest

from capibr import extenso


def find_spec(start: Path, file: str) -> Path:
    """Sobe a partir de ``start`` até o ``spec/<file>`` mais próximo (funciona em ``mutants/``)."""
    for directory in (start, *start.parents):
        candidate = directory / "spec" / file
        if candidate.is_file():
            return candidate
    raise FileNotFoundError(f"spec/{file} not found above {start}")


SPEC: dict[str, Any] = json.loads(
    find_spec(Path(__file__).parent, "number-to-words.json").read_text(encoding="utf-8")
)
CASES: list[dict[str, Any]] = SPEC["cases"]


def run(case: dict[str, Any]) -> str:
    args = dict(case["args"])
    value = args.pop("value")
    function = case["function"]
    if function == "numero":
        return extenso.numero(value, **args)
    if function == "moeda":
        return extenso.moeda(value, **args)
    assert function == "ordinal"
    return extenso.ordinal(value, **args)


def test_is_the_extenso_spec() -> None:
    assert SPEC["document"] == "extenso"
    assert len(CASES) >= 30


def test_find_spec_reports_a_missing_file(tmp_path: Path) -> None:
    with pytest.raises(FileNotFoundError, match=r"spec/nope\.json not found above"):
        find_spec(tmp_path, "nope.json")


@pytest.mark.parametrize("case", CASES, ids=[f"case {i}" for i in range(len(CASES))])
def test_case(case: dict[str, Any]) -> None:
    if case.get("error") is True:
        with pytest.raises((ValueError, TypeError)):
            run(case)
    else:
        assert run(case) == case["expected"]
