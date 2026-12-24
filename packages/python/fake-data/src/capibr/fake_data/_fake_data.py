"""Dados fictícios coerentes para testes: pessoas, empresas, veículos e cartões de pagamento."""

from __future__ import annotations

import datetime
import string
from collections.abc import Callable, Sequence
from typing import TypeVar

from capibr import cep as cep_package
from capibr import cpf as cpf_package
from capibr import phone as phone_package
from capibr.cnh import Cnh
from capibr.cnpj import Cnpj
from capibr.cns import Cns
from capibr.core import ReasonCode, ValidationError, normalize_uf, random_digits, random_int
from capibr.cpf import Cpf
from capibr.ddd import all as all_ddds
from capibr.fake_data._dates import minus_years, parse_date, today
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
from capibr.fake_data._tables import (
    ACTIVITIES,
    CEP_RANGES,
    COMPANY_SUFFIXES,
    EMAIL_DOMAINS,
    FIRST_NAMES,
    FOLD,
    SURNAMES,
    TITULO_UF_CODES,
    UFS,
)
from capibr.ie import Ie
from capibr.license_plate import LicensePlate
from capibr.payment_card import CardBrand, PaymentCard
from capibr.phone import Phone
from capibr.pis import Pis
from capibr.pix import Pix
from capibr.renavam import Renavam
from capibr.rg import Rg
from capibr.titulo_eleitor import TituloEleitor

_T = TypeVar("_T")

PERSON_PIX_TYPES: tuple[str, ...] = ("cpf", "email", "phone", "evp")
"""Os tipos de chave PIX que uma pessoa pode receber."""

ASCII_UPPER = str.maketrans(string.ascii_lowercase, string.ascii_uppercase)
"""Passa para maiúsculas só as letras ASCII, como o strtoupper() do PHP."""

TITULO_DRAWS = 10_000
"""Máximo de títulos sorteados até sair o código do estado (1 em 28 o traz, então sempre sai)."""


def person(  # noqa: PLR0913 (as opções do gerador)
    *,
    seed: int | None = None,
    formatted: bool = False,
    reference_date: datetime.date | str | None = None,
    uf: str | None = None,
    sex: Sex | None = None,
    min_age: int = 18,
    max_age: int = 80,
    pix: PersonPixType | None = None,
) -> Person:
    """Uma pessoa fictícia.

    Nome, sexo, data de nascimento e idade, CPF, RG, CNH, título de eleitor do estado,
    PIS, CNS, CEP dentro das faixas do estado, telefone fixo e celular com um DDD do
    estado, e-mail num domínio reservado e, quando ``pix`` indica um tipo de chave, uma
    chave PIX montada dos mesmos dados. Todo documento passa na validação do seu pacote.

    ``seed`` (um inteiro dentro de ±(2^53 - 1)) dá os mesmos dados em toda linguagem;
    ``formatted`` aplica a máscara nos documentos que têm uma; ``reference_date``
    (``YYYY-MM-DD`` de 1900 em diante, ou um ``datetime.date``; hoje em UTC quando None) é
    o dia a partir do qual as idades são contadas; ``uf`` é o estado (sigla em qualquer
    caixa, com os caracteres do trim() do PHP permitidos nas pontas; sorteado quando
    None); ``sex`` é ``F`` ou ``M`` (sorteado quando None); as idades vão de ``min_age`` a
    ``max_age`` (18 a 100). Lança :class:`ValidationError` (motivo
    ``unknown_uf``) quando ``uf`` não é um estado do Brasil, e :class:`ValueError` quando
    outra opção está fora da faixa.
    """
    _check_sex(sex)
    _check_age(min_age)
    _check_age(max_age)
    if min_age > max_age:
        raise ValueError(f"fake-data: min_age ({min_age}) is above max_age ({max_age})")
    _check_pix(pix)
    reference = _reference_day(reference_date)

    def build() -> Person:
        state = _resolve_uf(uf)
        chosen_sex: Sex = sex if sex is not None else ("F" if random_int(0, 1) == 0 else "M")
        first_name = _pick(FIRST_NAMES[chosen_sex])
        middle = random_int(0, len(SURNAMES) - 1)
        last = random_int(0, len(SURNAMES) - 2)
        if last >= middle:
            last += 1
        last_name = SURNAMES[last]

        age = random_int(min_age, max_age)
        latest = minus_years(reference, age)
        earliest = minus_years(reference, age + 1) + datetime.timedelta(days=1)
        birth = earliest + datetime.timedelta(days=random_int(0, (latest - earliest).days))

        cpf = Cpf.generate(formatted=formatted)
        rg = Rg.generate()
        cnh = Cnh.generate()
        titulo_eleitor = _titulo_for(state)
        pis = Pis.generate(formatted=formatted)
        cns = Cns.generate(formatted=formatted)
        cep = _cep_for(state, formatted=formatted)
        ddd = _pick(_ddds_of(state))
        phone = Phone.generate("landline", ddd, formatted=formatted)
        mobile = Phone.generate("mobile", ddd, formatted=formatted)
        email = f"{_fold(first_name)}.{_fold(last_name)}{random_int(10, 99)}@{_pick(EMAIL_DOMAINS)}"

        keys: dict[str, Callable[[], str]] = {
            "cpf": lambda: cpf_package.strip(cpf),
            "email": lambda: email,
            "phone": lambda: f"+55{phone_package.strip(mobile)}",
            "evp": lambda: Pix.generate("evp"),
        }
        return Person(
            name=f"{first_name} {SURNAMES[middle]} {last_name}",
            sex=chosen_sex,
            birth_date=birth,
            age=age,
            cpf=cpf,
            rg=rg,
            cnh=cnh,
            titulo_eleitor=titulo_eleitor,
            pis=pis,
            cns=cns,
            uf=state,
            cep=cep,
            phone=phone,
            mobile=mobile,
            email=email,
            pix=None if pix is None else PixKey(pix, keys[pix]()),
        )

    return _seeded(seed, build)


