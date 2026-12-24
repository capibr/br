"""Testes de find, is_valid, format, search e all."""

from __future__ import annotations

import datetime
from typing import Any
from unittest import mock

import pytest

from capibr import cfop
from capibr.cfop._cfop import _fold, _in_force
from capibr.cfop._info import CfopInfo

TITLE_5102 = (
    "Venda de mercadoria adquirida ou recebida de terceiros, ou qualquer venda de mercadoria "
    "efetuada pelo MEI com exceção das saídas classificadas nos códigos 5.501, 5.502, 5.504 e "
    "5.505."
)

SPACES = ["\t", "\n", "\v", "\f", "\r", " "]


def indexed(value: object) -> str:
    """O id de um caso parametrizado, só ASCII: o valor pode ter o que não cabe num id de teste."""
    return repr(value).encode("utf-8").hex()


def codes(entries: list[CfopInfo]) -> list[str]:
    return [entry.code for entry in entries]


def _today(day: datetime.date) -> type[datetime.date]:
    """Uma classe ``date`` cujo ``today()`` é ``day``."""

    class FixedDate(datetime.date):
        @classmethod
        def today(cls) -> FixedDate:
            return cls(day.year, day.month, day.day)

    return FixedDate


def window(start: datetime.date, end: datetime.date | None) -> CfopInfo:
    return CfopInfo(
        code="5102",
        formatted="5.102",
        title="x",
        description="y",
        start_date=start,
        end_date=end,
        direction="exit",
        scope="state",
        allowed_in_nfe=True,
        communication=False,
        transport=False,
        goods_return=False,
        shipment_return=False,
        annulment=False,
        shipment=False,
        fuel=False,
        fuel_indicator=0,
        ibs_cbs_only_taxpayer=False,
    )


def test_exports() -> None:
    assert sorted(cfop.__all__) == [
        "CfopDirection",
        "CfopFuelIndicator",
        "CfopInfo",
        "CfopScope",
        "all",
        "find",
        "format",
        "is_valid",
        "search",
    ]


class TestFind:
    def test_answers_every_field(self) -> None:
        entry = cfop.find("5102")
        assert entry is not None
        assert entry.to_dict() | {"description": ""} == {
            "code": "5102",
            "formatted": "5.102",
            "title": TITLE_5102,
            "description": "",
            "startDate": "2006-01-01",
            "endDate": None,
            "direction": "exit",
            "scope": "state",
            "allowedInNfe": True,
            "communication": False,
            "transport": False,
            "goodsReturn": False,
            "shipmentReturn": False,
            "annulment": False,
            "shipment": False,
            "fuel": False,
            "fuelIndicator": 0,
            "ibsCbsOnlyTaxpayer": False,
        }
        assert entry.description.startswith("Classificam-se neste código as vendas")
        assert entry.start_date == datetime.date(2006, 1, 1)

    @pytest.mark.parametrize(
        ("code", "direction", "scope"),
        [
            ("1101", "entry", "state"),
            ("2102", "entry", "interstate"),
            ("3101", "entry", "foreign"),
            ("5101", "exit", "state"),
            ("6101", "exit", "interstate"),
            ("7101", "exit", "foreign"),
        ],
        ids=indexed,
    )
    def test_reads_direction_and_scope(self, code: str, direction: str, scope: str) -> None:
        entry = cfop.find(code)
        assert entry is not None
        assert (entry.direction, entry.scope) == (direction, scope)

    def test_takes_a_dot_and_ascii_whitespace_around(self) -> None:
        assert getattr(cfop.find("5.102"), "code", None) == "5102"
        assert getattr(cfop.find("7.949"), "code", None) == "7949"
        for space in SPACES:
            assert getattr(cfop.find(f"{space}6.108{space}"), "code", None) == "6108"
        assert getattr(cfop.find("  \t5102\r\n "), "code", None) == "5102"

    def test_takes_an_int(self) -> None:
        assert getattr(cfop.find(5102), "code", None) == "5102"
        assert cfop.find(-5102) is None
        assert cfop.find(0) is None

    @pytest.mark.parametrize(
        "value",
        [
            "",
            " ",
            "4102",
            "8102",
            "0102",
            "9102",
            "510",
            "51022",
            "5.1023",
            "5..102",
            "5,102",
            "5 102",
            "5-102",
            ".5102",
            "5102.",
            "x5102",
            "5102x",
            "+5102",
            "5102\n.",
            "\u00a05102",
            "5102\u00a0",
            "\u0085" + "5102",
            "\uff15\uff11\uff10\uff12",
            "٥١٠٢",
        ],
        ids=indexed,
    )
    def test_rejects_a_value_without_the_shape(self, value: str) -> None:
        assert cfop.find(value) is None

    def test_rejects_a_code_out_of_the_table(self) -> None:
        assert cfop.find("5100") is None
        assert cfop.find(1000) is None

    @pytest.mark.parametrize("value", [None, True, False, 5102.0, b"5102", ["5102"]], ids=indexed)
    def test_rejects_other_types(self, value: Any) -> None:
        assert cfop.find(value) is None


