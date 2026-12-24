from __future__ import annotations

import datetime
import random
import re
import time
from collections.abc import Callable, Iterator
from typing import Any, cast, get_args

import pytest

from capibr import cep as cep_package
from capibr import cnpj as cnpj_package
from capibr import cpf as cpf_package
from capibr import fake_data
from capibr import ie as ie_package
from capibr import license_plate as license_plate_package
from capibr import payment_card as payment_card_package
from capibr import phone as phone_package
from capibr.cnh import Cnh
from capibr.cns import Cns
from capibr.core import random_int, use_source
from capibr.ddd import info as ddd_info
from capibr.fake_data import (
    Company,
    Person,
    PersonPixType,
    PixKey,
    ReasonCode,
    Sex,
    TestPaymentCard,
    ValidationError,
    Vehicle,
    company,
    payment_card,
    person,
    vehicle,
    with_seed,
)
from capibr.fake_data._dates import EPOCH, ISO_DATE, minus_years, parse_date, today
from capibr.fake_data._fake_data import (
    PERSON_PIX_TYPES,
    TITULO_DRAWS,
    _cep_for,
    _fold,
    _titulo_for,
)
from capibr.fake_data._seed import MAX_SEED, check_seed, sequence
from capibr.fake_data._tables import CEP_RANGES, FOLD, TITULO_UF_CODES, UFS
from capibr.pis import Pis
from capibr.renavam import Renavam
from capibr.rg import Rg
from capibr.titulo_eleitor import TituloEleitor

D = datetime.date
REF = "2026-12-23"


@pytest.fixture(autouse=True)
def _restore_source() -> Iterator[None]:
    yield
    use_source(None)


def picks(*numbers: int) -> Callable[[int, int], int]:
    """Uma fonte que devolve ``numbers`` em ordem e depois números sorteados com semente."""
    queue = list(numbers)
    seeded = random.Random(11)

    def source(minimum: int, maximum: int) -> int:
        return queue.pop(0) if queue else seeded.randint(minimum, maximum)

    return source


def at_ends(*ranges: tuple[int, int], highest: bool) -> Callable[[int, int], int]:
    """Uma fonte que sorteia uma ponta de cada uma de ``ranges`` e, nas outras, com semente."""
    seeded = random.Random(13)

    def source(minimum: int, maximum: int) -> int:
        if (minimum, maximum) in ranges:
            return maximum if highest else minimum
        return seeded.randint(minimum, maximum)

    return source


def first_then_ends(
    first: tuple[int, ...], *ranges: tuple[int, int], highest: bool
) -> Callable[[int, int], int]:
    """Uma fonte que devolve ``first`` em ordem e depois funciona como :func:`at_ends`."""
    queue = list(first)
    rest = at_ends(*ranges, highest=highest)

    def source(minimum: int, maximum: int) -> int:
        return queue.pop(0) if queue else rest(minimum, maximum)

    return source


def ends(count: int, *, highest: bool) -> Callable[[int, int], int]:
    """Uma fonte cujos ``count`` primeiros sorteios são uma ponta da faixa, e depois com semente."""
    calls = [0]
    seeded = random.Random(12)

    def source(minimum: int, maximum: int) -> int:
        calls[0] += 1
        if calls[0] <= count:
            return maximum if highest else minimum
        return seeded.randint(minimum, maximum)

    return source


def cep_in_state(cep: str, uf: str) -> bool:
    prefix = int(cep_package.strip(cep)[:5])
    return any(low <= prefix <= high for low, high in CEP_RANGES[uf])


