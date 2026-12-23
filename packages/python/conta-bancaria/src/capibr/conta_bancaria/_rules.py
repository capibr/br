"""A regra de dígito verificador de cada banco suportado (interno).

Toda regra abaixo vem de um documento publicado pelo próprio banco; veja o README para
os documentos e as suas datas. Um banco só entra quando a sua regra está escrita ali.
"""

from __future__ import annotations

from collections.abc import Callable
from typing import NamedTuple


class BankRule(NamedTuple):
    """O leiaute e os dígitos verificadores de um banco."""

    account_length: int
    """Dígitos do número da conta, sem o DV (os mais curtos são completados com zeros)."""

    letter: str
    """A letra que o banco usa como DV, além dos dígitos de 0 a 9 ('' quando não há)."""

    agency_dv: Callable[[str], tuple[str, ...]] | None
    """Os DVs aceitos de uma agência de 4 dígitos, ou None quando a agência não tem DV."""

    account_dv: Callable[[str, str], tuple[str, ...]]
    """Os DVs aceitos de uma conta, dadas a agência e a conta completada com zeros."""


def mod11_banco_do_brasil(digits: str) -> str:
    """O módulo 11 do Banco do Brasil, para o prefixo da agência e para a conta.

    Pesos de 9 a 2 a partir do dígito mais à direita (recomeçando em 9 depois do 2); o
    dígito verificador é o resto da soma por 11, e resto 10 é ``X``.
    """
    total = 0
    weight = 9
    for digit in reversed(digits):
        total += int(digit) * weight
        weight = 9 if weight == 2 else weight - 1
    rest = total % 11
    return "X" if rest == 10 else str(rest)


def mod11_bradesco(digits: str) -> tuple[str, ...]:
    """O módulo 11 do Bradesco.

    Pesos de 2 a 7 a partir do dígito mais à direita (recomeçando em 2 depois do 7); o
    dígito verificador é 11 menos o resto da soma por 11; resto 0 dá ``0`` e resto 1 dá
    ``0`` ou ``P`` (o manual aceita os dois).
    """
    total = 0
    weight = 2
    for digit in reversed(digits):
        total += int(digit) * weight
        weight = 2 if weight == 7 else weight + 1
    rest = total % 11
    if rest == 1:
        return ("0", "P")
    return ("0",) if rest == 0 else (str(11 - rest),)


def mod10_itau(digits: str) -> str:
    """O módulo 10 do Itaú.

    Pesos 2 e 1 alternados a partir do dígito mais à direita, somando os algarismos de
    cada produto; o dígito verificador é 10 menos o resto da soma por 10 (0 quando o
    resto é 0).
    """
    total = 0
    weight = 2
    for digit in reversed(digits):
        product = int(digit) * weight
        total += product // 10 + product % 10
        weight = 3 - weight
    return str((10 - total % 10) % 10)


SANTANDER_WEIGHTS: tuple[int, ...] = (9, 7, 3, 1, 0, 0, 9, 7, 1, 3, 1, 9, 7, 3)
"""Os pesos do Santander para agência (4) + ``00`` + conta (8), em ordem."""


def santander(agency: str, account: str) -> str:
    """O dígito verificador da conta no Santander.

    Agência, ``00`` e a conta de 8 dígitos multiplicadas por 9,7,3,1,0,0,9,7,1,3,1,9,7,3,
    ficando com a unidade de cada produto; o dígito verificador é 10 menos a unidade do
    total (0 quando ela é 0).
    """
    digits = f"{agency}00{account}"
    total = sum(int(digits[i]) * weight % 10 for i, weight in enumerate(SANTANDER_WEIGHTS))
    return str((10 - total % 10) % 10)


RULES: dict[str, BankRule] = {
    "001": BankRule(
        account_length=8,
        letter="X",
        agency_dv=lambda agency: (mod11_banco_do_brasil(agency),),
        account_dv=lambda _agency, account: (mod11_banco_do_brasil(account),),
    ),
    "033": BankRule(
        account_length=8,
        letter="",
        agency_dv=None,
        account_dv=lambda agency, account: (santander(agency, account),),
    ),
    "237": BankRule(
        account_length=7,
        letter="P",
        agency_dv=mod11_bradesco,
        account_dv=lambda _agency, account: mod11_bradesco(account),
    ),
    "341": BankRule(
        account_length=5,
        letter="",
        agency_dv=None,
        account_dv=lambda agency, account: (mod10_itau(agency + account),),
    ),
}
"""Os bancos suportados, pelo código COMPE."""
