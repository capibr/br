from __future__ import annotations

import random
import re
from collections.abc import Iterator

import pytest

from capibr.cnpj import Cnpj, generate, validate
from capibr.cnpj._cnpj import ALPHABET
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


def indexes(chars: str) -> list[int]:
    """Posição de cada caractere de ``chars`` em 0-9A-Z."""
    return [ALPHABET.index(c) for c in chars]


def test_generates_valid_numeric_numbers() -> None:
    for _ in range(500):
        value = generate()
        result = validate(value)
        assert re.fullmatch("[0-9]{14}", value)
        assert result.valid
        assert result.meta is not None
        assert result.meta.is_alphanumeric is False


def test_generates_valid_alphanumeric_numbers_with_a_letter() -> None:
    for _ in range(500):
        value = generate(alphanumeric=True)
        result = validate(value)
        assert re.fullmatch("[0-9A-Z]{12}[0-9]{2}", value)
        assert result.valid
        assert result.meta is not None
        assert result.meta.is_alphanumeric is True


def test_honors_the_formatted_flag() -> None:
    for _ in range(50):
        value = generate(formatted=True)
        assert re.fullmatch(r"[0-9]{2}\.[0-9]{3}\.[0-9]{3}/[0-9]{4}-[0-9]{2}", value)
        assert validate(value).valid
        alpha = generate(formatted=True, alphanumeric=True)
        pattern = r"[0-9A-Z]{2}\.[0-9A-Z]{3}\.[0-9A-Z]{3}/[0-9A-Z]{4}-[0-9]{2}"
        assert re.fullmatch(pattern, alpha)
        assert validate(alpha).valid


def test_builds_the_check_digits_from_the_random_base() -> None:
    calls = draw([8, 4, 7, 7, 3, 2, 7, 4, 0, 0, 0, 1])
    assert Cnpj.generate() == "84773274000103"
    assert calls == [(0, 9)] * 12


def test_formats_the_generated_number_when_asked() -> None:
    draw([8, 4, 7, 7, 3, 2, 7, 4, 0, 0, 0, 1])
    assert generate(formatted=True) == "84.773.274/0001-03"


def test_draws_again_when_the_numeric_base_is_one_digit_repeated() -> None:
    calls = draw([1] * 12 + [8, 4, 7, 7, 3, 2, 7, 4, 0, 0, 0, 1])
    assert generate() == "84773274000103"
    assert len(calls) == 24


def test_keeps_a_numeric_base_where_only_some_digits_repeat() -> None:
    calls = draw([0] * 11 + [1])
    assert generate() == "00000000000191"
    assert len(calls) == 12


def test_draws_the_alphanumeric_body_from_0_9_and_a_z() -> None:
    calls = draw(indexes("12ABC34501DE"))
    assert generate(alphanumeric=True) == "12ABC34501DE35"
    assert calls == [(0, 35)] * 12


def test_formats_the_alphanumeric_number_when_asked() -> None:
    draw(indexes("12ABC34501DE"))
    assert generate(formatted=True, alphanumeric=True) == "12.ABC.345/01DE-35"


def test_reaches_both_ends_of_the_alphabet() -> None:
    draw(indexes("Z00000000000"))
    assert generate(alphanumeric=True) == "Z0000000000001"
    draw([35] * 12)
    assert generate(alphanumeric=True) == "ZZZZZZZZZZZZ62"


def test_draws_again_when_the_alphanumeric_body_has_no_letter() -> None:
    calls = draw(indexes("847732740001A00000000000"))
    assert generate(alphanumeric=True) == "A0000000000032"
    assert len(calls) == 24


def test_keeps_an_alphanumeric_body_with_a_single_letter_even_last() -> None:
    calls = draw(indexes("00000000000A"))
    value = generate(alphanumeric=True)
    assert value[:12] == "00000000000A"
    assert validate(value).valid
    assert len(calls) == 12


def test_keeps_an_alphanumeric_body_made_of_one_letter_repeated() -> None:
    calls = draw(indexes("AAAAAAAAAAAA"))
    assert generate(alphanumeric=True) == "AAAAAAAAAAAA45"
    assert len(calls) == 12


def test_a_seeded_source_repeats_the_same_numbers() -> None:
    use_source(random.Random(2026).randint)
    first = [generate(alphanumeric=True) for _ in range(5)]
    use_source(random.Random(2026).randint)
    assert [generate(alphanumeric=True) for _ in range(5)] == first
