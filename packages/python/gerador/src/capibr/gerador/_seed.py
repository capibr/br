"""Sorteios com semente.

Todo gerador dos pacotes da Capibr sorteia por ``random_int()`` de ``capibr.core``, cuja
fonte :func:`with_seed` troca pela sequência Mulberry32 da semente, convertida em número
do mesmo jeito que o ``randomInt()`` do TypeScript e o ``Random::randomInt()`` do PHP:
uma semente dá os mesmos sorteios, e os mesmos dados, em toda linguagem.
"""

from __future__ import annotations

import math
from collections.abc import Callable
from typing import TypeVar

from capibr.core import RandomSource, use_source

_T = TypeVar("_T")

MAX_SEED = 9_007_199_254_740_991
"""A maior semente (2^53 - 1): acima dela, um número do JavaScript perde dígitos."""

_current: list[RandomSource | None] = [None]
"""A fonte da chamada de :func:`with_seed` em andamento, restaurada quando uma aninhada termina."""


def sequence(seed: int) -> Callable[[], int]:
    """Mulberry32: a função que dá o próximo número de 32 bits sem sinal da sequência de ``seed``.

    A semente é tomada módulo 2^32, como faz o ``seed >>> 0`` do JavaScript.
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
    """``seed`` quando é um ``int`` dentro de ±(2^53 - 1), a faixa que toda linguagem guarda exata.

    Senão, lança :class:`ValueError`.
    """
    if not isinstance(seed, int) or isinstance(seed, bool) or abs(seed) > MAX_SEED:
        raise ValueError(f"gerador: the seed must be an integer from -{MAX_SEED} to {MAX_SEED}")
    return seed


def with_seed(seed: int, fn: Callable[[], _T]) -> _T:
    """Roda ``fn`` com todo sorteio dos geradores da Capibr tirado da sequência de ``seed``.

    A mesma semente dá os mesmos dados em Python, TypeScript e PHP. A fonte de
    ``capibr.core`` é trocada enquanto ``fn`` roda e restaurada depois, mesmo quando ``fn``
    lança exceção (uma chamada aninhada restaura a fonte da chamada que a envolve). Lança
    :class:`ValueError` quando ``seed`` não é um inteiro dentro de ±(2^53 - 1).
    """
    next_number = sequence(check_seed(seed))

    def source(minimum: int, maximum: int) -> int:
        # Os passos do randomInt() do TypeScript: min + floor(Math.random() * (max - min + 1)),
        # sendo Math.random() o próximo número dividido por 2^32.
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
    """Multiplicação de 32 bits módulo 2^32, como número sem sinal (o ``Math.imul`` do JS)."""
    return (a * b) & 0xFFFFFFFF
