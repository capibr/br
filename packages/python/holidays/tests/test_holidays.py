from __future__ import annotations

import datetime
import hashlib
import json
from pathlib import Path
from typing import Any, cast, get_args

import pytest

from capibr import holidays as holidays_package
from capibr.holidays import UFS, Holiday, HolidayType, easter, holidays, is_holiday, next_holiday
from capibr.holidays._holidays import (
    ASCII_UPPER,
    ISO_DATE,
    MAX_YEAR,
    MIN_YEAR,
    RANK,
    TRIMMED,
    _parse_date,
)
from capibr.holidays._rules import RULES, Rule

D = datetime.date


def find_rules_source(start: Path) -> Path:
    """Sobe a partir de ``start`` até packages/js/holidays/scripts/rules.json."""
    for directory in (start, *start.parents):
        candidate = directory / "js" / "holidays" / "scripts" / "rules.json"
        if candidate.is_file():
            return candidate
    raise FileNotFoundError(f"rules.json not found above {start}")


def test_constants() -> None:
    assert MIN_YEAR == 1950
    assert MAX_YEAR == 9999
    assert TRIMMED == " \t\n\r\0\v"
    assert RANK == {"national": 0, "state": 1, "optional": 2}
    assert get_args(HolidayType) == ("national", "state", "optional")
    assert len(UFS) == 27
    assert list(UFS) == sorted(UFS)
    assert "ab".translate(ASCII_UPPER) == "AB"
    assert ISO_DATE.pattern == "([0-9]{4})-([0-9]{2})-([0-9]{2})"


def test_rules_are_regras_json_regenerated() -> None:
    data = json.loads(find_rules_source(Path(__file__).parent).read_text(encoding="utf-8"))
    assert list(RULES) == [
        Rule(
            id=rule["id"],
            name=rule["name"],
            type=rule["type"],
            uf=rule["uf"],
            month=rule.get("month", 0),
            day=rule.get("day", 0),
            easter=rule.get("easter"),
            since=rule.get("since") or 0,
            law=rule["law"],
        )
        for rule in data["rules"]
    ]


def test_find_rules_source_reports_a_missing_file(tmp_path: Path) -> None:
    with pytest.raises(FileNotFoundError, match=r"rules\.json not found above"):
        find_rules_source(tmp_path)


def test_lists_the_national_holidays_of_a_year_sorted() -> None:
    days = holidays(2026)
    assert len(days) == 13
    assert days[0] == Holiday(
        D(2026, 1, 1),
        "Confraternização Universal",
        "national",
        None,
        "Lei nº 662/1949, art. 1º (redação da Lei nº 10.607/2002)",
    )
    assert days[0].to_dict() == {
        "date": "2026-01-01",
        "name": "Confraternização Universal",
        "type": "national",
        "uf": None,
        "law": "Lei nº 662/1949, art. 1º (redação da Lei nº 10.607/2002)",
    }
    assert [h.date for h in days] == sorted(h.date for h in days)


def test_adds_the_holidays_of_one_state_only() -> None:
    sp = holidays(2026, uf="SP")
    assert [h.uf for h in sp if h.type == "state"] == ["SP"]
    assert holidays(2026, uf=None) == holidays(2026)


def test_reads_the_uf_ignoring_case_and_what_trim_removes() -> None:
    assert holidays(2026, uf="\t\n\r\0\v sp \v\0\r\n\t") == holidays(2026, uf="SP")
    assert holidays(2026, uf="Sp") == holidays(2026, uf="SP")
    for uf in UFS:
        assert holidays(2026, uf=uf.lower()) == holidays(2026, uf=uf)
    # GO, MG, PR e SC não têm feriado estadual próprio.
    for uf in ("GO", "MG", "PR", "SC"):
        assert holidays(2026, uf=uf) == holidays(2026)


