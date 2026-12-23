from __future__ import annotations

import random
from collections.abc import Iterator

import pytest

from capibr.core import random_digits, random_int, use_source


@pytest.fixture(autouse=True)
def _restore_source() -> Iterator[None]:
    yield
    use_source(None)


def test_random_int_stays_in_the_inclusive_range_and_reaches_both_ends() -> None:
    seen = set()
    for _ in range(2000):
        n = random_int(0, 9)
        assert 0 <= n <= 9
        seen.add(n)
    assert seen == set(range(10))


def test_random_int_with_a_single_value_range() -> None:
    assert random_int(4, 4) == 4


def test_random_int_asks_the_source() -> None:
    calls: list[tuple[int, int]] = []

    def source(minimum: int, maximum: int) -> int:
        calls.append((minimum, maximum))
        return 42

    use_source(source)
    assert random_int(3, 7) == 42
    assert calls == [(3, 7)]


def test_use_source_none_restores_the_default() -> None:
    use_source(lambda _a, _b: 42)
    use_source(None)
    assert {random_int(0, 1) for _ in range(200)} == {0, 1}


def test_use_source_returns_the_source_it_replaces() -> None:
    def first(_a: int, _b: int) -> int:
        return 1

    def second(_a: int, _b: int) -> int:
        return 2

    assert use_source(first) is None
    assert use_source(second) is first
    assert random_int(0, 9) == 2
    assert use_source(None) is second
    assert use_source(None) is None


def test_a_seeded_source_repeats_the_same_numbers() -> None:
    use_source(random.Random(7).randint)
    first = random_digits(20)
    use_source(random.Random(7).randint)
    assert random_digits(20) == first


def test_random_digits_returns_exactly_length_digits() -> None:
    assert len(random_digits(9)) == 9
    assert random_digits(9).isdigit()
    assert len(random_digits(1)) == 1
    assert random_digits(0) == ""


def test_random_digits_keeps_the_prefix() -> None:
    value = random_digits(8, "78")
    assert value.startswith("78")
    assert len(value) == 8
    assert random_digits(2, "78") == "78"
    assert random_digits(1, "78") == "78"


def test_random_digits_draws_each_digit_with_random_int_0_9() -> None:
    calls: list[tuple[int, int]] = []

    def source(minimum: int, maximum: int) -> int:
        calls.append((minimum, maximum))
        return len(calls)

    use_source(source)
    assert random_digits(5, "7") == "71234"
    assert calls == [(0, 9)] * 4