def check_person(p: Person) -> None:
    reference = D(2026, 12, 23)
    assert re.fullmatch(r"\S+ \S+ \S+", p.name)
    assert p.sex in ("F", "M")
    assert minus_years(reference, p.age + 1) < p.birth_date <= minus_years(reference, p.age)
    assert cpf_package.is_valid(p.cpf)
    assert Rg(p.rg).is_valid()
    assert Cnh(p.cnh).is_valid()
    assert TituloEleitor(p.titulo_eleitor).is_valid()
    assert p.titulo_eleitor[8:10] == TITULO_UF_CODES[p.uf]
    assert Pis(p.pis).is_valid()
    assert Cns(p.cns).is_valid()
    assert cep_package.is_valid(p.cep)
    assert cep_in_state(p.cep, p.uf)
    for number, kind in ((p.phone, "landline"), (p.mobile, "mobile")):
        found = phone_package.info(number)
        assert found is not None
        assert (found.type, found.uf) == (kind, p.uf)
    assert phone_package.strip(p.phone)[:2] == phone_package.strip(p.mobile)[:2]
    assert re.fullmatch(r"[a-z]+\.[a-z]+[1-9][0-9]@example\.(com|net|org)", p.email)


def test_constants() -> None:
    assert PERSON_PIX_TYPES == get_args(PersonPixType) == ("cpf", "email", "phone", "evp")
    assert get_args(Sex) == ("F", "M")
    assert TITULO_DRAWS == 10_000
    assert MAX_SEED == 2**53 - 1
    assert D(1970, 1, 1) == EPOCH
    assert ISO_DATE.pattern == "([0-9]{4})-([0-9]{2})-([0-9]{2})"


def test_person_documents_pass_and_agree_with_the_state() -> None:
    for seed in range(60):
        check_person(person(seed=seed, reference_date=REF))


def test_person_without_a_seed() -> None:
    people = [person(reference_date=REF) for _ in range(5)]
    for p in people:
        check_person(p)
    assert len({p.cpf for p in people}) == 5


def test_person_keeps_the_state_sex_and_ages_asked_for() -> None:
    for uf in UFS:
        p = person(seed=1, uf=uf.lower(), sex="M", min_age=30, max_age=31, reference_date=REF)
        check_person(p)
        assert (p.uf, p.sex) == (uf, "M")
        assert 30 <= p.age <= 31
    assert person(sex="F", reference_date=REF).sex == "F"


def test_person_reaches_both_ends_of_the_ages_and_of_the_birth_window() -> None:
    use_source(ends(7, highest=False))
    youngest = person(min_age=18, max_age=20, reference_date=REF)
    assert (youngest.age, youngest.birth_date, youngest.uf, youngest.sex) == (
        18,
        D(2007, 12, 24),
        "AC",
        "F",
    )
    assert youngest.name == "Maria Silva Santos"
    use_source(ends(7, highest=True))
    oldest = person(min_age=18, max_age=20, reference_date=REF)
    assert oldest.name == "Samuel Campos Pinto"
    assert (oldest.age, oldest.birth_date, oldest.uf, oldest.sex) == (
        20,
        D(2006, 12, 23),
        "TO",
        "M",
    )


def test_person_draws_two_different_surnames() -> None:
    # meio 5, último 5 → o último pula o do meio.
    use_source(picks(0, 0, 0, 5, 5))
    assert person(reference_date=REF).name == "Maria Ferreira Alves"
    use_source(picks(0, 0, 0, 5, 4))
    assert person(reference_date=REF).name == "Maria Ferreira Rodrigues"
    use_source(picks(0, 1, 0, 0, 0))
    assert person(reference_date=REF).name == "José Silva Santos"


def test_person_counts_ages_across_29_february() -> None:
    p = person(seed=3, reference_date="2024-02-29", min_age=30, max_age=30)
    assert p.age == 30
    assert D(1994, 3, 1) <= p.birth_date <= D(1994, 2, 28) or (
        D(1993, 3, 1) <= p.birth_date <= D(1994, 2, 28)
    )
    use_source(ends(7, highest=True))
    assert person(reference_date="2024-02-29", min_age=30, max_age=30).birth_date == D(1994, 2, 28)
    use_source(ends(7, highest=False))
    assert person(reference_date="2024-02-29", min_age=30, max_age=30).birth_date == D(1993, 3, 1)


