"""Funções de sorteio compartilhadas pelos geradores de documentos.

Servem para produzir dados de teste, não são fonte criptográfica de identificadores.
"""

from __future__ import annotations

from collections.abc import Callable
from random import SystemRandom

RandomSource = Callable[[int, int], int]
"""Devolve um inteiro no intervalo fechado [min, max]."""

_system = SystemRandom()
_source: RandomSource | None = None


def random_int(minimum: int, maximum: int) -> int:
    """Devolve um inteiro sorteado no intervalo fechado [minimum, maximum]."""
    source = _system.randint if _source is None else _source
    return source(minimum, maximum)


def random_digits(length: int, prefix: str = "") -> str:
    """Devolve ``length`` dígitos sorteados, mantendo um prefixo fixo opcional."""
    return prefix + "".join(str(random_int(0, 9)) for _ in range(len(prefix), length))


def use_source(source: RandomSource | None) -> RandomSource | None:
    """Troca a fonte de números de :func:`random_int`; ``None`` volta à fonte padrão.

    A fonte padrão sorteia pelo sistema operacional (``random.SystemRandom``). Passe o
    ``randint`` de um gerador com semente para repetir a geração, por exemplo
    ``use_source(random.Random(42).randint)``, ou uma função que devolve números fixos
    nos testes (o ``Random::useSource()`` do PHP).

    Devolve a fonte que estava em uso (``None`` quando era a padrão), para que quem troca
    a fonte por um tempo a restaure depois, como o ``withSource`` do Java.
    """
    global _source  # noqa: PLW0603 (uma fonte por processo, como nas outras linguagens)
    previous = _source
    _source = source
    return previous
