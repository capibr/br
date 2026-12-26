from __future__ import annotations

import random
import re
from collections.abc import Iterator
from typing import Any, cast, get_args

import pytest

from capibr.core import use_source
from capibr.pix import Pix, PixKeyType, generate, validate
from capibr.pix._pix import DDDS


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


def test_the_key_types() -> None:
    assert get_args(PixKeyType) == ("cpf", "cnpj", "email", "phone", "evp")


@pytest.mark.parametrize("key_type", get_args(PixKeyType))
def test_generates_valid_keys_of_each_type(key_type: PixKeyType) -> None:
    for _ in range(100):
        result = validate(generate(key_type))
        assert result.valid
        assert result.meta is not None
        assert result.meta.key_type == key_type


def test_the_default_is_a_random_key() -> None:
    value = Pix.generate()
    assert re.fullmatch(
        "[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}", value
    )
    assert validate(generate()).meta is not None


def test_cpf_and_cnpj_keys_come_from_their_generators() -> None:
    draw([5, 2, 9, 9, 8, 2, 2, 4, 7])
    assert generate("cpf") == "52998224725"
    draw([8, 4, 7, 7, 3, 2, 7, 4, 0, 0, 0, 1])
    assert generate("cnpj") == "84773274000103"


def test_email_key() -> None:
    calls = draw([1, 2, 3, 4, 5, 6, 7, 8])
    assert generate("email") == "pix12345678@example.com"
    assert calls == [(0, 9)] * 8


def test_phone_key_draws_the_area_code_then_eight_digits() -> None:
    calls = draw([0, 8, 7, 6, 5, 4, 3, 2, 1])
    assert generate("phone") == "+5511987654321"
    assert calls == [(0, 66)] + [(0, 9)] * 8
    draw([66, 0, 0, 0, 0, 0, 0, 0, 0])
    assert generate("phone") == f"+55{DDDS[66]}900000000"


def test_random_key_draws_the_variant_first() -> None:
    calls = draw([3, *range(16), *range(14)])
    assert generate("evp") == "01234567-89ab-4cde-bf01-23456789abcd"
    assert calls == [(0, 3)] + [(0, 15)] * 30
    draw([0] + [15] * 30)
    assert generate("evp") == "ffffffff-ffff-4fff-8fff-ffffffffffff"


def test_rejects_an_unknown_type() -> None:
    for key_type in ("uuid", "CPF", "", None):
        with pytest.raises(ValueError, match=r"^Unknown PIX key type: "):
            generate(cast(Any, key_type))


def test_a_seeded_source_repeats_the_same_keys() -> None:
    use_source(random.Random(2026).randint)
    first = [generate(t) for t in get_args(PixKeyType)]
    use_source(random.Random(2026).randint)
    assert [generate(t) for t in get_args(PixKeyType)] == first