def test_person_masks_when_formatted() -> None:
    p = person(seed=5, formatted=True, reference_date=REF)
    assert re.fullmatch(r"[0-9]{3}\.[0-9]{3}\.[0-9]{3}-[0-9]{2}", p.cpf)
    assert re.fullmatch(r"[0-9]{3}\.[0-9]{5}\.[0-9]{2}-[0-9]", p.pis)
    assert re.fullmatch(r"[0-9]{3} [0-9]{4} [0-9]{4} [0-9]{4}", p.cns)
    assert re.fullmatch(r"[0-9]{5}-[0-9]{3}", p.cep)
    assert re.fullmatch(r"\([0-9]{2}\) [0-9]{4}-[0-9]{4}", p.phone)
    assert re.fullmatch(r"\([0-9]{2}\) [0-9]{5}-[0-9]{4}", p.mobile)
    check_person(p)
    plain = person(seed=5, reference_date=REF)
    assert cpf_package.strip(p.cpf) == plain.cpf
    assert re.fullmatch("[0-9]{8}", plain.cep)


@pytest.mark.parametrize("pix", get_args(PersonPixType))
def test_person_builds_the_pix_key_from_the_person(pix: PersonPixType) -> None:
    p = person(seed=8, pix=pix, formatted=True, reference_date=REF)
    assert p.pix is not None
    assert p.pix.type == pix
    expected = {
        "cpf": cpf_package.strip(p.cpf),
        "email": p.email,
        "phone": f"+55{phone_package.strip(p.mobile)}",
    }
    if pix == "evp":
        assert re.fullmatch(
            "[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}", p.pix.key
        )
    else:
        assert p.pix.key == expected[pix]
    assert person(seed=8, reference_date=REF).pix is None


def test_person_to_dict() -> None:
    p = person(seed=102, pix="cpf", reference_date=REF)
    data = p.to_dict()
    assert data["birthDate"] == p.birth_date.isoformat()
    assert data["tituloEleitor"] == p.titulo_eleitor
    assert data["pix"] == {"type": "cpf", "key": p.cpf}
    assert PixKey("email", "a@example.com").to_dict() == {"type": "email", "key": "a@example.com"}


def test_takes_today_in_utc_by_default(monkeypatch: pytest.MonkeyPatch) -> None:
    # 2026-12-23 23:00 UTC já é dia 24 no leste e ainda dia 23 no oeste.
    monkeypatch.setattr(time, "time", lambda: 1_798_066_800.5)
    assert today() == D(2026, 12, 23)
    p = person(seed=100, sex="F")
    assert p == person(seed=100, sex="F", reference_date=REF)
    assert company(seed=1) == company(seed=1, reference_date=REF)
    assert vehicle(seed=1) == vehicle(seed=1, reference_date=REF)
    assert payment_card(seed=1) == payment_card(seed=1, reference_date=REF)
    monkeypatch.setattr(time, "time", lambda: 86_399.9)
    assert today() == D(1970, 1, 1)
    monkeypatch.setattr(time, "time", lambda: 86_400.0)
    assert today() == D(1970, 1, 2)


def test_rejects_an_unknown_state() -> None:
    for uf in ("XX", "ZZ", "S P", "\fSP", "S\u00a0P", "S\u00e3o", "\u017fP"):
        with pytest.raises(ValidationError) as caught:
            person(uf=uf)
        assert caught.value.document == "fake-data"
        assert caught.value.reason is ReasonCode.UNKNOWN_UF
        assert caught.value.normalized == uf.upper() if uf.isascii() else True
    with pytest.raises(ValidationError) as other:
        company(uf=cast(Any, 35))
    assert other.value.normalized == "35"
    with pytest.raises(ValidationError) as lower:
        company(uf="xx")
    assert lower.value.normalized == "XX"


