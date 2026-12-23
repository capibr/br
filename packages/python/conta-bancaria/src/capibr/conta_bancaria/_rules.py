"""The check-digit rule of each supported bank (internal).

Every rule below comes from a document published by the bank itself; see the README for
the documents and their dates. A bank goes in only when its rule is written down there.
"""

from __future__ import annotations

from collections.abc import Callable
from typing import NamedTuple


class BankRule(NamedTuple):
    """One bank's layout and check digits."""

    account_length: int
    """Digits of the account number, without its check digit (shorter ones are zero-padded)."""

    letter: str
    """The letter the bank uses as a check digit, besides the digits 0 to 9 ('' for none)."""

    agency_dv: Callable[[str], tuple[str, ...]] | None
    """The accepted check digits of a 4-digit agency, or None when the agency has none."""

    account_dv: Callable[[str, str], tuple[str, ...]]
    """The accepted check digits of an account, given the agency and the padded account."""


def mod11_banco_do_brasil(digits: str) -> str:
    """Banco do Brasil's módulo 11, for the agency prefix and the account.

    Weights 9 down to 2 from the rightmost digit (starting over at 9 after 2), the check
    digit is the remainder of the sum by 11, and a remainder of 10 is ``X``.
    """
    total = 0
    weight = 9
    for digit in reversed(digits):
        total += int(digit) * weight
        weight = 9 if weight == 2 else weight - 1
    rest = total % 11
    return "X" if rest == 10 else str(rest)


def mod11_bradesco(digits: str) -> tuple[str, ...]:
    """Bradesco's módulo 11.

    Weights 2 to 7 from the rightmost digit (starting over at 2 after 7), the check digit
    is 11 minus the remainder of the sum by 11; a remainder of 0 gives ``0``, and a
    remainder of 1 gives ``0`` or ``P`` (the manual allows both).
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
    """Itaú's módulo 10.

    Weights 2 and 1 alternating from the rightmost digit, the digits of each product are
    summed, and the check digit is 10 minus the remainder of the sum by 10 (0 when the
    remainder is 0).
    """
    total = 0
    weight = 2
    for digit in reversed(digits):
        product = int(digit) * weight
        total += product // 10 + product % 10
        weight = 3 - weight
    return str((10 - total % 10) % 10)


SANTANDER_WEIGHTS: tuple[int, ...] = (9, 7, 3, 1, 0, 0, 9, 7, 1, 3, 1, 9, 7, 3)
"""Santander's weights for agency (4) + ``00`` + account (8), in order."""


def santander(agency: str, account: str) -> str:
    """Santander's account check digit.

    Agency, ``00`` and the 8-digit account multiplied by 9,7,3,1,0,0,9,7,1,3,1,9,7,3,
    keeping the units of each product; the check digit is 10 minus the units of the total
    (0 when they are 0).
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
"""The supported banks, by COMPE code."""
