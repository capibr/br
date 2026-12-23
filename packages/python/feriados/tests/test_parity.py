"""Parity: spec/feriados.json, read by every language. Add or change cases only in that JSON."""

from __future__ import annotations

import json
from pathlib import Path
from typing import Any

import pytest

from capibr import feriados
from capibr.feriados import Holiday


def find_spec(start: Path, file: str) -> Path:
    """Walks up from ``start`` to the nearest ``spec/<file>`` (works from ``mutants/`` too)."""
    for directory in (start, *start.parents):
        candidate = directory / "spec" / file
        if candidate.is_file():
            return candidate
    raise FileNotFoundError(f"spec/{file} not found above {start}")


SPEC: dict[str, Any] = json.loads(
    find_spec(Path(__file__).parent, "feriados.json").read_text(encoding="utf-8")
)
CASES: list[dict[str, Any]] = SPEC["cases"]


def plain(holiday: Holiday) -> dict[str, str | None]:
    """The holiday as the spec writes it: without the law."""
    data = holiday.to_dict()
    del data["law"]
    return data


def run(case: dict[str, Any]) -> object:
    args = case["args"]
    options = {"uf": args.get("uf"), "optional": args.get("optional", False)}
    function = case["function"]
    if function == "holidays":
        return [plain(h) for h in feriados.holidays(args["year"], uf=args.get("uf"))]
    if function == "isHoliday":
        return feriados.is_holiday(args["date"], **options)
    if function == "nextHoliday":
        return plain(feriados.next_holiday(args["date"], **options))
    assert function == "easter"
    return feriados.easter(args["year"]).isoformat()


def test_is_the_feriados_spec() -> None:
    assert SPEC["document"] == "feriados"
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
