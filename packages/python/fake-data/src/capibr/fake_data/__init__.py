"""Dados de teste coerentes do Brasil (pessoas, empresas, veículos e cartões), com semente.

A mesma semente dá os mesmos dados em Python, TypeScript e PHP. A versão Python de
``@capibr/fake-data`` (TypeScript) e ``capibr/fake-data`` (PHP).
"""

from capibr.core import ReasonCode, ValidationError, ValidationException
from capibr.fake_data._fake_data import company, payment_card, person, vehicle
from capibr.fake_data._records import (
    Company,
    Person,
    PersonPixType,
    PixKey,
    Sex,
    TestPaymentCard,
    Vehicle,
)
from capibr.fake_data._seed import with_seed

__all__ = [
    "Company",
    "Person",
    "PersonPixType",
    "PixKey",
    "ReasonCode",
    "Sex",
    "TestPaymentCard",
    "ValidationError",
    "ValidationException",
    "Vehicle",
    "company",
    "payment_card",
    "person",
    "vehicle",
    "with_seed",
]
