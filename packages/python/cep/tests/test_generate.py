from __future__ import annotations

import random
import re
from collections.abc import Iterator

import pytest

from capibr.cep import Cep, generate, is_valid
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
    for _ in range(200):
        value = generate()
        assert re.fullmatch("[0-9]{8}", value)
        assert is_valid(value)


def test_honors_the_formatted_flag() -> None:
    for _ in range(50):
        value = generate(formatted=True)
        assert re.fullmatch("[0-9]{5}-[0-9]{3}", value)
        assert is_valid(value)


def test_draws_eight_digits() -> None:
    calls = draw([7, 8, 0, 0, 0, 1, 2, 3])
    assert Cep.generate() == "78000123"
    assert calls == [(0, 9)] * 8


def test_formats_the_generated_number_when_asked() -> None:
    draw([7, 8, 0, 0, 0, 1, 2, 3])
    assert generate(formatted=True) == "78000-123"


def test_a_seeded_source_repeats_the_same_numbers() -> None:
    use_source(random.Random(2026).randint)
    first = [generate() for _ in range(5)]
    use_source(random.Random(2026).randint)
    assert [generate() for _ in range(5)] == first
