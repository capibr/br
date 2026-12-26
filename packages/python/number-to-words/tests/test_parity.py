"""Paridade: spec/number-to-words.json, lido por toda linguagem.

Casos novos ou mudados só nesse JSON.
"""

from __future__ import annotations

import json
import re
from pathlib import Path
from typing import Any

import pytest

from capibr import number_to_words


def find_spec(start: Path, file: str) -> Path:
    """Sobe a partir de ``start`` até o ``spec/<file>`` mais próximo (funciona em ``mutants/``)."""
    for directory in (start, *start.parents):
        candidate = directory / "spec" / file
        if candidate.is_file():
            return candidate
    raise FileNotFoundError(f"spec/{file} not found above {start}")


SPEC: dict[str, Any] = json.loads(
    find_spec(Path(__file__).parent, "number-to-words.json").read_text(encoding="utf-8")
)
CASES: list[dict[str, Any]] = SPEC["cases"]


def snake(name: str) -> str:
    """O snake_case de um nome camelCase do spec (``alternateFourteen``: ``alternate_fourteen``)."""
    return re.sub("[A-Z]", lambda m: f"_{m.group().lower()}", name)


def run(case: dict[str, Any]) -> str:
    args = {snake(name): value for name, value in case["args"].items() if name != "value"}
    value = case["args"]["value"]
    function = case["function"]
    if function == "cardinal":
        return number_to_words.cardinal(value, **args)
    if function == "currency":
        return number_to_words.currency(value, **args)
    assert function == "ordinal"
    return number_to_words.ordinal(value, **args)


def test_is_the_number_to_words_spec() -> None:
    assert SPEC["document"] == "number-to-words"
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