def test_rejects_an_unknown_uf() -> None:
    with pytest.raises(ValueError, match=r"^Unknown UF 'XX'\.$"):
        holidays(2026, uf="XX")
    for uf in (" ", "", "S P", "\u00dfP", "\uff33\uff30", "\fSP", "SP\u00a0", "sp\x1c"):
        with pytest.raises(ValueError, match=r"^Unknown UF "):
            holidays(2026, uf=uf)
    with pytest.raises(TypeError, match=r"^The UF must be a string\.$"):
        holidays(2026, uf=cast(Any, 35))


def test_keeps_one_entry_per_date() -> None:
    def on(day: D, uf: str | None = None) -> list[tuple[str, str | None, str]]:
        return [(h.type, h.uf, h.name) for h in holidays(day.year, uf=uf) if h.date == day]

    # Feriado estadual vence ponto facultativo (Carnaval em 8 de março de 2011).
    assert on(D(2011, 3, 8), "AC") == [("state", "AC", "Dia Internacional da Mulher")]
    # Feriado nacional vence outro nacional listado depois (Tiradentes em 2000).
    assert on(D(2000, 4, 21)) == [("national", None, "Paixão de Cristo (Sexta-feira Santa)")]
    # Feriado nacional vence o estadual.
    assert on(D(2024, 11, 20), "AP") == [
        ("national", None, "Dia Nacional de Zumbi e da Consciência Negra")
    ]
    assert [t for t, _, _ in on(D(2023, 11, 20), "AP")] == ["state"]


def test_applies_each_rule_from_the_date_its_law_took_effect() -> None:
    assert not any(h.uf == "ES" for h in holidays(2019, uf="ES"))
    assert [h.date for h in holidays(2020, uf="ES") if h.uf == "ES"] == [D(2020, 4, 20)]
    assert not any(h.date == D(2024, 8, 15) for h in holidays(2024, uf="TO"))
    assert any(h.date == D(2008, 4, 23) for h in holidays(2008, uf="RJ"))
    assert not any(h.date == D(2007, 4, 23) for h in holidays(2007, uf="RJ"))


def test_applies_every_rule_from_its_first_year_and_not_the_year_before() -> None:
    for rule in RULES:

        def has(year: int, rule: Rule = rule) -> bool:
            return any(h.name == rule.name and h.uf == rule.uf for h in holidays(year, uf=rule.uf))

        if rule.since > MIN_YEAR:
            assert not has(rule.since - 1), rule.id
        first = max(rule.since, MIN_YEAR)
        # A Consciência Negra de AP e MT dá lugar à nacional a partir de 2024.
        if first < 2024 or rule.id == "consciencia-negra" or (rule.month, rule.day) != (11, 20):
            assert has(first), rule.id


def test_checks_the_year() -> None:
    for function in (holidays, easter):
        with pytest.raises(
            ValueError, match=r"^The year must be between 1950 and 9999, got 1949\.$"
        ):
            function(1949)
        with pytest.raises(
            ValueError, match=r"^The year must be between 1950 and 9999, got 10000\.$"
        ):
            function(10000)
        for year in (2026.0, "2026", True, None):
            with pytest.raises(TypeError, match=r"^The year must be an integer\.$"):
                function(cast(Any, year))
    assert holidays(1950)[0].date == D(1950, 1, 1)
    assert holidays(9999)[-1].date == D(9999, 12, 25)


def test_is_holiday() -> None:
    assert is_holiday("2026-04-21")
    assert not is_holiday("2026-04-22")
    assert not is_holiday("2026-02-16")
    assert not is_holiday("2026-02-16", optional=False)
    assert is_holiday("2026-02-16", optional=True)
    assert is_holiday("2026-04-21", optional=True)
    assert is_holiday("2026-07-09", uf="SP")
    assert not is_holiday("2026-07-09")
    assert is_holiday(D(2026, 12, 25))
    assert is_holiday(datetime.datetime(2026, 12, 25, 23, 30))
    assert not is_holiday(datetime.datetime(2026, 12, 26, 0, 30))
    tz = datetime.timezone(datetime.timedelta(hours=-4))
    assert is_holiday(datetime.datetime(2026, 12, 25, 23, 30, tzinfo=tz))


