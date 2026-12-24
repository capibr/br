"""Paridade: spec/holidays.json, lido por toda linguagem. Casos novos ou mudados só nesse JSON."""

from __future__ import annotations

import json
from pathlib import Path
from typing import Any

import pytest

from capibr import holidays
from capibr.holidays import Holiday


def find_spec(start: Path, file: str) -> Path:
    """Sobe a partir de ``start`` até o ``spec/<file>`` mais próximo (funciona em ``mutants/``)."""
    for directory in (start, *start.parents):
        candidate = directory / "spec" / file
        if candidate.is_file():
            return candidate
    raise FileNotFoundError(f"spec/{file} not found above {start}")


SPEC: dict[str, Any] = json.loads(
    find_spec(Path(__file__).parent, "holidays.json").read_text(encoding="utf-8")
)
CASES: list[dict[str, Any]] = SPEC["cases"]


def plain(holiday: Holiday) -> dict[str, str | None]:
    """O feriado como o spec o escreve: sem a lei."""
    data = holiday.to_dict()
    del data["law"]
    return data


def run(case: dict[str, Any]) -> object:
    args = case["args"]
    options = {"uf": args.get("uf"), "optional": args.get("optional", False)}
    function = case["function"]
    if function == "holidays":
        return [plain(h) for h in holidays.holidays(args["year"], uf=args.get("uf"))]
    if function == "isHoliday":
        return holidays.is_holiday(args["date"], **options)
    if function == "nextHoliday":
        return plain(holidays.next_holiday(args["date"], **options))
    assert function == "easter"
    return holidays.easter(args["year"]).isoformat()


def test_is_the_holidays_spec() -> None:
    assert SPEC["document"] == "holidays"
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
