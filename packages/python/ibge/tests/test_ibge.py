from __future__ import annotations

import dataclasses

import pytest

from capibr import ibge
from capibr.ibge import Municipality, StateInfo

CUIABA = Municipality(5103403, "Cuiabá", "MT", 5101, "Cuiabá", 510001, "Cuiabá")


def rule_digit(first_six: str) -> int:
    """O dígito verificador pela regra do IBGE, escrito de novo aqui para conferir a tabela."""
    total = 0
    for index, digit in enumerate(first_six):
        product = int(digit) * (1 if index % 2 == 0 else 2)
        total += product // 10 + product % 10
    return (10 - total % 10) % 10


def codes(found: list[Municipality]) -> list[int]:
    return [m.code for m in found]


def test_exports_the_functions_and_records() -> None:
    assert sorted(ibge.__all__) == [
        "Municipality",
        "Region",
        "StateInfo",
        "find_municipality",
        "find_state",
        "is_valid_municipality_code",
        "municipalities",
        "search_municipalities",
        "states",
    ]


def test_lists_the_27_states_in_code_order_with_their_region() -> None:
    states = ibge.states()
    assert len(states) == 27
    assert states[0] == StateInfo(11, "RO", "Rondônia", "Norte")
    assert states[-1] == StateInfo(53, "DF", "Distrito Federal", "Centro-Oeste")
    regions = ("Norte", "Nordeste", "Sudeste", "Sul", "Centro-Oeste")
    for state in states:
        assert regions.index(state.region) + 1 == state.code // 10
    assert [s.code for s in states] == sorted(s.code for s in states)


def test_finds_a_state_by_code_or_abbreviation() -> None:
    mt = StateInfo(51, "MT", "Mato Grosso", "Centro-Oeste")
    for value in ("MT", 51, "51", "  51  ", "\0\x0b51\t\r\n ", "  mt  ", "mT"):
        assert ibge.find_state(value) == mt, repr(value)


@pytest.mark.parametrize("value", ["5 1", "051", "51 1", "MTT", "M", "1", "", "X51", "51X"])
def test_rejects_what_names_no_state(value: str) -> None:
    assert ibge.find_state(value) is None


def test_rejects_a_value_that_is_neither_text_nor_integer() -> None:
    assert ibge.find_state(None) is None  # type: ignore[arg-type]
    assert ibge.find_state(51.0) is None  # type: ignore[arg-type]
    assert ibge.find_state(True) is None
    assert ibge.find_municipality(None) is None  # type: ignore[arg-type]
    assert ibge.find_municipality(5103403.0) is None  # type: ignore[arg-type]
    assert not ibge.is_valid_municipality_code(None)  # type: ignore[arg-type]


def test_state_to_dict_gives_the_typescript_keys() -> None:
    state = ibge.find_state("DF")
    assert state is not None
    assert state.to_dict() == {
        "code": 53,
        "uf": "DF",
        "name": "Distrito Federal",
        "region": "Centro-Oeste",
    }


def test_finds_a_municipality_by_its_seven_digit_code() -> None:
    for value in ("5103403", 5103403, "  5103403  ", "\0\x0b5103403\t\r\n "):
        assert ibge.find_municipality(value) == CUIABA, repr(value)
    alta = ibge.find_municipality(1100015)
    assert alta is not None
    assert alta.name == "Alta Floresta D'Oeste"
    brasilia = ibge.find_municipality(5300108)
    assert brasilia is not None
    assert brasilia.to_dict() == {
        "code": 5300108,
        "name": "Brasília",
        "uf": "DF",
        "intermediateRegionCode": 5301,
        "intermediateRegionName": "Distrito Federal",
        "immediateRegionCode": 530001,
        "immediateRegionName": "Distrito Federal",
    }


@pytest.mark.parametrize(
    "value",
    ["5103404", "510340", "51034030", "5103 403", "5103403x", "X5103403", "", "5103403\n0"],
)
def test_rejects_what_is_not_a_code_in_the_table(value: str) -> None:
    assert ibge.find_municipality(value) is None


def test_records_are_frozen() -> None:
    with pytest.raises(dataclasses.FrozenInstanceError):
        CUIABA.name = "x"  # type: ignore[misc]


