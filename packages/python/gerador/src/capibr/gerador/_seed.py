"""Seeded draws.

Every generator of the Capibr packages draws through ``random_int()`` of ``capibr.core``,
whose source :func:`with_seed` replaces with the Mulberry32 sequence of the seed, turned
into a number the same way as the TypeScript ``randomInt()`` and the PHP
``Random::randomInt()``: one seed gives the same draws, and the same data, in every
language.
"""

from __future__ import annotations

import math
from collections.abc import Callable
from typing import TypeVar

from capibr.core import RandomSource, use_source

_T = TypeVar("_T")

MAX_SEED = 9_007_199_254_740_991
"""The largest seed (2^53 - 1): beyond it, a JavaScript number loses digits."""

_current: list[RandomSource | None] = [None]
"""The source of the :func:`with_seed` call running now, restored when a nested one ends."""


def sequence(seed: int) -> Callable[[], int]:
    """Mulberry32: the function that yields the next unsigned 32-bit number of ``seed``'s sequence.

    The seed is taken modulo 2^32, as JavaScript's ``seed >>> 0`` does.
    """
    state = seed & 0xFFFFFFFF

    def next_number() -> int:
        nonlocal state
        state = (state + 0x6D2B79F5) & 0xFFFFFFFF
        t = _mul32(state ^ (state >> 15), state | 1)
        t = ((t + _mul32(t ^ (t >> 7), t | 61)) ^ t) & 0xFFFFFFFF
        return t ^ (t >> 14)

    return next_number


def check_seed(seed: object) -> int:
    """``seed`` when it is an ``int`` within ±(2^53 - 1), the range every language holds exactly.

    Raises :class:`ValueError` otherwise.
    """
    if not isinstance(seed, int) or isinstance(seed, bool) or abs(seed) > MAX_SEED:
        raise ValueError(f"gerador: the seed must be an integer from -{MAX_SEED} to {MAX_SEED}")
    return seed


def with_seed(seed: int, fn: Callable[[], _T]) -> _T:
    """Runs ``fn`` with every draw of the Capibr generators taken from the sequence of ``seed``.

    The same seed gives the same data, in Python, TypeScript and PHP. The source of
    ``capibr.core`` is replaced while ``fn`` runs and restored afterwards, even when ``fn``
    raises (a nested call restores the source of the call around it). Raises
    :class:`ValueError` when ``seed`` is not an integer within ±(2^53 - 1).
    """
    next_number = sequence(check_seed(seed))

    def source(minimum: int, maximum: int) -> int:
        # The steps of the TypeScript randomInt(): min + floor(Math.random() * (max - min + 1)),
        # with Math.random() being the next number divided by 2^32.
        return minimum + math.floor(next_number() / 4294967296 * (maximum - minimum + 1))

    previous = _current[0]
    _current[0] = source
    use_source(source)
    try:
        return fn()
    finally:
        _current[0] = previous
        use_source(previous)


def _mul32(a: int, b: int) -> int:
    """32-bit multiplication modulo 2^32, as an unsigned number (JavaScript's ``Math.imul``)."""
    return (a * b) & 0xFFFFFFFF
