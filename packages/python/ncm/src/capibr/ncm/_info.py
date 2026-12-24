"""Os objetos de valor de um item da NCM."""

from __future__ import annotations

import datetime
from dataclasses import dataclass


@dataclass(frozen=True)
class NcmItem:
    """Um item da Nomenclatura Comum do Mercosul, de qualquer nível da tabela.

    Espelha a interface ``NcmItem`` do TypeScript e a classe ``NcmItem`` do PHP.
    """

    code: str
    """O código só em dígitos, por exemplo ``'01012100'`` (de 2 a 8 dígitos, conforme o nível)."""

    formatted: str
    """O código com os pontos da tabela oficial, por exemplo ``'0101.21.00'``."""

    description: str
    """A descrição do item, como a tabela oficial a escreve, sem os travessões do recuo."""

    def to_dict(self) -> dict[str, str]:
        """Os campos com as chaves do objeto TypeScript."""
        return {"code": self.code, "formatted": self.formatted, "description": self.description}


@dataclass(frozen=True)
class NcmInfo:
    """Um item da tabela vigente, com o início da vigência e os itens acima dele.

    Espelha a interface ``NcmInfo`` do TypeScript e a classe ``NcmInfo`` do PHP, com uma
    tupla no lugar da lista; :meth:`to_dict` dá as chaves e a data ``yyyy-mm-dd`` das outras
    linguagens (e de ``spec/``).
    """

    code: str
    """O código só em dígitos, por exemplo ``'01012100'``."""

    formatted: str
    """O código com os pontos da tabela oficial, por exemplo ``'0101.21.00'``."""

    description: str
    """A descrição do item, sem os travessões do recuo."""

    start_date: datetime.date
    """O início da vigência do item na tabela atual."""

    hierarchy: tuple[NcmItem, ...]
    """Os itens acima deste na tabela, do capítulo ao item imediatamente acima.

    Capítulo (2 dígitos), posição (4), subposições (5 e 6) e item (7), quando existem. Um
    capítulo dá ``()``.
    """

    def to_dict(self) -> dict[str, object]:
        """Os campos com as chaves do objeto TypeScript, a data como ``yyyy-mm-dd``."""
        return {
            "code": self.code,
            "formatted": self.formatted,
            "description": self.description,
            "startDate": self.start_date.isoformat(),
            "hierarchy": [item.to_dict() for item in self.hierarchy],
        }
