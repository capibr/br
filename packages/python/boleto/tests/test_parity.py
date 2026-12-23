"""Parity: spec/boleto.json, read by every language. Add or change cases only in that JSON."""

from __future__ import annotations

import json
from pathlib import Path
from typing import Any

import pytest

from capibr import boleto


def find_spec(start: Path, file: str) -> Path:
    """Walks up from ``start`` to the nearest ``spec/<file>`` (works from ``mutants/`` too)."""
    for directory in (start, *start.parents):
        candidate = directory / "spec" / file
        if candidate.is_file():
            return candidate
    raise FileNotFoundError(f"spec/{file} not found above {start}")


SPEC: dict[str, Any] = json.loads(
    find_spec(Path(__file__).parent, "boleto.json").read_text(encoding="utf-8")
)
CASES: list[dict[str, Any]] = SPEC["cases"]
NULL_META = dict.fromkeys(
    ("uf", "type", "brand", "keyType", "isMatriz", "isAlphanumeric", "pattern")
)


def test_is_the_boleto_spec() -> None:
    assert SPEC["document"] == "boleto"
    assert CASES


def test_find_spec_reports_a_missing_file(tmp_path: Path) -> None:
    with pytest.raises(FileNotFoundError, match=r"spec/nope\.json not found above"):
        find_spec(tmp_path, "nope.json")


@pytest.mark.parametrize("case", CASES, ids=[f"case {i}" for i in range(len(CASES))])
def test_case(case: dict[str, Any]) -> None:
    result = boleto.validate(case["input"])

    assert result.valid is case["valid"]
    assert (None if result.reason is None else result.reason.value) == case.get("reason")
    if "normalized" in case:
        assert result.normalized == case["normalized"]
        assert boleto.strip(case["input"]) == case["normalized"]
    if "formatted" in case:
        assert boleto.format(case["input"]) == case["formatted"]
    if not case["valid"]:
        assert result.meta is None
    elif "meta" in case:
        # A field the spec leaves out is expected to be None.
        expected = None if case["meta"] is None else {**NULL_META, **case["meta"]}
        assert (None if result.meta is None else result.meta.to_dict()) == expected
    if "details" in case:
        details = case["details"]
        info = boleto.parse(case["input"])
        assert (None if info is None else info.to_dict()) == details
        assert boleto.to_barcode(case["input"]) == (None if details is None else details["barcode"])
        assert boleto.to_linha_digitavel(case["input"]) == (
            None if details is None else details["linhaDigitavel"]
        )