def test_resolves_every_municipality_to_its_state_and_regions() -> None:
    found = ibge.municipalities()
    ufs = {state.code: state.uf for state in ibge.states()}
    assert len(found) == 5571
    assert found[0].code == 1100015
    assert found[-1].code == 5300108
    previous = 0
    for m in found:
        assert m.code > previous
        previous = m.code
        assert m.uf == ufs[m.code // 100000]
        assert m.intermediate_region_code // 100 == m.code // 100000
        assert m.immediate_region_code // 10000 == m.code // 100000
        assert m.intermediate_region_name
        assert m.immediate_region_name
        assert ibge.find_municipality(m.code) == m


def test_splits_the_municipalities_among_the_states() -> None:
    assert sum(len(ibge.municipalities(s.uf)) for s in ibge.states()) == 5571
    assert [m.name for m in ibge.municipalities("DF")] == ["Brasília"]
    assert len(ibge.municipalities("MT")) == 142
    assert len(ibge.municipalities("SP")) == 645
    assert len(ibge.municipalities("MG")) == 853


def test_follows_the_check_digit_rule_but_for_nine_codes() -> None:
    exceptions = [
        m.code for m in ibge.municipalities() if rule_digit(str(m.code)[:6]) != int(str(m.code)[6])
    ]
    assert exceptions == [
        2201919,
        2201988,
        2202251,
        2611533,
        3117836,
        3152131,
        4305871,
        5203939,
        5203962,
    ]


def test_accepts_among_the_ten_last_digits_the_table_one_and_the_rule_one() -> None:
    known = {m.code for m in ibge.municipalities()}
    for m in ibge.municipalities():
        prefix = str(m.code)[:6]
        for digit in range(10):
            code = f"{prefix}{digit}"
            expected = int(code) in known or digit == rule_digit(prefix)
            assert ibge.is_valid_municipality_code(code) is expected, code


@pytest.mark.parametrize(
    "uf", ["00", "10", "18", "20", "30", "34", "36", "40", "44", "49", "54", "99"]
)
def test_needs_the_code_of_a_state_in_the_first_two_digits(uf: str) -> None:
    prefix = f"{uf}0000"
    assert not ibge.is_valid_municipality_code(f"{prefix}{rule_digit(prefix)}")


def test_reads_only_seven_ascii_digits_trimmed_as_trim_trims() -> None:
    assert ibge.is_valid_municipality_code(f"510000{rule_digit('510000')}")
    assert ibge.is_valid_municipality_code("  5103403  ")
    for value in (
        "51034039",
        "95103403",
        "5103403x",
        "x5103403",
        "51 03403",
        "5103403\n9",
        "X5103403",
    ):
        assert not ibge.is_valid_municipality_code(value), repr(value)


def test_municipalities_lists_every_one_without_a_state_or_with_none() -> None:
    assert len(ibge.municipalities()) == 5571
    assert len(ibge.municipalities(None)) == 5571


def test_municipalities_takes_the_state_by_code_or_abbreviation() -> None:
    assert ibge.municipalities(51) == ibge.municipalities("MT")
    assert ibge.municipalities(" 51 ") == ibge.municipalities("mt")
    assert ibge.municipalities("XX") == []
    assert ibge.municipalities(10) == []


def test_search_puts_exact_names_first_then_prefixes_then_the_rest() -> None:
    assert [m.name for m in ibge.search_municipalities("São Paulo")] == [
        "São Paulo",
        "São Paulo de Olivença",
        "São Paulo do Potengi",
        "São Paulo das Missões",
    ]


@pytest.mark.parametrize(
    "query", ["Cuiabá", "cuiaba", "CUIABA", "  cuiabá!  ", "Cuiaba\u0301", "-cuiaba-"]
)
def test_search_ignores_accents_case_and_punctuation(query: str) -> None:
    assert codes(ibge.search_municipalities(query)) == [5103403]


def test_search_joins_separators() -> None:
    assert codes(ibge.search_municipalities("alta floresta d'oeste")) == [1100015]
    assert codes(ibge.search_municipalities("alta  floresta  d oeste")) == [1100015]


@pytest.mark.parametrize("query", ["", " ", "!!!", "'", "\u0301", "\u00d7", "\uff43\uff55"])
def test_search_gives_nothing_for_a_query_without_letters_or_digits(query: str) -> None:
    assert ibge.search_municipalities(query) == []


def test_search_gives_nothing_for_a_name_that_is_not_text() -> None:
    assert ibge.search_municipalities(None) == []  # type: ignore[arg-type]


def test_search_keeps_an_unknown_letter_as_a_separator() -> None:
    assert codes(ibge.search_municipalities("cuiab\u00e6")) == codes(
        ibge.search_municipalities("cuiab")
    )


def test_search_filters_by_state() -> None:
    assert codes(ibge.search_municipalities("bom jesus", "PI")) == [2201903]
    assert ibge.search_municipalities("bom jesus", 22) == ibge.search_municipalities(
        "bom jesus", "PI"
    )
    assert ibge.search_municipalities("bom jesus", None) == ibge.search_municipalities("bom jesus")
    assert ibge.search_municipalities("bom jesus", "XX") == []
    assert ibge.search_municipalities("", "XX") == []
