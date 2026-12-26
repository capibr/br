from __future__ import annotations

import random
import re
from collections.abc import Iterator

import pytest

from capibr.core import use_source
from capibr.license_plate import LicensePlate, generate, validate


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


def test_generates_valid_mercosul_plates_by_default() -> None:
    for _ in range(300):
        value = generate()
        assert re.fullmatch("[A-Z]{3}[0-9][A-Z][0-9]{2}", value)
        meta = validate(value).meta
        assert meta is not None
        assert meta.pattern == "mercosul"


def test_generates_valid_old_plates() -> None:
    for _ in range(300):
        value = generate(old=True)
        assert re.fullmatch("[A-Z]{3}[0-9]{4}", value)
        meta = validate(value).meta
        assert meta is not None
        assert meta.pattern == "old"


def test_draws_letters_and_digits_in_order() -> None:
    calls = draw([1, 17, 0, 1, 0, 2, 3])
    assert LicensePlate.generate() == "BRA1A23"
    assert calls == [(0, 25), (0, 25), (0, 25), (0, 9), (0, 25), (0, 9), (0, 9)]


def test_draws_a_digit_in_the_fifth_position_of_an_old_plate() -> None:
    calls = draw([0, 1, 2, 1, 2, 3, 4])
    assert generate(old=True) == "ABC1234"
    assert calls == [(0, 25), (0, 25), (0, 25), (0, 9), (0, 9), (0, 9), (0, 9)]


def test_the_class_writes_an_old_plate_without_the_hyphen_by_default() -> None:
    draw([0, 1, 2, 1, 2, 3, 4])
    assert LicensePlate.generate(old=True) == "ABC1234"


def test_reaches_both_ends_of_the_alphabet() -> None:
    draw([0, 25, 25, 9, 25, 9, 0])
    assert generate() == "AZZ9Z90"


def test_formatted_adds_the_hyphen_to_an_old_plate() -> None:
    draw([0, 1, 2, 1, 2, 3, 4])
    assert generate(formatted=True, old=True) == "ABC-1234"
    draw([1, 17, 0, 1, 0, 2, 3])
    assert generate(formatted=True) == "BRA1A23"


def test_a_seeded_source_repeats_the_same_plates() -> None:
    use_source(random.Random(2026).randint)
    first = [generate(old=i % 2 == 0) for i in range(6)]
    use_source(random.Random(2026).randint)
    assert [generate(old=i % 2 == 0) for i in range(6)] == first