class TestInForce:
    def test_holds_from_start_to_end_both_included(self) -> None:
        entry = window(datetime.date(2020, 2, 1), datetime.date(2020, 12, 31))
        assert not _in_force(entry, datetime.date(2020, 1, 31))
        assert _in_force(entry, datetime.date(2020, 2, 1))
        assert _in_force(entry, datetime.date(2020, 12, 31))
        assert not _in_force(entry, datetime.date(2021, 1, 1))

    def test_holds_from_start_on_without_end(self) -> None:
        entry = window(datetime.date(2020, 2, 1), None)
        assert not _in_force(entry, datetime.date(2020, 1, 31))
        assert _in_force(entry, datetime.date(2020, 2, 1))
        assert _in_force(entry, datetime.date(9999, 12, 31))


class TestIsValid:
    def test_checks_the_table_and_the_window(self) -> None:
        assert cfop.is_valid("5102", "2026-12-24")
        assert cfop.is_valid("5.102", "2006-01-01")
        assert not cfop.is_valid("5102", "2005-12-31")
        assert not cfop.is_valid("5452", "2019-11-30")
        assert cfop.is_valid("5452", "2019-12-01")
        assert not cfop.is_valid("5100", "2026-12-24")

    def test_takes_a_date_and_a_datetime(self) -> None:
        assert not cfop.is_valid("5452", datetime.date(2019, 11, 30))
        assert cfop.is_valid("5452", datetime.date(2019, 12, 1))
        late = datetime.datetime(2019, 11, 30, 23, 59, tzinfo=datetime.timezone.utc)
        assert not cfop.is_valid("5452", late)
        assert cfop.is_valid(5452, datetime.datetime(2019, 12, 1, 0, 0))
        assert not cfop.is_valid("5102", datetime.date(1, 1, 1))

    def test_uses_today_when_the_date_is_left_out(self) -> None:
        assert cfop.is_valid("5102")
        assert not cfop.is_valid("5100")
        with mock.patch("datetime.date", _today(datetime.date(2019, 11, 30))):
            assert not cfop.is_valid("5452")
            assert not cfop.is_valid("5452", None)
        with mock.patch("datetime.date", _today(datetime.date(2019, 12, 1))):
            assert cfop.is_valid("5452")

    @pytest.mark.parametrize(
        "day",
        [
            "0001-01-01",
            "9999-12-31",
            "0909-09-09",
            "2000-10-20",
            "2024-02-29",
            "2000-02-29",
            "2026-01-31",
            "2026-04-30",
        ],
        ids=indexed,
    )
    def test_takes_every_calendar_date(self, day: str) -> None:
        assert cfop.is_valid("5102", day) is (day >= "2006-01-01")

    @pytest.mark.parametrize(
        "day",
        [
            "2026-02-29",
            "2023-02-29",
            "1900-02-29",
            "2024-02-30",
            "2026-04-31",
            "2026-01-32",
            "2026-13-01",
            "2026-00-10",
            "2026-01-00",
            "0000-01-01",
        ],
        ids=indexed,
    )
    def test_rejects_a_day_out_of_the_calendar(self, day: str) -> None:
        with pytest.raises(ValueError, match=rf"^{day} is not a calendar date\.$"):
            cfop.is_valid("5100", day)

    @pytest.mark.parametrize(
        "day",
        [
            "",
            "24/12/2026",
            "2026-12-24 ",
            " 2026-12-24",
            "x2026-12-24",
            "2026-12-24x",
            "2026-1-05",
            "2026-01-5",
            "026-01-01",
            "20261-01-01",
            "2026-001-01",
            "2026-01-001",
            "2026/01/01",
            "20260101",
            "\uff12\uff10\uff12\uff16-12-24",
            "2026-12-24\n",
        ],
        ids=indexed,
    )
    def test_rejects_a_string_that_is_not_yyyy_mm_dd(self, day: str) -> None:
        with pytest.raises(ValueError, match=r"^Expected a date as yyyy-mm-dd, got ") as error:
            cfop.is_valid("5102", day)
        assert str(error.value) == f'Expected a date as yyyy-mm-dd, got "{day}".'

    @pytest.mark.parametrize("value", [20261224, ["2026-12-24"], b"2026-12-24"], ids=indexed)
    def test_rejects_other_types(self, value: Any) -> None:
        with pytest.raises(
            TypeError, match=r"^Expected a yyyy-mm-dd string or a datetime\.date\.$"
        ):
            cfop.is_valid("5102", value)


