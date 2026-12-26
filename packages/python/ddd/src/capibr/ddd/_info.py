"""O objeto de valor de um Código Nacional."""

from __future__ import annotations

from dataclasses import dataclass


@dataclass(frozen=True)
class DddInfo:
    """Um Código Nacional (DDD) do plano de numeração da Anatel.

    Espelha a interface ``DddInfo`` do TypeScript e a classe ``DddInfo`` do PHP, com
    tuplas no lugar das listas para que a tabela embutida não mude; :meth:`to_dict` dá as
    chaves e as listas das outras linguagens (e de ``spec/``).
    """

    ddd: str
    """O código de dois dígitos, por exemplo ``'11'``."""

    uf: str
    """O estado (UF) a que o código pertence, por exemplo ``'SP'``."""

    ufs: tuple[str, ...]
    """Todos os estados com algum município sob o código na tabela da Anatel.

    Em geral só ``uf``; o ``'61'`` também cobre municípios de Goiás em volta de Brasília.
    """

    cities: tuple[str, ...]
    """Municípios sob o código, como lidos nas tabelas da Anatel.

    A capital do estado primeiro, quando o código a cobre, e depois outras cidades
    grandes ou polos regionais. Não é a lista completa.
    """

    def to_dict(self) -> dict[str, str | list[str]]:
        """Os campos como dados simples, com listas, no formato do objeto TypeScript."""
        return {
            "ddd": self.ddd,
            "uf": self.uf,
            "ufs": list(self.ufs),
            "cities": list(self.cities),
        }
