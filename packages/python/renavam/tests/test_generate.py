from __future__ import annotations

import random
import re
from collections.abc import Iterator

import pytest

from capibr.core import use_source
from capibr.renavam import Renavam, generate, is_valid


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


def test_appends_the_check_digit_to_the_drawn_base() -> None:
    calls = draw([6, 0, 3, 9, 0, 9, 0, 8, 5, 5])
    assert Renavam.generate() == "60390908553"
    assert calls == [(0, 9)] * 10


def test_draws_again_when_the_base_is_one_digit_repeated() -> None:
    calls = draw([4] * 10 + [6, 0, 3, 9, 0, 9, 0, 8, 5, 5])
    assert generate() == "60390908553"
    assert len(calls) == 20


def test_keeps_a_base_where_only_some_digits_repeat() -> None:
    calls = draw([0, 0, 1, 0, 0, 0, 0, 0, 0, 1])
    assert generate() == "00100000010"
    assert len(calls) == 10


def test_a_seeded_source_repeats_the_same_numbers() -> None:
    use_source(random.Random(2026).randint)
    first = [generate() for _ in range(5)]
    use_source(random.Random(2026).randint)
    assert [generate() for _ in range(5)] == first