class TestFormat:
    def test_puts_a_dot_after_the_first_digit(self) -> None:
        assert cfop.format("5102") == "5.102"
        assert cfop.format(5102) == "5.102"
        assert cfop.format("5.102") == "5.102"
        assert cfop.format(" 7949\n") == "7.949"

    def test_goes_by_the_shape_only(self) -> None:
        assert cfop.format("5100") == "5.100"
        assert cfop.format("4102") is None
        assert cfop.format("51023") is None
        assert cfop.format("") is None


class TestFold:
    def test_maps_every_accented_letter(self) -> None:
        assert _fold("ÁÀÂÃÄáàâãäÉÈÊËéèêëÍÌÎÏíìîïÓÒÔÕÖóòôõöÚÙÛÜúùûüÇçÑñ") == (
            "aaaaaaaaaaeeeeeeeeiiiiiiiioooooooooouuuuuuuuccnn"
        )

    def test_lowercases_ascii_letters_only(self) -> None:
        assert _fold("@AZ[`az{") == "@az[`az{"
        assert _fold("ΩÅŒ") == "ΩÅŒ"

    def test_drops_combining_marks(self) -> None:
        assert _fold("E\u0301\u0300a\u036fb") == "eab"
        assert _fold("\u02ff\u0370") == "\u02ff\u0370"

    def test_keeps_anything_else(self) -> None:
        assert _fold("") == ""
        assert _fold("5.102 “x” ß\u00a0ñ") == "5.102 “x” ß\u00a0n"


class TestSearch:
    def test_keeps_entries_holding_every_term(self) -> None:
        assert codes(cfop.search("combustiveis armazenagem")) == [
            "1663",
            "1664",
            "2663",
            "2664",
            "5663",
            "5664",
            "5665",
            "5666",
            "6663",
            "6664",
            "6665",
            "6666",
        ]

    def test_ignores_accents_case_and_whitespace(self) -> None:
        expected = ["1206", "2206", "3206", "5206", "6206", "7206"]
        assert codes(cfop.search("anulacao transporte")) == expected
        for space in SPACES:
            text = f"{space}ANULAÇÃO{space}{space}Transporte{space}"
            assert codes(cfop.search(text)) == expected
        assert codes(cfop.search("ANULAC\u0327A\u0303O transporte")) == expected

    def test_reads_title_and_description_apart(self) -> None:
        assert len(cfop.search("Classificam-se")) > 500
        assert "1408" in codes(cfop.search("industrializacao"))
        assert cfop.search("5.505.classificam-se") == []

    def test_gives_nothing_without_terms_or_match(self) -> None:
        assert cfop.search("") == []
        assert cfop.search(" \t\n") == []
        assert cfop.search("xyzzy") == []
        assert cfop.search("5102") == []


class TestAll:
    def test_lists_every_entry_in_order(self) -> None:
        entries = cfop.all()
        assert len(entries) == 619
        assert entries[0].code == "1101"
        assert entries[-1].code == "7949"
        assert codes(entries) == sorted(codes(entries))

    def test_gives_a_new_list(self) -> None:
        entries = cfop.all()
        entries.clear()
        assert len(cfop.all()) == 619


class TestCfopInfo:
    def test_to_dict_gives_the_typescript_keys(self) -> None:
        entry = window(datetime.date(2020, 2, 1), datetime.date(2020, 12, 31))
        assert entry.to_dict() == {
            "code": "5102",
            "formatted": "5.102",
            "title": "x",
            "description": "y",
            "startDate": "2020-02-01",
            "endDate": "2020-12-31",
            "direction": "exit",
            "scope": "state",
            "allowedInNfe": True,
            "communication": False,
            "transport": False,
            "goodsReturn": False,
            "shipmentReturn": False,
            "annulment": False,
            "shipment": False,
            "fuel": False,
            "fuelIndicator": 0,
            "ibsCbsOnlyTaxpayer": False,
        }