def test_rejects_options_out_of_range() -> None:
    cases: list[tuple[Callable[[], object], str]] = [
        (lambda: person(sex=cast(Any, "X")), r"^fake-data: sex must be 'F' or 'M', got 'X'$"),
        (lambda: person(sex=cast(Any, "f")), r"^fake-data: sex must be 'F' or 'M', got 'f'$"),
        (lambda: person(min_age=17), r"^fake-data: ages must be integers from 18 to 100, got 17$"),
        (
            lambda: person(max_age=101),
            r"^fake-data: ages must be integers from 18 to 100, got 101$",
        ),
        (lambda: person(min_age=cast(Any, 20.0)), r"got 20\.0$"),
        (lambda: person(max_age=cast(Any, True)), r"got True$"),
        (
            lambda: person(min_age=50, max_age=40),
            r"^fake-data: min_age \(50\) is above max_age \(40\)$",
        ),
        (
            lambda: person(pix=cast(Any, "cnpj")),
            r"^fake-data: pix must be 'cpf', 'email', 'phone' or 'evp', got 'cnpj'$",
        ),
        (lambda: person(reference_date="2026-02-30"), r"^fake-data: the reference date must be"),
        (lambda: payment_card(brand=cast(Any, "diners")), r"diners"),
    ]
    for function, message in cases:
        with pytest.raises(ValueError, match=message):
            function()


def test_accepts_the_age_bounds_and_the_largest_seeds() -> None:
    assert person(seed=MAX_SEED, min_age=18, max_age=18, reference_date=REF).age == 18
    assert person(seed=-MAX_SEED, min_age=100, max_age=100, reference_date=REF).age == 100


def test_company_documents_pass_and_agree_with_the_state() -> None:
    for seed in range(40):
        e = company(seed=seed, reference_date=REF)
        words = e.trade_name.split(" ")
        assert e.legal_name.startswith(words[-1] + " ")
        assert re.search(" (Ltda|S\\.A\\.|Ltda ME|Ltda EPP)$", e.legal_name)
        assert cnpj_package.is_valid(e.cnpj)
        assert ie_package.is_valid(e.ie, e.uf)
        assert cep_in_state(e.cep, e.uf)
        found = phone_package.info(e.phone)
        assert found is not None
        assert (found.type, found.uf) == ("landline", e.uf)
        assert D(2026, 12, 23) - datetime.timedelta(days=14_600) <= e.opening_date
        assert e.opening_date <= D(2026, 12, 23) - datetime.timedelta(days=30)
        assert re.fullmatch("contato@[a-z]+-[a-z]+\\.example\\.com", e.email)


def test_company_reaches_both_ends_of_the_opening_dates() -> None:
    # Os primeiros sorteios são o estado, o sobrenome, o ramo e a terminação.
    use_source(first_then_ends((0, 0, 0, 0), (30, 14_600), highest=False))
    assert company(reference_date=REF).opening_date == D(2026, 11, 23)
    use_source(first_then_ends((26, 39, 15, 3), (30, 14_600), highest=True))
    last = company(reference_date=REF)
    assert last.opening_date == D(1987, 1, 2)
    assert (last.uf, last.legal_name, last.trade_name) == (
        "TO",
        "Campos Gráfica e Editora Ltda EPP",
        "Gráfica Campos",
    )
    assert last.email == "contato@grafica-campos.example.com"


def test_company_options() -> None:
    e = company(seed=4, uf="sp", formatted=True, alphanumeric=True, reference_date=REF)
    assert e.uf == "SP"
    assert re.fullmatch(r"[0-9A-Z]{2}\.[0-9A-Z]{3}\.[0-9A-Z]{3}/[0-9A-Z]{4}-[0-9]{2}", e.cnpj)
    assert re.search("[A-Z]", e.cnpj)
    assert re.fullmatch(r"[0-9]{5}-[0-9]{3}", e.cep)
    assert re.fullmatch(r"\([0-9]{2}\) [0-9]{4}-[0-9]{4}", e.phone)
    plain = company(seed=4, uf="SP", reference_date=REF)
    assert re.fullmatch("[0-9]{14}", plain.cnpj)
    assert company(uf="RJ").uf == "RJ"
    assert company(reference_date=REF) != company(reference_date=REF)
    assert e.to_dict()["legalName"] == e.legal_name
    assert e.to_dict()["openingDate"] == e.opening_date.isoformat()


