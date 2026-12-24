"""Paridade: spec/ibge.json, lido por toda linguagem. Casos novos ou mudados só nesse JSON."""

from __future__ import annotations

import hashlib
import json
from pathlib import Path
from typing import Any

import pytest

from capibr import ibge


def find_spec(start: Path, file: str) -> Path:
    """Sobe a partir de ``start`` até o ``spec/<file>`` mais próximo (funciona em ``mutants/``)."""
    for directory in (start, *start.parents):
        candidate = directory / "spec" / file
        if candidate.is_file():
            return candidate
    raise FileNotFoundError(f"spec/{file} not found above {start}")


def digest(lines: list[str]) -> str:
    """O SHA-256 das linhas, cada uma terminada por quebra de linha, como o spec o descreve."""
    return hashlib.sha256("".join(f"{line}\n" for line in lines).encode("utf-8")).hexdigest()


SPEC: dict[str, Any] = json.loads(
    find_spec(Path(__file__).parent, "ibge.json").read_text(encoding="utf-8")
)


def ids(name: str) -> list[str]:
    return [f"{name} case {i}" for i in range(len(SPEC[name]))]


def test_is_the_ibge_spec() -> None:
    assert SPEC["document"] == "ibge"
    assert SPEC["findState"]


def test_find_spec_reports_a_missing_file(tmp_path: Path) -> None:
    with pytest.raises(FileNotFoundError, match=r"spec/nope\.json not found above"):
        find_spec(tmp_path, "nope.json")


def test_lists_the_states_the_same_in_every_language() -> None:
    states = [state.to_dict() for state in ibge.states()]
    assert len(states) == SPEC["stateCount"]
    assert states == SPEC["states"]
    lines = ["|".join(str(value) for value in state.values()) for state in states]
    assert digest(lines) == SPEC["statesSha256"]


def test_lists_the_municipalities_the_same_in_every_language() -> None:
    municipalities = ibge.municipalities()
    assert len(municipalities) == SPEC["municipalityCount"]
    lines = ["|".join(str(value) for value in m.to_dict().values()) for m in municipalities]
    assert digest(lines) == SPEC["municipalitiesSha256"]


def test_accepts_the_codes_published_with_a_check_digit_outside_the_rule() -> None:
    for code in SPEC["checkDigitExceptions"]:
        assert ibge.is_valid_municipality_code(code)
        found = ibge.find_municipality(code)
        assert found is not None
        assert found.code == code


@pytest.mark.parametrize("case", SPEC["findState"], ids=ids("findState"))
def test_find_state(case: dict[str, Any]) -> None:
    state = ibge.find_state(case["input"])
    assert (None if state is None else state.to_dict()) == case["state"]


@pytest.mark.parametrize("case", SPEC["findMunicipality"], ids=ids("findMunicipality"))
def test_find_municipality(case: dict[str, Any]) -> None:
    found = ibge.find_municipality(case["input"])
    assert (None if found is None else found.to_dict()) == case["municipality"]


@pytest.mark.parametrize(
    "case", SPEC["isValidMunicipalityCode"], ids=ids("isValidMunicipalityCode")
)
def test_is_valid_municipality_code(case: dict[str, Any]) -> None:
    assert ibge.is_valid_municipality_code(case["input"]) is case["valid"]


@pytest.mark.parametrize("case", SPEC["municipalities"], ids=ids("municipalities"))
def test_municipalities(case: dict[str, Any]) -> None:
    found = ibge.municipalities(case["uf"]) if "uf" in case else ibge.municipalities()
    assert len(found) == case["count"]
    assert (found[0].code if found else None) == case.get("first")
    assert (found[-1].code if found else None) == case.get("last")


@pytest.mark.parametrize("case", SPEC["searchMunicipalities"], ids=ids("searchMunicipalities"))
def test_search_municipalities(case: dict[str, Any]) -> None:
    found = (
        ibge.search_municipalities(case["name"], case["uf"])
        if "uf" in case
        else ibge.search_municipalities(case["name"])
    )
    assert [m.code for m in found] == case["codes"]
