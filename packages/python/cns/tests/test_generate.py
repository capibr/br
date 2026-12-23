from __future__ import annotations

import random
import re
from collections.abc import Iterator

import pytest

from capibr.cns import Cns, generate, validate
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


def test_generates_valid_provisional_numbers() -> None:
    for _ in range(300):
        value = generate()
        assert re.fullmatch("[789][0-9]{14}", value)
        meta = validate(value).meta
        assert meta is not None
        assert meta.type == "provisional"


def test_honors_the_formatted_flag() -> None:
    for _ in range(50):
        value = generate(formatted=True)
        assert re.fullmatch("[789][0-9]{2} [0-9]{4} [0-9]{4} [0-9]{4}", value)
        assert validate(value).valid


def test_draws_the_leading_digit_then_thirteen_digits_and_solves_the_last() -> None:
    calls = draw([7] + [0] * 13)
    assert Cns.generate() == "700000000000005"
    assert calls == [(7, 9)] + [(0, 9)] * 13


def test_solves_a_last_digit_of_0() -> None:
    # 9 * 15 + 1 * 13 + 1 * 6 = 154 = 14 * 11.
    draw([9, 0, 1, 0, 0, 0, 0, 0, 0, 1, 0, 0, 0, 0])
    assert generate() == "901000000100000"


def test_formats_the_generated_number_when_asked() -> None:
    draw([7] + [0] * 13)
    assert generate(formatted=True) == "700 0000 0000 0005"


def test_draws_again_when_the_last_digit_would_be_10() -> None:
    # 8 * 15 + 1 * 13 = 133, 133 % 11 = 1: o último dígito seria 10, então sorteia de novo.
    calls = draw([8, 0, 1] + [0] * 11 + [7] + [0] * 13)
    assert generate() == "700000000000005"
    assert len(calls) == 28


def test_a_seeded_source_repeats_the_same_numbers() -> None:
    use_source(random.Random(2026).randint)
    first = [generate() for _ in range(5)]
    use_source(random.Random(2026).randint)
    assert [generate() for _ in range(5)] == first