def test_vehicle() -> None:
    for seed in range(30):
        v = vehicle(seed=seed, reference_date=REF)
        assert license_plate_package.validate(v.license_plate).meta is not None
        assert Renavam(v.renavam).is_valid()
        assert 2006 <= v.model_year <= 2027
    old = vehicle(seed=1, old_plate=True, reference_date=REF)
    meta = license_plate_package.validate(old.license_plate).meta
    assert meta is not None
    assert meta.pattern == "old"
    assert "-" in vehicle(seed=1, formatted=True, old_plate=True, reference_date=REF).license_plate
    use_source(at_ends((1980, 2001), highest=False))
    assert vehicle(reference_date="2000-06-01").model_year == 1980
    use_source(at_ends((1980, 2001), highest=True))
    assert vehicle(reference_date="2000-06-01").model_year == 2001
    use_source(None)
    assert vehicle(reference_date=REF) != vehicle(reference_date=REF)
    assert Vehicle("ABC1D23", "00000000191", 2020).to_dict() == {
        "licensePlate": "ABC1D23",
        "renavam": "00000000191",
        "modelYear": 2020,
    }


def test_payment_card() -> None:
    for brand in get_args(payment_card_package.CardBrand):
        for seed in range(10):
            c = payment_card(seed=seed, brand=brand, reference_date=REF)
            assert c.brand == brand
            result = payment_card_package.validate(c.number)
            assert result.meta is not None
            assert result.meta.brand == brand
            month, year = c.expiry.split("/")
            assert 1 <= int(month) <= 12
            assert 27 <= int(year) <= 34
    assert payment_card(seed=1, reference_date=REF).brand == "visa"
    assert " " in payment_card(seed=1, formatted=True, reference_date=REF).number
    use_source(at_ends((1, 12), (1, 8), highest=False))
    assert payment_card(reference_date="2093-05-01").expiry == "01/94"
    use_source(at_ends((1, 12), (1, 8), highest=True))
    assert payment_card(reference_date="2093-05-01").expiry == "12/01"
    assert TestPaymentCard("4111", "visa", "01/30").to_dict() == {
        "number": "4111",
        "brand": "visa",
        "expiry": "01/30",
    }
    # O pytest não coleta o registro como classe de testes, apesar do nome.
    assert TestPaymentCard.__test__ is False


def test_same_seed_same_data() -> None:
    assert person(seed=9, reference_date=REF) == person(seed=9, reference_date=REF)
    assert person(seed=9, reference_date=REF) != person(seed=10, reference_date=REF)
    assert company(seed=9, reference_date=REF) == company(seed=9, reference_date=REF)


def test_with_seed_restores_the_source_even_when_the_callback_raises() -> None:
    def fixed(_minimum: int, _maximum: int) -> int:
        return 7

    with pytest.raises(RuntimeError, match="boom"):
        with_seed(1, lambda: (_ for _ in ()).throw(RuntimeError("boom")))
    assert random_int(0, 9) != -1  # a fonte padrão volta a funcionar
    use_source(fixed)
    assert with_seed(1, lambda: random_int(0, 9)) == with_seed(1, lambda: random_int(0, 9))
    # A fonte que quem chamou definiu volta depois da chamada com semente.
    assert random_int(0, 9) == 7
    with pytest.raises(RuntimeError, match="boom"):
        with_seed(1, lambda: (_ for _ in ()).throw(RuntimeError("boom")))
    assert random_int(0, 9) == 7


def test_a_nested_seeded_call_lets_the_outer_sequence_go_on() -> None:
    def outer() -> list[int]:
        first = random_int(0, 1_000_000)
        inner = with_seed(5, lambda: random_int(0, 1_000_000))
        second = random_int(0, 1_000_000)
        again = with_seed(5, lambda: random_int(0, 1_000_000))
        third = random_int(0, 1_000_000)
        return [first, inner, second, again, third]

    plain = with_seed(1, lambda: [random_int(0, 1_000_000) for _ in range(3)])
    first, inner, second, again, third = with_seed(1, outer)
    assert [first, second, third] == plain
    assert inner == again == with_seed(5, lambda: random_int(0, 1_000_000))


