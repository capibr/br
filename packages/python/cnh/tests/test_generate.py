from __future__ import annotations

import random
import re
from collections.abc import Iterator

import pytest

from capibr.cnh import Cnh, generate, is_valid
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


def test_generates_valid_numbers() -> None:
    for _ in range(500):
        value = generate()
        assert re.fullmatch("[0-9]{11}", value)
        assert is_valid(value)


def test_appends_the_check_digits_to_the_drawn_base() -> None:
    calls = draw([2, 2, 5, 2, 2, 7, 9, 1, 5])
    assert Cnh.generate() == "22522791508"
    assert calls == [(0, 9)] * 9


def test_draws_again_when_the_base_is_one_digit_repeated() -> None:
    calls = draw([7] * 9 + [2, 2, 5, 2, 2, 7, 9, 1, 5])
    assert generate() == "22522791508"
    assert len(calls) == 18


def test_keeps_a_base_where_only_some_digits_repeat() -> None:
    calls = draw([1, 0, 0, 0, 5, 5, 0, 0, 0])
    assert generate() == "10005500000"
    assert len(calls) == 9


def test_a_seeded_source_repeats_the_same_numbers() -> None:
    use_source(random.Random(2026).randint)
    first = [generate() for _ in range(5)]
    use_source(random.Random(2026).randint)
    assert [generate() for _ in range(5)] == first
