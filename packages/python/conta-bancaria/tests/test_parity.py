"""Parity: spec/conta-bancaria.json, read by every language. Change cases only in that JSON."""

from __future__ import annotations

import json
from pathlib import Path
from typing import Any

import pytest

from capibr import conta_bancaria


def find_spec(start: Path, file: str) -> Path:
    """Walks up from ``start`` to the nearest ``spec/<file>`` (works from ``mutants/`` too)."""
    for directory in (start, *start.parents):
        candidate = directory / "spec" / file
        if candidate.is_file():
            return candidate
    raise FileNotFoundError(f"spec/{file} not found above {start}")


SPEC: dict[str, Any] = json.loads(
    find_spec(Path(__file__).parent, "conta-bancaria.json").read_text(encoding="utf-8")
)
CASES: list[dict[str, Any]] = SPEC["cases"]


def test_is_the_conta_bancaria_spec() -> None:
    assert SPEC["document"] == "conta-bancaria"
    assert CASES


def test_find_spec_reports_a_missing_file(tmp_path: Path) -> None:
    with pytest.raises(FileNotFoundError, match=r"spec/nope\.json not found above"):
        find_spec(tmp_path, "nope.json")


def test_supported_banks() -> None:
    assert conta_bancaria.supported_banks() == SPEC["supportedBanks"]


@pytest.mark.parametrize("case", CASES, ids=[f"case {i}" for i in range(len(CASES))])
def test_case(case: dict[str, Any]) -> None:
    result = conta_bancaria.validate(case["bank"], case["agencia"], case["conta"])
    assert result.to_dict() == {
        "valid": case["valid"],
        "reason": case.get("reason"),
        "field": case.get("field"),
        **case["normalized"],
    }
    assert conta_bancaria.strip(case["agencia"]) == case["normalized"]["agencia"]
    assert conta_bancaria.strip(case["conta"]) == case["normalized"]["conta"]
    formatted = conta_bancaria.format(case["bank"], case["agencia"], case["conta"])
    assert formatted.to_dict() == case["formatted"]
