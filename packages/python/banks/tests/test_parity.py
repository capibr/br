"""Paridade: spec/banks.json, lido por toda linguagem. Casos novos ou mudados só nesse JSON."""

from __future__ import annotations

import json
from pathlib import Path
from typing import Any

import pytest

from capibr import banks


def find_spec(start: Path, file: str) -> Path:
    """Sobe a partir de ``start`` até o ``spec/<file>`` mais próximo (funciona em ``mutants/``)."""
    for directory in (start, *start.parents):
        candidate = directory / "spec" / file
        if candidate.is_file():
            return candidate
    raise FileNotFoundError(f"spec/{file} not found above {start}")


SPEC: dict[str, Any] = json.loads(
    find_spec(Path(__file__).parent, "banks.json").read_text(encoding="utf-8")
)
CODE_CASES: list[dict[str, Any]] = SPEC["codeCases"]
ISPB_CASES: list[dict[str, Any]] = SPEC["ispbCases"]


def test_is_the_banks_spec() -> None:
    assert SPEC["document"] == "banks"
    assert CODE_CASES
    assert ISPB_CASES


def test_find_spec_reports_a_missing_file(tmp_path: Path) -> None:
    with pytest.raises(FileNotFoundError, match=r"spec/nope\.json not found above"):
        find_spec(tmp_path, "nope.json")


def test_lists_every_participant() -> None:
    entries = banks.all()
    assert len(entries) == SPEC["count"]
    assert len([bank for bank in entries if bank.code is not None]) == SPEC["withCode"]
    assert entries[0].to_dict() == SPEC["first"]
    assert entries[-1].to_dict() == SPEC["last"]


def test_finds_every_participant_by_ispb_and_by_code() -> None:
    for bank in banks.all():
        assert banks.find_by_ispb(bank.ispb) == bank
        if bank.code is not None:
            assert banks.find_by_code(bank.code) == bank


@pytest.mark.parametrize("case", CODE_CASES, ids=[f"code case {i}" for i in range(len(CODE_CASES))])
def test_code_case(case: dict[str, Any]) -> None:
    bank = banks.find_by_code(case["input"])
    assert (None if bank is None else bank.to_dict()) == case["bank"]


@pytest.mark.parametrize("case", ISPB_CASES, ids=[f"ISPB case {i}" for i in range(len(ISPB_CASES))])
def test_ispb_case(case: dict[str, Any]) -> None:
    bank = banks.find_by_ispb(case["input"])
    assert (None if bank is None else bank.to_dict()) == case["bank"]
