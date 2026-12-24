"""Dígitos verificadores de agência e conta dos bancos que publicam a sua regra."""

from __future__ import annotations

import re
import string
from dataclasses import dataclass
from typing import Literal, NamedTuple

from capibr.bank_account._rules import RULES, BankRule
from capibr.core import ReasonCode, random_digits

BankAccountReason = Literal["invalid_format", "wrong_length", "bad_check_digit", "unsupported_bank"]
"""Por que uma conta bancária não passou na validação.

Um dos valores de :class:`ReasonCode` que se aplicam a agência ou conta
(``invalid_format``, ``wrong_length``, ``bad_check_digit``), ou ``unsupported_bank`` quando
o código do banco não é de um banco cuja regra de dígito este pacote implementa (a conta
então nunca é dada como válida).
"""

BankAccountField = Literal["bank", "branch", "account"]
"""A que entrada uma validação reprovada se refere."""

SEPARATORS = re.compile(r"[\t\n\v\f\r .-]")
"""O que a agência ou a conta descarta: espaço em branco ASCII, pontos e hífens."""

WHITESPACE = re.compile(r"[\t\n\v\f\r ]")
"""Espaço em branco ASCII."""

ASCII_UPPER = str.maketrans(string.ascii_lowercase, string.ascii_uppercase)
"""Passa para maiúsculas só as letras ASCII."""

INVALID_FORMAT: BankAccountReason = ReasonCode.INVALID_FORMAT.value
WRONG_LENGTH: BankAccountReason = ReasonCode.WRONG_LENGTH.value
BAD_CHECK_DIGIT: BankAccountReason = ReasonCode.BAD_CHECK_DIGIT.value


@dataclass(frozen=True)
class BankAccountResult:
    """Resultado detalhado de :func:`validate`.

    Espelha o ``BankAccountResult`` do TypeScript e a classe de mesmo nome do PHP;
    :meth:`to_dict` dá as chaves das outras linguagens (e de ``spec/``).
    """

    valid: bool
    reason: BankAccountReason | None
    """None quando válido. Por ser ``str``, é igual ao membro de :class:`ReasonCode`."""

    field: BankAccountField | None
    """A entrada a que o motivo se refere; None quando válido."""

    bank: str | None
    """O código COMPE do banco, de três dígitos (``'001'``), ou None quando não tem esse formato."""

    branch: str
    """A agência como :func:`strip` a dá."""

    account: str
    """A conta como :func:`strip` a dá."""

    def to_dict(self) -> dict[str, str | bool | None]:
        """Os campos como dados simples, no formato do objeto TypeScript."""
        return {
            "valid": self.valid,
            "reason": self.reason,
            "field": self.field,
            "bank": self.bank,
            "branch": self.branch,
            "account": self.account,
        }


@dataclass(frozen=True)
class BranchAndAccount:
    """Uma agência e uma conta, como :func:`format` e :func:`generate` as dão."""

    branch: str
    account: str

    def to_dict(self) -> dict[str, str]:
        """Os campos como dados simples, no formato do objeto TypeScript."""
        return {"branch": self.branch, "account": self.account}


class _Field(NamedTuple):
    """Uma agência ou conta lida no leiaute do banco: o número e o seu dígito verificador."""

    number: str
    dv: str


def strip(value: str) -> str:
    """Descarta espaço em branco ASCII, pontos e hífens e passa as letras ASCII para maiúsculas.

    ``'1234-x'`` dá ``'1234X'``. Qualquer outro caractere fica, para que a validação o
    aponte como ``invalid_format``. Um valor que não é ``str`` dá ``''``.
    """
    return SEPARATORS.sub("", value).translate(ASCII_UPPER) if isinstance(value, str) else ""


def validate(bank: str | int, branch: str, account: str) -> BankAccountResult:
    """Valida a agência e a conta de um banco, dígitos verificadores incluídos.

    O banco escolhe a regra (veja :func:`supported_banks`); um banco cuja regra este
    pacote não implementa é ``unsupported_bank``, nunca válido. A agência é conferida
    primeiro e depois a conta, cada uma pelo formato, pelo tamanho e então pelo dígito
    verificador; ``field`` diz a qual delas o motivo se refere. ``bank`` é o código COMPE
    como ``int`` (``1``) ou texto (``'001'``); ``branch`` traz o dígito verificador quando
    a agência do banco tem um (``'1234-3'`` no Banco do Brasil, ``'1234'`` no Itaú);
    ``account`` é a conta com o dígito verificador (``'12345-6'``), e os zeros à esquerda
    podem ser omitidos.
    """
    stripped_branch = strip(branch)
    stripped_account = strip(account)
    code = _normalize_bank(bank)

    def result(
        reason: BankAccountReason | None, field: BankAccountField | None
    ) -> BankAccountResult:
        return BankAccountResult(
            reason is None, reason, field, code, stripped_branch, stripped_account
        )

    rule = RULES.get(str(code))
    if rule is None:
        return result("unsupported_bank", "bank")
    branch_field = _read_branch(rule, stripped_branch)
    if isinstance(branch_field, str):
        return result(branch_field, "branch")
    account_field = _read_account(rule, stripped_account)
    if isinstance(account_field, str):
        return result(account_field, "account")
    if rule.branch_dv is not None and branch_field.dv not in rule.branch_dv(branch_field.number):
        return result(BAD_CHECK_DIGIT, "branch")
    if account_field.dv not in rule.account_dv(branch_field.number, account_field.number):
        return result(BAD_CHECK_DIGIT, "account")
    return result(None, None)


