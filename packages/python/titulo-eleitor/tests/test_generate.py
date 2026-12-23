from __future__ import annotations

import random
import re
from collections.abc import Iterator

import pytest

from capibr.core import use_source
from capibr.titulo_eleitor import TituloEleitor, generate, is_valid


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
        assert re.fullmatch("[0-9]{12}", value)
        assert is_valid(value)
        assert 1 <= int(value[8:10]) <= 28


def test_draws_the_serial_then_the_state_code() -> None:
    calls = draw([12345678, 1])
    assert TituloEleitor.generate() == "123456780191"
    assert calls == [(1, 99999999), (1, 28)]


def test_pads_the_serial_and_the_state_code_with_zeros() -> None:
    draw([1, 4])
    assert generate() == "000000010493"
    draw([99999999, 28])
    assert generate() == "999999992801"


def test_a_seeded_source_repeats_the_same_numbers() -> None:
    use_source(random.Random(2026).randint)
    first = [generate() for _ in range(5)]
    use_source(random.Random(2026).randint)
    assert [generate() for _ in range(5)] == first
