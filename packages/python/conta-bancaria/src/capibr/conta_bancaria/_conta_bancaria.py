"""Agency and account check digits of the banks that publish their rule."""

from __future__ import annotations

import re
import string
from dataclasses import dataclass
from typing import Literal, NamedTuple

from capibr.conta_bancaria._rules import RULES, BankRule
from capibr.core import ReasonCode, random_digits

ContaBancariaReason = Literal[
    "invalid_format", "wrong_length", "bad_check_digit", "unsupported_bank"
]
"""Why a bank account did not validate.

One of the :class:`ReasonCode` values that apply to an agency or an account
(``invalid_format``, ``wrong_length``, ``bad_check_digit``), or ``unsupported_bank`` when
the bank code is not one whose check-digit rule this package implements (the account is
then never reported as valid).
"""

ContaBancariaField = Literal["bank", "agencia", "conta"]
"""Which input a failed validation refers to."""

SEPARATORS = re.compile(r"[\t\n\v\f\r .-]")
"""What an agency or an account drops: ASCII whitespace, dots and hyphens."""

WHITESPACE = re.compile(r"[\t\n\v\f\r ]")
"""ASCII whitespace."""

ASCII_UPPER = str.maketrans(string.ascii_lowercase, string.ascii_uppercase)
"""Uppercases ASCII letters only."""

INVALID_FORMAT: ContaBancariaReason = ReasonCode.INVALID_FORMAT.value
WRONG_LENGTH: ContaBancariaReason = ReasonCode.WRONG_LENGTH.value
BAD_CHECK_DIGIT: ContaBancariaReason = ReasonCode.BAD_CHECK_DIGIT.value


@dataclass(frozen=True)
class ContaBancariaResult:
    """Rich outcome of :func:`validate`.

    Mirrors the TypeScript ``ContaBancariaResult`` and the PHP class of the same name;
    :meth:`to_dict` gives the keys the other languages (and ``spec/``) use.
    """

    valid: bool
    reason: ContaBancariaReason | None
    """None when valid. Being a ``str``, it compares equal to the :class:`ReasonCode` member."""

    field: ContaBancariaField | None
    """The input the reason refers to; None when valid."""

    bank: str | None
    """The bank's three-digit COMPE code (``'001'``), or None when not shaped like one."""

    agencia: str
    """The agency as :func:`strip` gives it."""

    conta: str
    """The account as :func:`strip` gives it."""

    def to_dict(self) -> dict[str, str | bool | None]:
        """The fields as plain data, shaped like the TypeScript object."""
        return {
            "valid": self.valid,
            "reason": self.reason,
            "field": self.field,
            "bank": self.bank,
            "agencia": self.agencia,
            "conta": self.conta,
        }


@dataclass(frozen=True)
class AgenciaConta:
    """An agency and an account, as :func:`format` and :func:`generate` give them."""

    agencia: str
    conta: str

    def to_dict(self) -> dict[str, str]:
        """The fields as plain data, shaped like the TypeScript object."""
        return {"agencia": self.agencia, "conta": self.conta}


class _Field(NamedTuple):
    """An agency or an account read as the bank lays it out: the number and its check digit."""

    number: str
    dv: str


def strip(value: str) -> str:
    """Drops ASCII whitespace, dots and hyphens and upper-cases ASCII letters.

    ``'1234-x'`` gives ``'1234X'``. Any other character is kept, so that validation
    reports it as ``invalid_format``. A value that is not a ``str`` gives ``''``.
    """
    return SEPARATORS.sub("", value).translate(ASCII_UPPER) if isinstance(value, str) else ""


def validate(bank: str | int, agencia: str, conta: str) -> ContaBancariaResult:
    """Validates an agency and an account of a bank, check digits included.

    The bank picks the rule (see :func:`supported_banks`); a bank whose rule this package
    does not implement is ``unsupported_bank``, never valid. The agency is checked first,
    then the account, each for its format, its length and then its check digit; ``field``
    says which one the reason refers to. ``bank`` is the COMPE code as an ``int`` (``1``)
    or a string (``'001'``); ``agencia`` carries its check digit when the bank's agency has
    one (``'1234-3'`` at Banco do Brasil, ``'1234'`` at Itaú); ``conta`` is the account
    with its check digit (``'12345-6'``), leading zeros may be left out.
    """
    ag = strip(agencia)
    ct = strip(conta)
    code = _normalize_bank(bank)

    def result(
        reason: ContaBancariaReason | None, field: ContaBancariaField | None
    ) -> ContaBancariaResult:
        return ContaBancariaResult(reason is None, reason, field, code, ag, ct)

    rule = RULES.get(str(code))
    if rule is None:
        return result("unsupported_bank", "bank")
    agency = _read_agency(rule, ag)
    if isinstance(agency, str):
        return result(agency, "agencia")
    account = _read_account(rule, ct)
    if isinstance(account, str):
        return result(account, "conta")
    if rule.agency_dv is not None and agency.dv not in rule.agency_dv(agency.number):
        return result(BAD_CHECK_DIGIT, "agencia")
    if account.dv not in rule.account_dv(agency.number, account.number):
        return result(BAD_CHECK_DIGIT, "conta")
    return result(None, None)