def is_valid(bank: str | int, branch: str, account: str) -> bool:
    """Verdadeiro quando a agência e a conta de ``bank`` são válidas, dígitos incluídos."""
    return validate(bank, branch, account).valid


def format(bank: str | int, branch: str, account: str) -> BranchAndAccount:  # noqa: A001 (o nome usado em toda linguagem da Capibr)
    """A agência e a conta no leiaute do banco.

    O número completado com zeros até o tamanho do banco, depois um hífen e o dígito
    verificador (``BranchAndAccount('1234-3', '00012345-5')``). Não confere os dígitos: um
    campo que não pode ser lido, ou os dois campos de um banco não suportado, voltam
    como :func:`strip` os dá.
    """
    stripped_branch = strip(branch)
    stripped_account = strip(account)
    rule = _rule_of(bank)
    if rule is None:
        return BranchAndAccount(stripped_branch, stripped_account)
    branch_field = _read_branch(rule, stripped_branch)
    account_field = _read_account(rule, stripped_account)
    return BranchAndAccount(
        stripped_branch if isinstance(branch_field, str) else _mask(branch_field),
        stripped_account if isinstance(account_field, str) else _mask(account_field),
    )


def generate(bank: str | int, *, formatted: bool = False) -> BranchAndAccount:
    """Gera uma agência e uma conta válidas de um banco suportado, para dados de teste.

    Um dígito do Bradesco que pode ser ``0`` ou ``P`` sai como ``0``. ``formatted`` as
    devolve como :func:`format` as dá; sem ele, sem máscara. Lança :class:`ValueError`
    quando o banco não é suportado.
    """
    rule = _rule_of(bank)
    if rule is None:
        raise ValueError(f"conta-bancaria: unsupported bank {bank!r}")
    branch_number = random_digits(4)
    account_number = random_digits(rule.account_length)
    branch = (
        branch_number
        if rule.branch_dv is None
        else branch_number + rule.branch_dv(branch_number)[0]
    )
    account = account_number + rule.account_dv(branch_number, account_number)[0]
    return format(bank, branch, account) if formatted else BranchAndAccount(branch, account)


def supported_banks() -> list[str]:
    """Os códigos COMPE dos bancos cujos dígitos este pacote confere, em ordem crescente."""
    return list(RULES)


def is_supported(bank: str | int) -> bool:
    """Verdadeiro se ``bank`` é um de :func:`supported_banks` (``1``, ``'001'``, ``' 341 '``)."""
    return _rule_of(bank) is not None


def _normalize_bank(bank: object) -> str | None:
    """Lê um código de banco como digitado.

    Um ``int``, ou um texto de 1 a 3 dígitos com espaço em branco ASCII opcional em volta
    (``' 1 '``, ``'001'``). Devolve o código de três dígitos completado com zeros, ou None
    quando o valor não tem esse formato.
    """
    if not isinstance(bank, (int, str)):
        return None
    value = WHITESPACE.sub("", str(bank))
    return value.zfill(3) if re.fullmatch("[0-9]{1,3}", value) else None


def _rule_of(bank: object) -> BankRule | None:
    """A regra de um banco suportado, ou None."""
    # str(None) é 'None', que não é chave.
    return RULES.get(str(_normalize_bank(bank)))


def _read_number(number: str, dv: str, minimum: int, maximum: int) -> _Field | BankAccountReason:
    """O número de uma agência ou conta, completado com zeros até ``maximum``, com o seu DV."""
    if re.search("[^0-9]", number):
        return INVALID_FORMAT
    if len(number) < minimum or len(number) > maximum:
        return WRONG_LENGTH
    return _Field(number.zfill(maximum), dv)


def _read_field(
    value: str, dv_chars: str | None, minimum: int, maximum: int
) -> _Field | BankAccountReason:
    """Divide uma agência ou conta sem máscara no número e no dígito verificador.

    O número é completado com zeros até ``maximum`` dígitos. Se não puder ser lido,
    devolve o motivo: ``wrong_length`` quando está vazio ou o número tem menos de
    ``minimum`` ou mais de ``maximum`` dígitos, ``invalid_format`` quando o número tem um
    caractere que não é dígito ou o dígito verificador não é um de ``dv_chars`` (None
    quando o campo não tem dígito verificador, e o DV fica ``''``).
    """
    if dv_chars is None:
        return _read_number(value, "", minimum, maximum)
    # Um valor vazio dá um DV vazio, que toda str contém: o número vazio é então
    # wrong_length.
    dv = value[-1:]
    if dv not in dv_chars:
        return INVALID_FORMAT
    return _read_number(value[:-1], dv, minimum, maximum)


def _dv_chars(rule: BankRule) -> str:
    """Os caracteres que um DV do banco pode ter: os dígitos e a letra do banco."""
    return string.digits + rule.letter


def _read_branch(rule: BankRule, value: str) -> _Field | BankAccountReason:
    return _read_field(value, None if rule.branch_dv is None else _dv_chars(rule), 4, 4)


def _read_account(rule: BankRule, value: str) -> _Field | BankAccountReason:
    return _read_field(value, _dv_chars(rule), 1, rule.account_length)


def _mask(field: _Field) -> str:
    """O número, depois um hífen e o dígito verificador, quando houver."""
    return field.number if field.dv == "" else f"{field.number}-{field.dv}"
