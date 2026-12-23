"""Parity: ReasonCode matches spec/schema/reasons.json, read by every language."""

from __future__ import annotations

import json
from pathlib import Path

import pytest

from capibr.core import ReasonCode


def find_spec(start: Path, file: str) -> Path:
    """Walks up from ``start`` to the nearest ``spec/<file>``.

    A fixed relative path breaks when the tests run from a copy of the package, such
    as the mutmut sandbox under ``mutants/``.
    """
    for directory in (start, *start.parents):
        candidate = directory / "spec" / file
        if candidate.is_file():
            return candidate
    raise FileNotFoundError(f"spec/{file} not found above {start}")


def test_reason_codes_match_the_spec_in_order() -> None:
    reasons = json.loads(find_spec(Path(__file__).parent, "schema/reasons.json").read_text())
    ordered = [r["code"] for r in sorted(reasons, key=lambda r: r["order"])]

    assert [c.value for c in ReasonCode] == ordered


def test_find_spec_reports_a_missing_file(tmp_path: Path) -> None:
    with pytest.raises(FileNotFoundError, match=r"spec/nope\.json not found above"):
        find_spec(tmp_path, "nope.json")
