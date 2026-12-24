"""Paridade: spec/business-days.json, lido por toda linguagem.

Casos novos ou mudados só nesse JSON.
"""

from __future__ import annotations

import json
from pathlib import Path
from typing import Any

import pytest

from capibr import business_days


def find_spec(start: Path, file: str) -> Path:
    """Sobe a partir de ``start`` até o ``spec/<file>`` mais próximo (funciona em ``mutants/``)."""
    for directory in (start, *start.parents):
        candidate = directory / "spec" / file
        if candidate.is_file():
            return candidate
    raise FileNotFoundError(f"spec/{file} not found above {start}")


SPEC: dict[str, Any] = json.loads(
    find_spec(Path(__file__).parent, "business-days.json").read_text(encoding="utf-8")
)
CASES: list[dict[str, Any]] = SPEC["cases"]


def run(case: dict[str, Any]) -> object:
    args = case["args"]
    options = {"uf": args.get("uf"), "optional": args.get("optional", False)}
    function = case["function"]
    if function == "isBusinessDay":
        return business_days.is_business_day(args["date"], **options)
    if function == "addBusinessDays":
        return business_days.add_business_days(args["date"], args["amount"], **options).isoformat()
    if function == "businessDaysBetween":
        return business_days.business_days_between(args["start"], args["end"], **options)
    assert function == "nextBusinessDay"
    return business_days.next_business_day(args["date"], **options).isoformat()


def test_is_the_business_days_spec() -> None:
    assert SPEC["document"] == "business-days"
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
