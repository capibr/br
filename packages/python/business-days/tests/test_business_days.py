from __future__ import annotations

import datetime
import time
from typing import Any, cast

import pytest

from capibr import business_days
from capibr.business_days import (
    _business_days,
    add_business_days,
    business_days_between,
    is_business_day,
    next_business_day,
)
from capibr.business_days._business_days import (
    ISO_DATE,
    MAX_YEAR,
    MIN_YEAR,
    _parse_date,
)
from capibr.holidays import Holiday, holidays

D = datetime.date


def test_constants() -> None:
    assert (MIN_YEAR, MAX_YEAR) == (1950, 9999)
    assert ISO_DATE.pattern == "([0-9]{4})-([0-9]{2})-([0-9]{2})"


def test_closes_weekends_and_holidays() -> None:
    assert is_business_day("2026-12-23")
    assert not is_business_day("2026-12-25")
    assert not is_business_day("2026-12-26")
    assert not is_business_day("2026-12-27")
    assert is_business_day("2026-12-28")
    # Cada dia de uma semana comum e depois o seu fim de semana.
    for day in range(2, 9):
        assert is_business_day(D(2026, 3, day)) is (day < 7)


def test_closes_optional_days_off_only_when_asked() -> None:
    assert is_business_day("2026-02-17")
    assert is_business_day("2026-02-17", optional=False)
    assert not is_business_day("2026-02-17", optional=True)


def test_closes_the_state_holidays_of_the_uf() -> None:
    assert not is_business_day("2026-07-09", uf="SP")
    assert is_business_day("2026-07-09", uf=None)
    assert is_business_day("2026-07-09")


def test_takes_a_date_or_a_datetime() -> None:
    assert not is_business_day(D(2026, 12, 25))
    assert not is_business_day(datetime.datetime(2026, 12, 25, 12))
    assert is_business_day(datetime.datetime(2026, 12, 24, 12))


def test_moves_forward_and_backward() -> None:
    assert add_business_days("2026-12-23", 1) == D(2026, 12, 24)
    assert add_business_days("2026-12-23", 2) == D(2026, 12, 28)
    assert add_business_days("2026-12-28", -1) == D(2026, 12, 24)
    assert add_business_days("2026-12-28", -2) == D(2026, 12, 23)
    assert add_business_days("2026-12-26", 0) == D(2026, 12, 26)
    assert add_business_days(D(2026, 12, 23), 1) == D(2026, 12, 24)
    assert type(add_business_days(datetime.datetime(2026, 12, 26, 9), 0)) is D


def test_add_closes_what_the_options_close() -> None:
    assert add_business_days("2026-07-08", 1, uf="SP") == D(2026, 7, 10)
    assert add_business_days("2026-02-13", 1, optional=True) == D(2026, 2, 18)


def test_wants_an_integer_amount() -> None:
    for amount in (1.5, float("nan"), True, "1", None):
        with pytest.raises(TypeError, match=r"^The amount of business days must be an integer\.$"):
            add_business_days("2026-12-23", cast(Any, amount))


def test_stops_at_the_ends_of_the_calendar() -> None:
    assert add_business_days("9999-12-30", 1) == D(9999, 12, 31)
    with pytest.raises(ValueError, match=r"^The year must be between 1950 and 9999, got 10000\.$"):
        add_business_days("9999-12-30", 2)
    assert add_business_days("1950-01-03", -1) == D(1950, 1, 2)
    with pytest.raises(ValueError, match=r"^The year must be between 1950 and 9999"):
        add_business_days("1950-01-03", -2)


def test_business_days_between() -> None:
    assert business_days_between("2026-12-23", "2026-12-24") == 1
    assert business_days_between("2026-12-23", "2026-12-28") == 2
    assert business_days_between("2026-12-28", "2026-12-23") == -2
    assert business_days_between("2026-12-26", "2026-12-24") == -1
    assert business_days_between("2026-12-24", "2026-12-26") == 0
    assert business_days_between("2026-12-23", "2026-12-23") == 0
    assert business_days_between("2026-12-27", "2026-12-26") == 0
    assert business_days_between("2026-07-08", "2026-07-10", uf="SP") == 1
    assert business_days_between("2026-02-13", "2026-02-18", optional=True) == 1
    assert business_days_between(D(2026, 12, 23), datetime.datetime(2026, 12, 28, 23)) == 2


