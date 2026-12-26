from __future__ import annotations

import random
import re
from collections.abc import Iterator
from typing import Any, cast, get_args

import pytest

from capibr.core import use_source
from capibr.payment_card import CardBrand, PaymentCard, generate, validate
from capibr.payment_card._payment_card import GENERATE_BRANDS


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


def test_the_brands_are_the_generator_layouts() -> None:
    assert sorted(get_args(CardBrand)) == sorted(GENERATE_BRANDS)


@pytest.mark.parametrize("brand", get_args(CardBrand))
def test_generates_valid_numbers_detected_as_the_brand(brand: CardBrand) -> None:
    prefixes, length = GENERATE_BRANDS[brand]
    for _ in range(200):
        value = generate(brand)
        assert re.fullmatch(f"[0-9]{{{length}}}", value)
        assert value.startswith(prefixes)
        result = validate(value)
        assert result.valid
        assert result.meta is not None
        assert result.meta.brand == brand


def test_visa_is_the_default() -> None:
    calls = draw([0] + [1] * 13)
    assert PaymentCard.generate() == "4711111111111115"
    assert calls == [(0, 2)] + [(0, 9)] * 13


def test_draws_the_prefix_then_the_body_and_appends_the_luhn_digit() -> None:
    calls = draw([1] + [0] * 9)
    assert generate("elo") == "5041750000000000"
    assert calls == [(0, 2)] + [(0, 9)] * 9
    draw([1] + [0] * 12)
    assert generate("amex") == "370000000000002"


def test_reaches_the_last_prefix() -> None:
    draw([3] + [0] * 13)
    assert generate("mastercard").startswith("54")


def test_honors_the_formatted_flag() -> None:
    draw([0] + [1] * 13)
    assert generate(formatted=True) == "4711 1111 1111 1115"
    draw([1] + [0] * 12)
    assert generate("amex", formatted=True) == "3700 000000 00002"
    use_source(None)
    for _ in range(50):
        assert validate(generate("hipercard", formatted=True)).valid


def test_rejects_an_unknown_brand() -> None:
    for brand in ("diners", "VISA", "", "__class__"):
        with pytest.raises(ValueError, match=f"^Unknown card brand: {re.escape(brand)}$"):
            generate(cast(Any, brand))
    for value in (None, ["visa"], 1):
        with pytest.raises(ValueError, match=r"^Unknown card brand: "):
            PaymentCard.generate(cast(Any, value))


def test_a_seeded_source_repeats_the_same_numbers() -> None:
    use_source(random.Random(2026).randint)
    first = [generate(brand) for brand in get_args(CardBrand)]
    use_source(random.Random(2026).randint)
    assert [generate(brand) for brand in get_args(CardBrand)] == first
