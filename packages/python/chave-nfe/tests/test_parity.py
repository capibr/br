"""Parity: spec/chave-nfe.json, read by every language. Add or change cases only in that JSON."""

from __future__ import annotations

import json
from pathlib import Path
from typing import Any

import pytest

from capibr import chave_nfe


def find_spec(start: Path, file: str) -> Path:
    """Walks up from ``start`` to the nearest ``spec/<file>`` (works from ``mutants/`` too)."""
    for directory in (start, *start.parents):
        candidate = directory / "spec" / file
        if candidate.is_file():
            return candidate
    raise FileNotFoundError(f"spec/{file} not found above {start}")


SPEC: dict[str, Any] = json.loads(
    find_spec(Path(__file__).parent, "chave-nfe.json").read_text(encoding="utf-8")
)
CASES: list[dict[str, Any]] = SPEC["cases"]
NULL_META = dict.fromkeys(
    ("uf", "type", "brand", "keyType", "isMatriz", "isAlphanumeric", "pattern")
)


def test_is_the_chave_nfe_spec() -> None:
    assert SPEC["document"] == "chave-nfe"
    assert CASES


def test_find_spec_reports_a_missing_file(tmp_path: Path) -> None:
    with pytest.raises(FileNotFoundError, match=r"spec/nope\.json not found above"):
        find_spec(tmp_path, "nope.json")


@pytest.mark.parametrize("case", CASES, ids=[f"case {i}" for i in range(len(CASES))])
def test_case(case: dict[str, Any]) -> None:
    result = chave_nfe.validate(case["input"])

    assert result.valid is case["valid"]
    assert (None if result.reason is None else result.reason.value) == case.get("reason")
    if "normalized" in case:
        assert result.normalized == case["normalized"]
        assert chave_nfe.strip(case["input"]) == case["normalized"]
    if "formatted" in case:
        assert chave_nfe.format(case["input"]) == case["formatted"]
    if not case["valid"]:
        assert result.meta is None
    elif "meta" in case:
        # A field the spec leaves out is expected to be None.
        expected = None if case["meta"] is None else {**NULL_META, **case["meta"]}
        assert (None if result.meta is None else result.meta.to_dict()) == expected
    if "details" in case:
        info = chave_nfe.parse(case["input"])
        assert (None if info is None else info.to_dict()) == case["details"]
