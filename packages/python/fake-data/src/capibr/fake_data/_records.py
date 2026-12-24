"""Os registros que os geradores devolvem."""

from __future__ import annotations

import datetime
from dataclasses import dataclass
from typing import Literal

from capibr.payment_card import CardBrand

Sex = Literal["F", "M"]
"""Sexo da pessoa gerada: ``F`` (feminino) ou ``M`` (masculino)."""

PersonPixType = Literal["cpf", "email", "phone", "evp"]
"""Os tipos de chave PIX que uma pessoa gerada pode receber (pessoa não tem CNPJ)."""


@dataclass(frozen=True)
class PixKey:
    """Uma chave PIX de uma pessoa gerada."""

    type: PersonPixType
    key: str
    """A chave como o PIX a aceita, sem máscara (a chave de telefone é ``+55`` e o número)."""

    def to_dict(self) -> dict[str, str]:
        """Os campos como dados simples, no formato do objeto TypeScript."""
        return {"type": self.type, "key": self.key}


@dataclass(frozen=True)
class Person:
    """Uma pessoa fictícia cujos documentos concordam entre si e com o estado.

    Espelha o ``Person`` do TypeScript e a classe de mesmo nome do PHP; :meth:`to_dict` dá
    as chaves em camelCase (e a data como ``YYYY-MM-DD``) das outras linguagens.
    """

    name: str
    sex: Sex
    birth_date: datetime.date
    age: int
    """Idade em anos completos na data de referência."""
    cpf: str
    rg: str
    """Só o formato de um RG: nenhum estado publica um dígito verificador que se possa confirmar."""
    cnh: str
    titulo_eleitor: str
    """Traz o código de ``uf`` nas posições 9 e 10."""
    pis: str
    cns: str
    uf: str
    cep: str
    """Dentro das faixas de CEP de ``uf``."""
    phone: str
    """Telefone fixo com um DDD de ``uf``."""
    mobile: str
    """Celular com o mesmo DDD."""
    email: str
    """Montado do nome, num domínio reservado para testes (``example.com``, ``.net``, ``.org``)."""
    pix: PixKey | None

    def to_dict(self) -> dict[str, object]:
        """Os campos como dados simples, no formato do objeto TypeScript."""
        return {
            "name": self.name,
            "sex": self.sex,
            "birthDate": self.birth_date.isoformat(),
            "age": self.age,
            "cpf": self.cpf,
            "rg": self.rg,
            "cnh": self.cnh,
            "tituloEleitor": self.titulo_eleitor,
            "pis": self.pis,
            "cns": self.cns,
            "uf": self.uf,
            "cep": self.cep,
            "phone": self.phone,
            "mobile": self.mobile,
            "email": self.email,
            "pix": None if self.pix is None else self.pix.to_dict(),
        }


@dataclass(frozen=True)
class Company:
    """Uma empresa fictícia cujos documentos concordam entre si e com o estado."""

    legal_name: str
    """Razão social."""
    trade_name: str
    """Nome fantasia."""
    cnpj: str
    ie: str
    """Inscrição Estadual válida para ``uf``, sem máscara."""
    uf: str
    opening_date: datetime.date
    """De 30 dias a cerca de 40 anos antes da data de referência."""
    cep: str
    phone: str
    email: str
    """Num subdomínio de ``example.com``, reservado para testes."""

    def to_dict(self) -> dict[str, str]:
        """Os campos como dados simples, no formato do objeto TypeScript."""
        return {
            "legalName": self.legal_name,
            "tradeName": self.trade_name,
            "cnpj": self.cnpj,
            "ie": self.ie,
            "uf": self.uf,
            "openingDate": self.opening_date.isoformat(),
            "cep": self.cep,
            "phone": self.phone,
            "email": self.email,
        }


@dataclass(frozen=True)
class Vehicle:
    """Um veículo fictício."""

    license_plate: str
    renavam: str
    model_year: int
    """De 20 anos antes do ano de referência até o ano seguinte a ele."""

    def to_dict(self) -> dict[str, str | int]:
        """Os campos como dados simples, no formato do objeto TypeScript."""
        return {
            "licensePlate": self.license_plate,
            "renavam": self.renavam,
            "modelYear": self.model_year,
        }


@dataclass(frozen=True)
class TestPaymentCard:
    """Um cartão de pagamento fictício, só para testes: passa no Luhn, mas nenhum emissor o fez."""

    # O nome começa com Test, mas a classe não é de testes: isto evita que o pytest tente
    # coletá-la (e avise) num módulo de testes que a importa.
    __test__ = False

    number: str
    brand: CardBrand
    expiry: str
    """``MM/YY``, de um a oito anos depois da data de referência."""

    def to_dict(self) -> dict[str, str]:
        """Os campos como dados simples, no formato do objeto TypeScript."""
        return {"number": self.number, "brand": self.brand, "expiry": self.expiry}
