from __future__ import annotations

import random
import re
from collections.abc import Iterator

import pytest

from capibr.core import use_source
from capibr.cpf import Cpf, generate, is_valid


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
        assert re.fullmatch(r"[0-9]{11}", value)
        assert is_valid(value)


def test_honors_the_formatted_flag() -> None:
    for _ in range(50):
        value = generate(formatted=True)
        assert re.fullmatch(r"[0-9]{3}\.[0-9]{3}\.[0-9]{3}-[0-9]{2}", value)
        assert is_valid(value)


def test_builds_the_check_digits_from_the_random_base() -> None:
    calls = draw([5, 2, 9, 9, 8, 2, 2, 4, 7])
    assert Cpf.generate() == "52998224725"
    assert calls == [(0, 9)] * 9


def test_formats_the_generated_number_when_asked() -> None:
    draw([5, 2, 9, 9, 8, 2, 2, 4, 7])
    assert generate(formatted=True) == "529.982.247-25"


def test_draws_again_when_the_base_is_one_digit_repeated() -> None:
    calls = draw([1] * 9 + [5, 2, 9, 9, 8, 2, 2, 4, 7])
    assert generate() == "52998224725"
    assert len(calls) == 18


def test_keeps_a_base_where_only_some_digits_repeat() -> None:
    calls = draw([1] * 8 + [2])
    value = generate()
    assert value[:9] == "111111112"
    assert is_valid(value)
    assert len(calls) == 9


def test_a_seeded_source_repeats_the_same_numbers() -> None:
    use_source(random.Random(2026).randint)
    first = [generate() for _ in range(5)]
    use_source(random.Random(2026).randint)
    assert [generate() for _ in range(5)] == first
