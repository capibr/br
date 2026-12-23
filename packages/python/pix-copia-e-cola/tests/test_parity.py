"""Paridade: spec/pix-copia-e-cola.json, lido por toda linguagem. Casos mudados só nesse JSON."""

from __future__ import annotations

import json
import re
from pathlib import Path
from typing import Any

import pytest

from capibr import pix_copia_e_cola


def find_spec(start: Path, file: str) -> Path:
    """Sobe a partir de ``start`` até o ``spec/<file>`` mais próximo (funciona em ``mutants/``)."""
    for directory in (start, *start.parents):
        candidate = directory / "spec" / file
        if candidate.is_file():
            return candidate
    raise FileNotFoundError(f"spec/{file} not found above {start}")


SPEC: dict[str, Any] = json.loads(
    find_spec(Path(__file__).parent, "pix-copia-e-cola.json").read_text(encoding="utf-8")
)
CASES: list[dict[str, Any]] = SPEC["cases"]
BUILD_CASES: list[dict[str, Any]] = SPEC["buildCases"]
NULL_META = dict.fromkeys(
    ("uf", "type", "brand", "keyType", "isHeadOffice", "isAlphanumeric", "pattern")
)


def snake(name: str) -> str:
    """O argumento em snake_case de uma opção camelCase (``merchantName`` é ``merchant_name``)."""
    return re.sub("[A-Z]", lambda m: f"_{m.group().lower()}", name)


def test_is_the_pix_copia_e_cola_spec() -> None:
    assert SPEC["document"] == "pix-copia-e-cola"
    assert CASES
    assert BUILD_CASES


def test_find_spec_reports_a_missing_file(tmp_path: Path) -> None:
    with pytest.raises(FileNotFoundError, match=r"spec/nope\.json not found above"):
        find_spec(tmp_path, "nope.json")


@pytest.mark.parametrize("case", CASES, ids=[f"case {i}" for i in range(len(CASES))])
def test_case(case: dict[str, Any]) -> None:
    result = pix_copia_e_cola.validate(case["input"])

    assert result.valid is case["valid"]
    assert (None if result.reason is None else result.reason.value) == case.get("reason")
    if "normalized" in case:
        assert result.normalized == case["normalized"]
        assert pix_copia_e_cola.strip(case["input"]) == case["normalized"]
    if "formatted" in case:
        assert pix_copia_e_cola.format(case["input"]) == case["formatted"]
    if not case["valid"]:
        assert result.meta is None
    elif "meta" in case:
        # Um campo que o spec omite deve ser None.
        expected = None if case["meta"] is None else {**NULL_META, **case["meta"]}
        assert (None if result.meta is None else result.meta.to_dict()) == expected
    if "details" in case:
        info = pix_copia_e_cola.parse(case["input"])
        assert (None if info is None else info.to_dict()) == case["details"]


@pytest.mark.parametrize(
    "case", BUILD_CASES, ids=[f"build case {i}" for i in range(len(BUILD_CASES))]
)
def test_build_case(case: dict[str, Any]) -> None:
    options = {snake(name): value for name, value in case["options"].items()}
    if case.get("error") is True:
        with pytest.raises(ValueError, match=r"."):
            pix_copia_e_cola.build(**options)
    else:
        assert pix_copia_e_cola.build(**options) == case["output"]