def is_valid(bank: str | int, agencia: str, conta: str) -> bool:
    """True when the agency and the account of ``bank`` are valid, check digits included."""
    return validate(bank, agencia, conta).valid


def format(bank: str | int, agencia: str, conta: str) -> AgenciaConta:  # noqa: A001
    """The agency and the account in the bank's layout.

    The number zero-padded to the bank's length, then a hyphen and the check digit
    (``AgenciaConta('1234-3', '00012345-5')``). Best-effort, does not check the digits: a
    field that cannot be read, or both fields of a bank that is not supported, are
    returned as :func:`strip` gives them.
    """
    ag = strip(agencia)
    ct = strip(conta)
    rule = _rule_of(bank)
    if rule is None:
        return AgenciaConta(ag, ct)
    agency = _read_agency(rule, ag)
    account = _read_account(rule, ct)
    return AgenciaConta(
        ag if isinstance(agency, str) else _mask(agency),
        ct if isinstance(account, str) else _mask(account),
    )


def generate(bank: str | int, *, formatted: bool = False) -> AgenciaConta:
    """Generates a valid agency and account of a supported bank, for test data.

    A Bradesco check digit that may be ``0`` or ``P`` is given as ``0``. ``formatted``
    returns them as :func:`format` gives them; otherwise unmasked. Raises
    :class:`ValueError` when the bank is not supported.
    """
    rule = _rule_of(bank)
    if rule is None:
        raise ValueError(f"conta-bancaria: unsupported bank {bank!r}")
    agency = random_digits(4)
    account = random_digits(rule.account_length)
    agencia = agency if rule.agency_dv is None else agency + rule.agency_dv(agency)[0]
    conta = account + rule.account_dv(agency, account)[0]
    return format(bank, agencia, conta) if formatted else AgenciaConta(agencia, conta)


def supported_banks() -> list[str]:
    """The COMPE codes of the banks whose check digits this package checks, in ascending order."""
    return list(RULES)


def is_supported(bank: str | int) -> bool:
    """True when ``bank`` is one of :func:`supported_banks` (``1``, ``'001'``, ``' 341 '``)."""
    return _rule_of(bank) is not None


def _normalize_bank(bank: object) -> str | None:
    """Reads a bank code as typed.

    An ``int``, or a string of 1 to 3 digits with optional ASCII whitespace around it
    (``' 1 '``, ``'001'``). Returns the zero-padded three-digit code, or None when the
    value is not shaped like one.
    """
    if not isinstance(bank, (int, str)):
        return None
    value = WHITESPACE.sub("", str(bank))
    return value.zfill(3) if re.fullmatch("[0-9]{1,3}", value) else None


def _rule_of(bank: object) -> BankRule | None:
    """The rule of a supported bank, or None."""
    # str(None) is 'None', which is no key.
    return RULES.get(str(_normalize_bank(bank)))


def _read_number(number: str, dv: str, minimum: int, maximum: int) -> _Field | ContaBancariaReason:
    """The number of an agency or an account, zero-padded to ``maximum`` digits, with its dv."""
    if re.search("[^0-9]", number):
        return INVALID_FORMAT
    if len(number) < minimum or len(number) > maximum:
        return WRONG_LENGTH
    return _Field(number.zfill(maximum), dv)


def _read_field(
    value: str, dv_chars: str | None, minimum: int, maximum: int
) -> _Field | ContaBancariaReason:
    """Splits a stripped agency or account into its number and its check digit.

    The number is zero-padded to ``maximum`` digits. Gives the reason it cannot be read
    instead: ``wrong_length`` when it is empty or the number has fewer than ``minimum`` or
    more than ``maximum`` digits, ``invalid_format`` when the number has a character that
    is not a digit or the check digit is not one of ``dv_chars`` (None when the field has
    no check digit, and its dv is then ``''``).
    """
    if dv_chars is None:
        return _read_number(value, "", minimum, maximum)
    # An empty value gives an empty check digit, which every str contains: the empty
    # number is then wrong_length.
    dv = value[-1:]
    if dv not in dv_chars:
        return INVALID_FORMAT
    return _read_number(value[:-1], dv, minimum, maximum)


def _dv_chars(rule: BankRule) -> str:
    """The characters a check digit of the bank may be: the digits, and the bank's letter."""
    return string.digits + rule.letter


def _read_agency(rule: BankRule, value: str) -> _Field | ContaBancariaReason:
    return _read_field(value, None if rule.agency_dv is None else _dv_chars(rule), 4, 4)


def _read_account(rule: BankRule, value: str) -> _Field | ContaBancariaReason:
    return _read_field(value, _dv_chars(rule), 1, rule.account_length)


def _mask(field: _Field) -> str:
    """The number, then a hyphen and the check digit when there is one."""
    return field.number if field.dv == "" else f"{field.number}-{field.dv}"
