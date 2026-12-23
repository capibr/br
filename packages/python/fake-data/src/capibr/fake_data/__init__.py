"""Dados de teste coerentes do Brasil (pessoas, empresas, veículos e cartões), com semente.

A mesma semente dá os mesmos dados em Python, TypeScript e PHP. A versão Python de
``@capibr/fake-data`` (TypeScript) e ``capibr/fake-data`` (PHP).
"""

from capibr.core import ReasonCode, ValidationError, ValidationException
from capibr.fake_data._fake_data import cartao, empresa, pessoa, veiculo
from capibr.fake_data._records import (
    CartaoTeste,
    Empresa,
    Pessoa,
    PessoaPixType,
    PixKey,
    Sex,
    Veiculo,
)
from capibr.fake_data._seed import with_seed

__all__ = [
    "CartaoTeste",
    "Empresa",
    "Pessoa",
    "PessoaPixType",
    "PixKey",
    "ReasonCode",
    "Sex",
    "ValidationError",
    "ValidationException",
    "Veiculo",
    "cartao",
    "empresa",
    "pessoa",
    "veiculo",
    "with_seed",
]