def test_turns_a_seed_into_numbers() -> None:
    next_number = sequence(0)
    assert next_number() == 1144304738
    assert with_seed(0, lambda: [random_int(0, 4294967295) for _ in range(2)]) == [
        1144304738,
        1416247,
    ]
    assert with_seed(0, lambda: random_int(10, 10)) == 10
    assert with_seed(0, lambda: random_int(0, 3)) == 1  # floor(1144304738 / 2^32 * 4)


def test_checks_the_seed() -> None:
    assert check_seed(MAX_SEED) == MAX_SEED
    assert check_seed(-MAX_SEED) == -MAX_SEED
    for seed in (MAX_SEED + 1, -MAX_SEED - 1, 1.0, True, "1", None):
        with pytest.raises(
            ValueError, match=r"^fake-data: the seed must be an integer from -9007199254740991 to"
        ):
            with_seed(cast(Any, seed), lambda: None)


def test_parse_date() -> None:
    assert parse_date("2026-12-23") == D(2026, 12, 23)
    assert parse_date("1900-01-01") == D(1900, 1, 1)
    assert parse_date(D(2026, 12, 23)) == D(2026, 12, 23)
    assert type(parse_date(datetime.datetime(2026, 12, 23, 23, 59))) is D
    bad: tuple[object, ...] = (
        "1899-12-31",
        D(1899, 12, 31),
        "2026-02-30",
        "2026-1-01",
        "+2026-01-01",
        "2026-01-01\n",
        "",
        "0000-01-01",
        20261223,
        None,
    )
    for value in bad:
        with pytest.raises(
            ValueError,
            match=r"^fake-data: the reference date must be a YYYY-MM-DD date from 1900 on, got ",
        ):
            parse_date(cast(Any, value))


def test_minus_years() -> None:
    assert minus_years(D(2026, 12, 23), 1) == D(2025, 12, 23)
    assert minus_years(D(2024, 2, 29), 1) == D(2023, 2, 28)
    assert minus_years(D(2024, 2, 29), 4) == D(2020, 2, 29)
    assert minus_years(D(2024, 2, 28), 1) == D(2023, 2, 28)


def test_fold() -> None:
    assert _fold("Patrícia Gonçalves") == "patricia goncalves"
    for accented, plain in FOLD.items():
        assert _fold(accented.upper()) == plain
    assert _fold("Ñ") == "ñ"


def test_cep_for_spreads_over_every_range() -> None:
    use_source(picks(2799, 0, 0, 0))
    assert _cep_for("DF", formatted=False) == "72799000"
    use_source(picks(2800, 0, 0, 0))
    assert _cep_for("DF", formatted=False) == "73000000"
    use_source(picks(3499, 9, 9, 9))
    assert _cep_for("DF", formatted=True) == "73699-999"
    use_source(picks(0, 0, 0, 0))
    assert _cep_for("SP", formatted=False) == "01000000"
    calls: list[tuple[int, int]] = []

    def source(minimum: int, maximum: int) -> int:
        calls.append((minimum, maximum))
        return minimum

    use_source(source)
    _cep_for("GO", formatted=False)
    assert calls == [(0, 200 + 3100 - 1)] + [(0, 9)] * 3


def test_titulo_for_draws_until_the_state_code() -> None:
    for uf, code in TITULO_UF_CODES.items():
        assert _titulo_for(uf)[8:10] == code


def test_ddd_of_the_phones_belongs_to_the_state() -> None:
    p = person(seed=2, uf="GO", reference_date=REF)
    entry = ddd_info(phone_package.strip(p.phone)[:2])
    assert entry is not None
    assert entry.uf == "GO"


def test_exports() -> None:
    assert sorted(fake_data.__all__) == sorted(
        [
            "TestPaymentCard",
            "Company",
            "Person",
            "PersonPixType",
            "PixKey",
            "ReasonCode",
            "Sex",
            "ValidationError",
            "ValidationException",
            "Vehicle",
            "payment_card",
            "company",
            "person",
            "vehicle",
            "with_seed",
        ]
    )
    assert Company.__name__ == "Company"