def company(
    *,
    seed: int | None = None,
    formatted: bool = False,
    reference_date: datetime.date | str | None = None,
    uf: str | None = None,
    alphanumeric: bool = False,
) -> Company:
    """Uma empresa fictícia.

    Razão social e nome fantasia, CNPJ (numérico ou, com ``alphanumeric``, alfanumérico),
    Inscrição Estadual válida para o estado, data de abertura, CEP e telefone fixo do
    estado e um e-mail num subdomínio de ``example.com``. As opções são as de
    :func:`person`. Lança :class:`ValidationError` (motivo ``unknown_uf``) quando ``uf``
    não é um estado do Brasil, e :class:`ValueError` quando outra opção está fora da
    faixa.
    """
    reference = _reference_day(reference_date)

    def build() -> Company:
        state = _resolve_uf(uf)
        surname = _pick(SURNAMES)
        activity = _pick(ACTIVITIES)
        legal_name = f"{surname} {activity.legal} {_pick(COMPANY_SUFFIXES)}"
        trade_name = f"{activity.trade} {surname}"
        cnpj = Cnpj.generate(formatted=formatted, alphanumeric=alphanumeric)
        ie = Ie.generate(state)
        opening_date = reference - datetime.timedelta(days=random_int(30, 14_600))
        cep = _cep_for(state, formatted=formatted)
        phone = Phone.generate("landline", _pick(_ddds_of(state)), formatted=formatted)
        return Company(
            legal_name=legal_name,
            trade_name=trade_name,
            cnpj=cnpj,
            ie=ie,
            uf=state,
            opening_date=opening_date,
            cep=cep,
            phone=phone,
            email=f"contato@{_fold(trade_name).replace(' ', '-')}.example.com",
        )

    return _seeded(seed, build)


def vehicle(
    *,
    seed: int | None = None,
    formatted: bool = False,
    reference_date: datetime.date | str | None = None,
    old_plate: bool = False,
) -> Vehicle:
    """Um veículo fictício: placa (Mercosul, ou antiga com ``old_plate``), RENAVAM e ano do modelo.

    Lança :class:`ValueError` quando uma opção está fora da faixa.
    """
    year = _reference_day(reference_date).year

    def build() -> Vehicle:
        return Vehicle(
            license_plate=LicensePlate.generate(formatted=formatted, old=old_plate),
            renavam=Renavam.generate(),
            model_year=random_int(year - 20, year + 1),
        )

    return _seeded(seed, build)


