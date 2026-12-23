from __future__ import annotations

import random
import re
from collections.abc import Iterator

import pytest

from capibr.core import use_source
from capibr.pis import Pis, generate, is_valid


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


def test_honors_the_formatted_flag() -> None:
    for _ in range(50):
        value = generate(formatted=True)
        assert re.fullmatch(r"[0-9]{3}\.[0-9]{5}\.[0-9]{2}-[0-9]", value)
        assert is_valid(value)


def test_formats_the_generated_number_when_asked() -> None:
    draw([3, 2, 9, 9, 5, 0, 6, 1, 5, 8])
    assert generate(formatted=True) == "329.95061.58-9"


def test_appends_the_check_digit_to_the_drawn_base() -> None:
    calls = draw([3, 2, 9, 9, 5, 0, 6, 1, 5, 8])
    assert Pis.generate() == "32995061589"
    assert calls == [(0, 9)] * 10


def test_draws_again_when_the_base_is_one_digit_repeated() -> None:
    calls = draw([4] * 10 + [3, 2, 9, 9, 5, 0, 6, 1, 5, 8])
    assert generate() == "32995061589"
    assert len(calls) == 20


def test_keeps_a_base_where_only_some_digits_repeat() -> None:
    calls = draw([0, 0, 0, 0, 0, 0, 0, 0, 0, 1])
    assert generate() == "00000000019"
    assert len(calls) == 10


def test_a_seeded_source_repeats_the_same_numbers() -> None:
    use_source(random.Random(2026).randint)
    first = [generate() for _ in range(5)]
    use_source(random.Random(2026).randint)
    assert [generate() for _ in range(5)] == first
