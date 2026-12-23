"""Coherent fake test data of Brazil (people, companies, vehicles and cards), seeded.

The same seed gives the same data in Python, TypeScript and PHP. The Python counterpart
of ``@capibr/gerador`` (TypeScript) and ``capibr/gerador`` (PHP).
"""

from capibr.core import ReasonCode, ValidationError, ValidationException
from capibr.gerador._gerador import cartao, empresa, pessoa, veiculo
from capibr.gerador._records import (
    CartaoTeste,
    Empresa,
    Pessoa,
    PessoaPixType,
    PixKey,
    Sex,
    Veiculo,
)
from capibr.gerador._seed import with_seed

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
