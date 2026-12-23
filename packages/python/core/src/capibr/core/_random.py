"""Random helpers shared by document generators.

Intended for producing test fixtures, not a cryptographic source of identifiers.
"""

from __future__ import annotations

from collections.abc import Callable
from random import SystemRandom

RandomSource = Callable[[int, int], int]
"""Returns an integer in the inclusive range [min, max]."""

_system = SystemRandom()
_source: RandomSource | None = None


def random_int(minimum: int, maximum: int) -> int:
    """Returns a random integer in the inclusive range [minimum, maximum]."""
    source = _system.randint if _source is None else _source
    return source(minimum, maximum)


def random_digits(length: int, prefix: str = "") -> str:
    """Returns a string of ``length`` random digits, keeping an optional fixed prefix."""
    return prefix + "".join(str(random_int(0, 9)) for _ in range(len(prefix), length))


def use_source(source: RandomSource | None) -> None:
    """Replaces the number source behind :func:`random_int`; ``None`` restores the default.

    The default draws from the operating system (``random.SystemRandom``). Pass a
    seeded generator's ``randint`` to make generation repeatable, e.g.
    ``use_source(random.Random(42).randint)``, or a function that returns fixed
    numbers in tests (the PHP ``Random::useSource()``).
    """
    global _source  # noqa: PLW0603 (one process-wide source, as in the other languages)
    _source = source