def test_between_undoes_add() -> None:
    for start in ("2026-02-12", "2026-02-14", "2026-02-16", "2026-04-23"):
        for n in (-30, -7, -1, 0, 1, 5, 23, 60):
            end = add_business_days(start, n, uf="RJ", optional=True)
            assert business_days_between(start, end, uf="RJ", optional=True) == n


def test_defaults_keep_optional_days_off_open() -> None:
    assert add_business_days("2026-02-13", 1) == D(2026, 2, 16)
    assert business_days_between("2026-02-13", "2026-02-18") == 3
    assert next_business_day("2026-02-13") == D(2026, 2, 16)


def test_next_business_day() -> None:
    assert next_business_day("2026-12-23") == D(2026, 12, 24)
    assert next_business_day("2026-12-24") == D(2026, 12, 28)
    assert next_business_day("2026-07-08", uf="SP") == D(2026, 7, 10)
    assert next_business_day("2026-02-13", optional=True) == D(2026, 2, 18)


def test_parses_dates() -> None:
    assert _parse_date("2026-04-21") == D(2026, 4, 21)
    assert _parse_date("1950-01-01") == D(1950, 1, 1)
    assert _parse_date("9999-12-31") == D(9999, 12, 31)
    assert type(_parse_date(datetime.datetime(2026, 4, 21, 23, 59))) is D
    with pytest.raises(ValueError, match=r"^Expected a date as yyyy-mm-dd, got '2026-4-21'\.$"):
        _parse_date("2026-4-21")
    for value in ("x2026-04-21", "2026-04-21x", "2026-04-21\n", "2026-04-2\u0661", "2026/04/21"):
        with pytest.raises(ValueError, match=r"^Expected a date as yyyy-mm-dd"):
            _parse_date(value)
    with pytest.raises(ValueError, match=r"^2026-02-29 is not a calendar date\.$"):
        _parse_date("2026-02-29")
    for value in ("2026-00-01", "2026-13-01", "2026-01-00", "2026-01-32", "0000-01-01"):
        with pytest.raises(ValueError, match=r"is not a calendar date\.$"):
            _parse_date(value)
    with pytest.raises(ValueError, match=r"^The year must be between 1950 and 9999, got 1949\.$"):
        _parse_date("1949-12-31")
    with pytest.raises(ValueError, match=r"^The year must be between 1950 and 9999, got 1900\.$"):
        _parse_date(D(1900, 1, 1))
    for other in (20260421, None):
        with pytest.raises(
            TypeError, match=r"^Expected a yyyy-mm-dd string or a datetime\.date\.$"
        ):
            _parse_date(cast(Any, other))


def test_exports() -> None:
    assert sorted(business_days.__all__) == [
        "add_business_days",
        "business_days_between",
        "is_business_day",
        "next_business_day",
    ]


def test_adds_one_million_business_days_quickly() -> None:
    started = time.perf_counter()
    assert add_business_days("2026-01-01", 1_000_000) == datetime.date(5971, 3, 3)
    assert business_days_between("2026-01-01", "5971-03-03") == 1_000_000
    # Sem o cache, cada chamada levava muitos segundos; o limite é folgado para máquinas lentas.
    assert time.perf_counter() - started < 60


def test_computes_the_holidays_of_each_year_once_per_call(
    monkeypatch: pytest.MonkeyPatch,
) -> None:
    calls: list[tuple[int, str | None]] = []
    real = holidays

    def counting(year: int, *, uf: str | None = None) -> list[Holiday]:
        calls.append((year, uf))
        return real(year, uf=uf)

    monkeypatch.setattr(_business_days, "holidays", counting)
    assert add_business_days("2026-01-01", 600, uf="SP", optional=True) == add_business_days(
        "2026-01-01", 600, uf="sp", optional=True
    )
    assert calls == [
        (2026, "SP"),
        (2027, "SP"),
        (2028, "SP"),
        (2026, "sp"),
        (2027, "sp"),
        (2028, "sp"),
    ]
    calls.clear()
    assert business_days_between("2026-12-31", "2025-01-01") == -506
    assert calls == [(2026, None), (2025, None)]
    calls.clear()
    assert is_business_day("2026-01-03") is False
    assert calls == []
    assert is_business_day("2026-01-02") is True
    assert calls == [(2026, None)]
