"""Paridade: spec/titulo-eleitor.json, lido por toda linguagem. Casos novos ou mudados só nele."""

from __future__ import annotations

import json
from pathlib import Path
from typing import Any

import pytest

from capibr import titulo_eleitor


def find_spec(start: Path, file: str) -> Path:
    """Sobe a partir de ``start`` até o ``spec/<file>`` mais próximo (funciona em ``mutants/``)."""
    for directory in (start, *start.parents):
        candidate = directory / "spec" / file
        if candidate.is_file():
            return candidate
    raise FileNotFoundError(f"spec/{file} not found above {start}")


SPEC: dict[str, Any] = json.loads(
    find_spec(Path(__file__).parent, "titulo-eleitor.json").read_text(encoding="utf-8")
)
CASES: list[dict[str, Any]] = SPEC["cases"]
NULL_META = dict.fromkeys(
    ("uf", "type", "brand", "keyType", "isHeadOffice", "isAlphanumeric", "pattern")
)


def test_is_the_titulo_eleitor_spec() -> None:
    assert SPEC["document"] == "titulo-eleitor"
    assert CASES


def test_find_spec_reports_a_missing_file(tmp_path: Path) -> None:
    with pytest.raises(FileNotFoundError, match=r"spec/nope\.json not found above"):
        find_spec(tmp_path, "nope.json")


@pytest.mark.parametrize("case", CASES, ids=[f"case {i}" for i in range(len(CASES))])
def test_case(case: dict[str, Any]) -> None:
    result = titulo_eleitor.validate(case["input"])

    assert result.valid is case["valid"]
    assert (None if result.reason is None else result.reason.value) == case.get("reason")
    if "normalized" in case:
        assert result.normalized == case["normalized"]
        assert titulo_eleitor.strip(case["input"]) == case["normalized"]
    if "formatted" in case:
        assert titulo_eleitor.format(case["input"]) == case["formatted"]
    if not case["valid"]:
        assert result.meta is None
    elif "meta" in case:
        # Um campo que o spec omite deve ser None.
        expected = None if case["meta"] is None else {**NULL_META, **case["meta"]}
        assert (None if result.meta is None else result.meta.to_dict()) == expected