def test_next_holiday() -> None:
    assert next_holiday("2026-04-20").date == D(2026, 4, 21)
    assert next_holiday("2026-04-21").date == D(2026, 5, 1)
    assert next_holiday("2026-12-25").date == D(2027, 1, 1)
    assert next_holiday(D(2026, 12, 24)).date == D(2026, 12, 25)
    assert next_holiday("2026-02-01").date == D(2026, 4, 3)
    assert next_holiday("2026-02-01", optional=True).date == D(2026, 2, 16)
    sp = next_holiday("2026-07-01", uf="SP")
    assert (sp.date, sp.type, sp.uf) == (D(2026, 7, 9), "state", "SP")
    assert next_holiday("2026-07-01").date == D(2026, 9, 7)
    assert next_holiday("9999-12-24").date == D(9999, 12, 25)
    with pytest.raises(ValueError, match=r"^No holiday after 9999-12-25 up to the year 9999\.$"):
        next_holiday("9999-12-25")


def test_parses_dates() -> None:
    assert _parse_date("2026-04-21") == D(2026, 4, 21)
    assert _parse_date("2024-02-29") == D(2024, 2, 29)
    assert _parse_date("2026-12-31") == D(2026, 12, 31)
    assert _parse_date("1950-01-01") == D(1950, 1, 1)
    assert _parse_date("9999-12-31") == D(9999, 12, 31)
    assert type(_parse_date(datetime.datetime(2026, 4, 21, 23, 59))) is D
    with pytest.raises(ValueError, match=r"^Expected a date as yyyy-mm-dd, got '2026-4-21'\.$"):
        _parse_date("2026-4-21")
    for value in ("x2026-04-21", "2026-04-21x", "2026-04-21\n", "2026-04-2\u0661", " 2026-04-21"):
        with pytest.raises(ValueError, match=r"^Expected a date as yyyy-mm-dd"):
            _parse_date(value)
    with pytest.raises(ValueError, match=r"^2026-02-29 is not a calendar date\.$"):
        _parse_date("2026-02-29")
    for value in ("2026-00-01", "2026-13-01", "2026-01-00", "2026-01-32", "0000-01-01"):
        with pytest.raises(ValueError, match=r"is not a calendar date\.$"):
            _parse_date(value)
    old: tuple[str | D, ...] = ("1900-01-01", D(1900, 1, 1), "1949-12-31")
    for old_date in old:
        with pytest.raises(ValueError, match=r"^The year must be between"):
            _parse_date(old_date)
    for other in (20260421, None):
        with pytest.raises(
            TypeError, match=r"^Expected a yyyy-mm-dd string or a datetime\.date\.$"
        ):
            _parse_date(cast(Any, other))


def test_easter() -> None:
    assert easter(2026) == D(2026, 4, 5)
    assert easter(2025) == D(2025, 4, 20)
    assert easter(2285) == D(2285, 3, 22)
    assert easter(2038) == D(2038, 4, 25)


def test_easter_matches_python_dateutil_from_1950_to_9999() -> None:
    dates = ",".join(easter(year).isoformat() for year in range(1950, 10000))
    # sha256 da mesma lista separada por vírgulas, montada com o python-dateutil 2.9.0.
    assert hashlib.sha256(dates.encode()).hexdigest() == (
        "2a6394b4bf21b6add8d9aa6d891eb69895a6252e9fc7694a6ef44153c664a46b"
    )


def test_exports() -> None:
    assert sorted(holidays_package.__all__) == sorted(
        ["UFS", "Holiday", "HolidayType", "easter", "holidays", "is_holiday", "next_holiday"]
    )
