from __future__ import annotations

import random
import re
import time
from collections.abc import Iterator

import pytest

from capibr.certidao import Certidao, generate, validate
from capibr.core import use_source


@pytest.fixture(autouse=True)
def _restore_source() -> Iterator[None]:
    yield
    use_source(None)


def draw(numbers: list[int]) -> list[tuple[int, int]]:
    """Faz a fonte de sorteio devolver ``numbers`` em ordem; devolve os intervalos pedidos."""
    calls: list[tuple[int, int]] = []

    def source(minimum: int, maximum: int) -> int:
        calls.append((minimum, maximum))
        return numbers[len(calls) - 1]

    use_source(source)
    return calls


def digits(text: str) -> list[int]:
    return [int(c) for c in text]


def test_generates_valid_numbers() -> None:
    for _ in range(300):
        value = generate()
        assert re.fullmatch("[0-9]{6}0155[0-9]{4}[123457][0-9]{17}", value)
        assert 1976 <= int(value[10:14]) <= time.gmtime().tm_year
        result = validate(value)
        assert result.valid
        assert result.meta is not None
        assert result.meta.type is not None


def test_draws_each_part_in_order(monkeypatch: pytest.MonkeyPatch) -> None:
    # 2025-06-01 em UTC.
    monkeypatch.setattr(time, "time", lambda: 1_748_736_000.0)
    calls = draw([*digits("001883"), 1987, 0, *digits("00018050"), *digits("0000566")])
    assert Certidao.generate() == "00188301551987100018050000056665"
    assert calls == [
        *[(0, 9)] * 6,
        (1976, 2025),
        (0, 5),
        *[(0, 9)] * 15,
    ]


def test_draws_every_book_type() -> None:
    for index, book in enumerate("123457"):
        draw([*digits("001883"), 1987, index, *digits("00018050"), *digits("0000566")])
        assert generate()[14] == book


def test_a_seeded_source_repeats_the_same_numbers() -> None:
    use_source(random.Random(2026).randint)
    first = [generate() for _ in range(5)]
    use_source(random.Random(2026).randint)
    assert [generate() for _ in range(5)] == first


def test_ends_the_year_range_at_the_current_year_in_utc(monkeypatch: pytest.MonkeyPatch) -> None:
    # 2032-01-01 às 02h30 em UTC, ainda 31/12/2031 em UTC-3.
    monkeypatch.setattr(time, "time", lambda: 1_956_537_000.0)
    calls = draw([*digits("000000"), 2032, 0, *digits("000000000000000")])
    assert generate()[10:14] == "2032"
    assert calls[6] == (1976, 2032)
    # 2031-12-31 às 23h59 em UTC.
    monkeypatch.setattr(time, "time", lambda: 1_956_527_940.0)
    calls = draw([*digits("000000"), 2031, 0, *digits("000000000000000")])
    assert generate()[10:14] == "2031"
    assert calls[6] == (1976, 2031)
