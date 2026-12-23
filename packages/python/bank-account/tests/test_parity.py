"""Paridade: spec/bank-account.json, lido por toda linguagem. Casos mudados só nesse JSON."""

from __future__ import annotations

import json
from pathlib import Path
from typing import Any

import pytest

from capibr import bank_account


def find_spec(start: Path, file: str) -> Path:
    """Sobe a partir de ``start`` até o ``spec/<file>`` mais próximo (funciona em ``mutants/``)."""
    for directory in (start, *start.parents):
        candidate = directory / "spec" / file
        if candidate.is_file():
            return candidate
    raise FileNotFoundError(f"spec/{file} not found above {start}")


SPEC: dict[str, Any] = json.loads(
    find_spec(Path(__file__).parent, "bank-account.json").read_text(encoding="utf-8")
)
CASES: list[dict[str, Any]] = SPEC["cases"]


def test_is_the_conta_bancaria_spec() -> None:
    assert SPEC["document"] == "bank-account"
    assert CASES


def test_find_spec_reports_a_missing_file(tmp_path: Path) -> None:
    with pytest.raises(FileNotFoundError, match=r"spec/nope\.json not found above"):
        find_spec(tmp_path, "nope.json")


def test_supported_banks() -> None:
    assert bank_account.supported_banks() == SPEC["supportedBanks"]


# Os nomes do spec (branch, account) para os da API, que ainda diz agencia e conta.
SPEC_NAMES = {"agencia": "branch", "conta": "account"}


def in_spec_terms(data: dict[str, Any]) -> dict[str, Any]:
    """Um resultado da API com as chaves e o campo nos nomes do spec."""
    renamed = {SPEC_NAMES.get(key, key): value for key, value in data.items()}
    if "field" in renamed:
        renamed["field"] = SPEC_NAMES.get(renamed["field"], renamed["field"])
    return renamed


@pytest.mark.parametrize("case", CASES, ids=[f"case {i}" for i in range(len(CASES))])
def test_case(case: dict[str, Any]) -> None:
    result = bank_account.validate(case["bank"], case["branch"], case["account"])
    assert in_spec_terms(result.to_dict()) == {
        "valid": case["valid"],
        "reason": case.get("reason"),
        "field": case.get("field"),
        **case["normalized"],
    }
    assert bank_account.strip(case["branch"]) == case["normalized"]["branch"]
    assert bank_account.strip(case["account"]) == case["normalized"]["account"]
    formatted = bank_account.format(case["bank"], case["branch"], case["account"])
    assert in_spec_terms(formatted.to_dict()) == case["formatted"]
