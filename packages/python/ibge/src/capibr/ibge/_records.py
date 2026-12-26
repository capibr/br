"""Os objetos de valor de uma UF e de um município."""

from __future__ import annotations

from dataclasses import dataclass
from typing import Literal

Region = Literal["Norte", "Nordeste", "Sudeste", "Sul", "Centro-Oeste"]
"""As cinco grandes regiões do Brasil, com os nomes que o IBGE usa."""


@dataclass(frozen=True)
class StateInfo:
    """Uma unidade da federação: um dos 26 estados ou o Distrito Federal.

    Espelha a interface ``StateInfo`` do TypeScript e a classe ``StateInfo`` do PHP;
    :meth:`to_dict` dá as chaves das outras linguagens (e de ``spec/``).
    """

    code: int
    """O código IBGE de dois dígitos, de 11 (RO) a 53 (DF)."""

    uf: str
    """A sigla, por exemplo ``'MT'``."""

    name: str
    """O nome, por exemplo ``'Mato Grosso'``."""

    region: Region
    """A grande região, por exemplo ``'Centro-Oeste'``."""

    def to_dict(self) -> dict[str, int | str]:
        """Os campos como dados simples, no formato do objeto TypeScript."""
        return {"code": self.code, "uf": self.uf, "name": self.name, "region": self.region}


@dataclass(frozen=True)
class Municipality:
    """Um município da Divisão Territorial Brasileira do IBGE.

    Espelha a interface ``Municipality`` do TypeScript e a classe ``Municipality`` do PHP;
    :meth:`to_dict` dá as chaves em camelCase das outras linguagens (e de ``spec/``).
    """

    code: int
    """O código IBGE de sete dígitos: os dois da UF, cinco do município e o verificador."""

    name: str
    """O nome, como o IBGE o escreve, por exemplo ``"Alta Floresta D'Oeste"``."""

    uf: str
    """A sigla da UF, por exemplo ``'RO'``."""

    intermediate_region_code: int
    """O código de quatro dígitos da região geográfica intermediária."""

    intermediate_region_name: str
    """O nome da região geográfica intermediária."""

    immediate_region_code: int
    """O código de seis dígitos da região geográfica imediata."""

    immediate_region_name: str
    """O nome da região geográfica imediata."""

    def to_dict(self) -> dict[str, int | str]:
        """Os campos como dados simples, com as chaves em camelCase do objeto TypeScript."""
        return {
            "code": self.code,
            "name": self.name,
            "uf": self.uf,
            "intermediateRegionCode": self.intermediate_region_code,
            "intermediateRegionName": self.intermediate_region_name,
            "immediateRegionCode": self.immediate_region_code,
            "immediateRegionName": self.immediate_region_name,
        }