def payment_card(
    *,
    seed: int | None = None,
    formatted: bool = False,
    reference_date: datetime.date | str | None = None,
    brand: CardBrand = "visa",
) -> TestPaymentCard:
    """Um cartão fictício para testes: um número da bandeira que passa no Luhn e uma validade.

    Nenhum emissor o fez, então ele não paga nada; use-o só onde um teste precisa de um
    número bem formado. Lança :class:`ValueError` quando ``brand`` não é uma bandeira
    suportada ou outra opção está fora da faixa.
    """
    year = _reference_day(reference_date).year

    def build() -> TestPaymentCard:
        number = PaymentCard.generate(brand, formatted=formatted)
        month = random_int(1, 12)
        expiry_year = (year + random_int(1, 8)) % 100
        return TestPaymentCard(number=number, brand=brand, expiry=f"{month:02d}/{expiry_year:02d}")

    return _seeded(seed, build)


def _seeded(seed: int | None, fn: Callable[[], _T]) -> _T:
    """Roda ``fn`` com os sorteios de ``seed``, ou com sorteios novos quando não há semente."""
    return fn() if seed is None else with_seed(seed, fn)


def _pick(items: Sequence[_T]) -> _T:
    """Um item de ``items``, sorteado."""
    return items[random_int(0, len(items) - 1)]


def _reference_day(value: datetime.date | str | None) -> datetime.date:
    """O dia a partir do qual as datas são contadas: a data dada, ou hoje."""
    return today() if value is None else parse_date(value)


def _resolve_uf(uf: object) -> str:
    """O estado dado, conferido, ou um sorteado."""
    if uf is None:
        return _pick(UFS)
    # A regra de UF de todos os pacotes: normalize_uf() do capibr.core.
    value = str(uf)
    code = normalize_uf(value)
    if code is None:
        # O erro traz o valor dado com as letras ASCII em maiúscula, como o strtoupper() do PHP.
        raise ValidationError("fake-data", ReasonCode.UNKNOWN_UF, value.translate(ASCII_UPPER))
    return code


def _fold(value: str) -> str:
    """A forma ASCII em minúsculas de um nome das tabelas, para endereços de e-mail."""
    return "".join(FOLD.get(char, char) for char in value.lower())


def _cep_for(uf: str, *, formatted: bool) -> str:
    """Um CEP dentro das faixas de ``uf``, com cada prefixo de cinco dígitos igualmente provável."""
    prefixes = [prefix for low, high in CEP_RANGES[uf] for prefix in range(low, high + 1)]
    value = f"{_pick(prefixes):05d}{random_digits(3)}"
    return cep_package.format(value) if formatted else value


def _ddds_of(uf: str) -> list[str]:
    """Os DDDs cujo estado é ``uf`` (o 61 pertence ao DF, embora também chegue a Goiás)."""
    return [entry.ddd for entry in all_ddds() if entry.uf == uf]


def _titulo_for(uf: str) -> str:
    """Um título de eleitor emitido em ``uf``: sorteado até um trazer o código do estado."""
    code = TITULO_UF_CODES[uf]
    voter_ids = (TituloEleitor.generate() for _ in range(TITULO_DRAWS))
    return next(voter_id for voter_id in voter_ids if voter_id[8:10] == code)


def _check_sex(sex: object) -> None:
    if sex is not None and sex not in ("F", "M"):
        raise ValueError(f"fake-data: sex must be 'F' or 'M', got {sex!r}")


def _check_age(age: object) -> None:
    if not isinstance(age, int) or isinstance(age, bool) or age < 18 or age > 100:
        raise ValueError(f"fake-data: ages must be integers from 18 to 100, got {age!r}")


def _check_pix(pix: object) -> None:
    if pix is not None and pix not in PERSON_PIX_TYPES:
        raise ValueError(f"fake-data: pix must be 'cpf', 'email', 'phone' or 'evp', got {pix!r}")
