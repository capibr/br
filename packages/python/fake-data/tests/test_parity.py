"""Paridade: spec/fake-data.json, lido por toda linguagem. Casos novos ou mudados só nesse JSON."""

from __future__ import annotations

import json
import re
from pathlib import Path
from typing import Any

import pytest

from capibr import fake_data
from capibr.fake_data import ValidationError
from capibr.fake_data._seed import sequence
from capibr.fake_data._tables import (
    ACTIVITIES,
    CEP_RANGES,
    COMPANY_SUFFIXES,
    EMAIL_DOMAINS,
    FIRST_NAMES,
    FOLD,
    SURNAMES,
    TITULO_UF_CODES,
    UFS,
)


def find_spec(start: Path, file: str) -> Path:
    """Sobe a partir de ``start`` até o ``spec/<file>`` mais próximo (funciona em ``mutants/``)."""
    for directory in (start, *start.parents):
        candidate = directory / "spec" / file
        if candidate.is_file():
            return candidate
    raise FileNotFoundError(f"spec/{file} not found above {start}")


SPEC: dict[str, Any] = json.loads(
    find_spec(Path(__file__).parent, "fake-data.json").read_text(encoding="utf-8")
)
CASES: list[dict[str, Any]] = SPEC["cases"]
SEQUENCES: list[dict[str, Any]] = SPEC["sequences"]
ERRORS: list[dict[str, Any]] = SPEC["errors"]


def snake(name: str) -> str:
    """O argumento em snake_case de uma opção camelCase (``referenceDate`` é ``reference_date``)."""
    return re.sub("[A-Z]", lambda m: f"_{m.group().lower()}", name)


# O nome do spec para a função da API, que ainda tem nome em português.
FUNCTIONS = {
    "person": "pessoa",
    "company": "empresa",
    "vehicle": "veiculo",
    "paymentCard": "cartao",
}


def call(function: str, options: dict[str, Any]) -> dict[str, Any]:
    """Chama um gerador com as opções do spec e devolve o seu registro como dados simples."""
    kwargs = {snake(name): value for name, value in options.items()}
    generator = getattr(fake_data, FUNCTIONS[function])
    result: dict[str, Any] = generator(**kwargs).to_dict()
    return result


def error_of(function: str, options: dict[str, Any]) -> str:
    """O tipo de erro que o spec nomeia: um código de motivo, ou invalid_argument num ValueError."""
    try:
        call(function, options)
    except ValidationError as e:
        return e.reason.value
    except ValueError:
        return "invalid_argument"
    return "no error"


def test_is_the_gerador_spec() -> None:
    assert SPEC["document"] == "fake-data"
    assert CASES


def test_find_spec_reports_a_missing_file(tmp_path: Path) -> None:
    with pytest.raises(FileNotFoundError, match=r"spec/nope\.json not found above"):
        find_spec(tmp_path, "nope.json")


def test_draws_from_the_tables_of_the_spec() -> None:
    assert SPEC["tables"] == {
        "ufs": list(UFS),
        "firstNames": {sex: list(names) for sex, names in FIRST_NAMES.items()},
        "surnames": list(SURNAMES),
        "activities": [{"legal": a.legal, "trade": a.trade} for a in ACTIVITIES],
        "companySuffixes": list(COMPANY_SUFFIXES),
        "cepRanges": {uf: [list(r) for r in ranges] for uf, ranges in CEP_RANGES.items()},
        "tituloUfCodes": TITULO_UF_CODES,
        "emailDomains": list(EMAIL_DOMAINS),
        "fold": FOLD,
    }


@pytest.mark.parametrize("case", SPEC["random"], ids=lambda r: f"seed {r['seed']}")
def test_random(case: dict[str, Any]) -> None:
    next_number = sequence(case["seed"])
    assert [next_number() for _ in case["values"]] == case["values"]


@pytest.mark.parametrize("case", CASES, ids=[f"case {i}" for i in range(len(CASES))])
def test_case(case: dict[str, Any]) -> None:
    assert call(case["function"], case["options"]) == case["output"]


@pytest.mark.parametrize("case", SEQUENCES, ids=[f"sequence {i}" for i in range(len(SEQUENCES))])
def test_sequence(case: dict[str, Any]) -> None:
    outputs = fake_data.with_seed(
        case["seed"], lambda: [call(c["function"], c["options"]) for c in case["calls"]]
    )
    assert outputs == case["outputs"]


@pytest.mark.parametrize("case", ERRORS, ids=[f"error {i}" for i in range(len(ERRORS))])
def test_error(case: dict[str, Any]) -> None:
    assert error_of(case["function"], case["options"]) == case["error"]
