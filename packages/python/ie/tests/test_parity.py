"""Parity: spec/ie.json, read by every language. Add or change cases only in that JSON."""

from __future__ import annotations

import json
from pathlib import Path
from typing import Any

import pytest

from capibr import ie
from capibr.ie import Ie, InvalidStateRuleError, ValidationResult


def find_spec(start: Path, file: str) -> Path:
    """Walks up from ``start`` to the nearest ``spec/<file>`` (works from ``mutants/`` too)."""
    for directory in (start, *start.parents):
        candidate = directory / "spec" / file
        if candidate.is_file():
            return candidate
    raise FileNotFoundError(f"spec/{file} not found above {start}")


SPEC: dict[str, Any] = json.loads(
    find_spec(Path(__file__).parent, "ie.json").read_text(encoding="utf-8")
)
CASES: list[dict[str, Any]] = SPEC["cases"]
STATE_CASES: list[dict[str, Any]] = SPEC["stateCases"]
NULL_META = dict.fromkeys(
    ("uf", "type", "brand", "keyType", "isMatriz", "isAlphanumeric", "pattern")
)


def outcome(value: str, state: str) -> ValidationResult:
    """validate() as the spec reads it: an unknown state raises InvalidStateRuleError from
    the constructor, and its reason and normalized value stand in for the result."""
    try:
        return ie.validate(value, state)
    except InvalidStateRuleError as e:
        return ValidationResult.failure(e.reason, e.normalized)


def test_is_the_ie_spec() -> None:
    assert SPEC["document"] == "ie"
    assert CASES
    assert STATE_CASES


def test_find_spec_reports_a_missing_file(tmp_path: Path) -> None:
    with pytest.raises(FileNotFoundError, match=r"spec/nope\.json not found above"):
        find_spec(tmp_path, "nope.json")


@pytest.mark.parametrize("case", CASES, ids=[f"case {i}" for i in range(len(CASES))])
def test_case(case: dict[str, Any]) -> None:
    result = outcome(case["input"], case["state"])

    assert result.valid is case["valid"]
    assert (None if result.reason is None else result.reason.value) == case.get("reason")
    if "normalized" in case:
        assert result.normalized == case["normalized"]
        assert ie.strip(case["input"]) == case["normalized"]
    if "formatted" in case:
        assert ie.format(case["input"], case["state"]) == case["formatted"]
    if not case["valid"]:
        assert result.meta is None
    elif "meta" in case:
        # A field the spec leaves out is expected to be None.
        expected = None if case["meta"] is None else {**NULL_META, **case["meta"]}
        assert (None if result.meta is None else result.meta.to_dict()) == expected


@pytest.mark.parametrize(
    "case", STATE_CASES, ids=[f"state case {i}" for i in range(len(STATE_CASES))]
)
def test_state_case(case: dict[str, Any]) -> None:
    if case["uf"] is None:
        with pytest.raises(InvalidStateRuleError):
            Ie(case["input"], case["state"])
    else:
        meta = Ie(case["input"], case["state"]).validate().meta
        assert meta is not None
        assert meta.uf == case["uf"]
