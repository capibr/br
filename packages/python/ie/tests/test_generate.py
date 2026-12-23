from __future__ import annotations

import random
from collections.abc import Iterator

import pytest

from capibr.core import use_source
from capibr.ie import Ie, InvalidStateRuleError, StateEnum, generate, validate
from capibr.ie._rules import RULES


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


@pytest.mark.parametrize("state", list(StateEnum), ids=[s.name for s in StateEnum])
def test_generates_valid_numbers_for_every_state(state: StateEnum) -> None:
    rule = RULES[state.name]
    lengths = set()
    for _ in range(60):
        value = generate(state)
        assert value.isdigit()
        assert value.startswith(rule.prefix)
        lengths.add(len(value))
        assert validate(value, state.name).valid
    assert lengths <= set(rule.lengths)


def test_draws_every_length_of_a_state_with_two() -> None:
    lengths = {len(generate("RO")) for _ in range(200)}
    assert lengths == {9, 14}


def test_draws_the_length_then_the_digits_after_the_prefix() -> None:
    calls = draw([0, 1, 1, 6, 2, 7, 6, 5])
    assert Ie.generate("AM") == "041162765"
    assert calls == [(0, 0)] + [(0, 9)] * 7


def test_draws_again_until_the_number_is_valid() -> None:
    calls = draw([0, 1, 1, 6, 2, 7, 6, 4, 0, 1, 1, 6, 2, 7, 6, 5])
    assert generate(13) == "041162765"
    assert len(calls) == 16


def test_picks_the_length_from_the_state_lengths() -> None:
    calls = draw([1, 2, 7, 3, 0, 4, 4, 7, 7, 3, 5, 2, 4, 9, 8])
    assert generate("ro") == "27304477352498"
    assert calls[0] == (0, 1)


def test_rejects_an_unknown_state() -> None:
    with pytest.raises(InvalidStateRuleError) as caught:
        generate("XX")
    assert caught.value.document == "ie"
    assert caught.value.normalized == ""
    assert str(caught.value) == "ie: unknown_uf"


def test_a_seeded_source_repeats_the_same_numbers() -> None:
    use_source(random.Random(2026).randint)
    first = [generate(state) for state in StateEnum]
    use_source(random.Random(2026).randint)
    assert [generate(state) for state in StateEnum] == first
