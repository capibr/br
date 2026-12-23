"""The records the generators return."""

from __future__ import annotations

import datetime
from dataclasses import dataclass
from typing import Literal

from capibr.cartao import CardBrand

Sex = Literal["F", "M"]
"""Sex of a generated person: ``F`` (feminino) or ``M`` (masculino)."""

PessoaPixType = Literal["cpf", "email", "phone", "evp"]
"""Kinds of PIX key a generated person can get (a person has no CNPJ)."""


@dataclass(frozen=True)
class PixKey:
    """A PIX key of a generated person."""

    type: PessoaPixType
    key: str
    """The key as PIX takes it, unmasked (a phone key is ``+55`` and the number)."""

    def to_dict(self) -> dict[str, str]:
        """The fields as plain data, shaped like the TypeScript object."""
        return {"type": self.type, "key": self.key}


@dataclass(frozen=True)
class Pessoa:
    """A fake person whose documents agree with each other and with the state.

    Mirrors the TypeScript ``Pessoa`` and the PHP class of the same name; :meth:`to_dict`
    gives the camelCase keys (and the date as ``YYYY-MM-DD``) the other languages use.
    """

    name: str
    sex: Sex
    birth_date: datetime.date
    age: int
    """Age in whole years on the reference date."""
    cpf: str
    rg: str
    """Shape of an RG only: no state publishes a check digit that could be confirmed."""
    cnh: str
    titulo_eleitor: str
    """Carries the code of ``uf`` in positions 9 and 10."""
    pis: str
    cns: str
    uf: str
    cep: str
    """Inside the CEP ranges of ``uf``."""
    phone: str
    """Landline with an area code of ``uf``."""
    mobile: str
    """Mobile with the same area code."""
    email: str
    """Built from the name, on a domain reserved for tests (``example.com``, ``.net``, ``.org``)."""
    pix: PixKey | None

    def to_dict(self) -> dict[str, object]:
        """The fields as plain data, shaped like the TypeScript object."""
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
class Empresa:
    """A fake company whose documents agree with each other and with the state."""

    legal_name: str
    """Razão social."""
    trade_name: str
    """Nome fantasia."""
    cnpj: str
    ie: str
    """Inscrição Estadual valid for ``uf``, unmasked."""
    uf: str
    opening_date: datetime.date
    """From 30 days to about 40 years before the reference date."""
    cep: str
    phone: str
    email: str
    """On a subdomain of ``example.com``, reserved for tests."""

    def to_dict(self) -> dict[str, str]:
        """The fields as plain data, shaped like the TypeScript object."""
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
class Veiculo:
    """A fake vehicle."""

    placa: str
    renavam: str
    model_year: int
    """From 20 years before the reference year to the year after it."""

    def to_dict(self) -> dict[str, str | int]:
        """The fields as plain data, shaped like the TypeScript object."""
        return {"placa": self.placa, "renavam": self.renavam, "modelYear": self.model_year}


@dataclass(frozen=True)
class CartaoTeste:
    """A fake payment card, for tests only: it passes Luhn but no issuer ever made it."""

    number: str
    brand: CardBrand
    expiry: str
    """``MM/YY``, one to eight years after the reference date."""

    def to_dict(self) -> dict[str, str]:
        """The fields as plain data, shaped like the TypeScript object."""
        return {"number": self.number, "brand": self.brand, "expiry": self.expiry}
