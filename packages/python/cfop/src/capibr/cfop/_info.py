"""O objeto de valor de uma entrada da Tabela de CFOP."""

from __future__ import annotations

import datetime
from dataclasses import dataclass
from typing import Literal

CfopDirection = Literal["entry", "exit"]
"""O sentido da operação: ``"entry"`` (entrada, 1, 2 e 3) ou ``"exit"`` (saída, 5, 6 e 7)."""

CfopScope = Literal["state", "interstate", "foreign"]
"""O alcance da operação: dentro do estado (1 e 5), com outro estado (2 e 6) ou com o exterior."""

CfopFuelIndicator = Literal[0, 1, 2]
"""O indicador ``indComb`` da tabela: 0 (não é CFOP de combustível), 1 ou 2."""


@dataclass(frozen=True)
class CfopInfo:
    """Um Código Fiscal de Operações e Prestações (CFOP) da Tabela de CFOP.

    Espelha a interface ``CfopInfo`` do TypeScript e a classe ``CfopInfo`` do PHP, com os
    nomes em snake_case e as datas como ``datetime.date``; :meth:`to_dict` dá as chaves em
    camelCase e as datas ``yyyy-mm-dd`` das outras linguagens (e de ``spec/``).
    """

    code: str
    """O código de quatro dígitos, como ``"5102"``."""

    formatted: str
    """O código com o ponto depois do primeiro dígito, como ``"5.102"``."""

    title: str
    """O título do CFOP, como a tabela o escreve."""

    description: str
    """A descrição (nota explicativa) do CFOP, como a tabela a escreve."""

    start_date: datetime.date
    """O início de vigência."""

    end_date: datetime.date | None
    """O último dia de vigência, ou ``None`` quando o código não tem fim."""

    direction: CfopDirection
    """Entrada (1, 2 e 3) ou saída (5, 6 e 7)."""

    scope: CfopScope
    """Estadual (1 e 5), interestadual (2 e 6) ou com o exterior (3 e 7)."""

    allowed_in_nfe: bool
    """``indNFe``: o CFOP é aceito na NF-e."""

    communication: bool
    """``indComunica``: CFOP de prestação de serviço de comunicação."""

    transport: bool
    """``indTransp``: CFOP de prestação de serviço de transporte ou ligado a ela."""

    goods_return: bool
    """``indDevol``: CFOP de devolução."""

    shipment_return: bool
    """``indRetor``: CFOP de retorno (a volta do que saiu em remessa)."""

    annulment: bool
    """``indAnula``: CFOP de anulação de valor."""

    shipment: bool
    """``indRemes``: CFOP de remessa."""

    fuel: bool
    """``indComb`` diferente de 0: CFOP de combustível ou lubrificante."""

    fuel_indicator: CfopFuelIndicator
    """O valor de ``indComb`` como a tabela o traz (0, 1 ou 2)."""

    ibs_cbs_only_taxpayer: bool
    """``indExcIBSCBS``: CFOP marcado para o contribuinte exclusivo do IBS e da CBS."""

    def to_dict(self) -> dict[str, str | int | bool | None]:
        """Os campos como dados simples, no formato do objeto TypeScript."""
        return {
            "code": self.code,
            "formatted": self.formatted,
            "title": self.title,
            "description": self.description,
            "startDate": self.start_date.isoformat(),
            "endDate": None if self.end_date is None else self.end_date.isoformat(),
            "direction": self.direction,
            "scope": self.scope,
            "allowedInNfe": self.allowed_in_nfe,
            "communication": self.communication,
            "transport": self.transport,
            "goodsReturn": self.goods_return,
            "shipmentReturn": self.shipment_return,
            "annulment": self.annulment,
            "shipment": self.shipment,
            "fuel": self.fuel,
            "fuelIndicator": self.fuel_indicator,
            "ibsCbsOnlyTaxpayer": self.ibs_cbs_only_taxpayer,
        }
