from __future__ import annotations

import dataclasses
from datetime import date
from decimal import Decimal

import pytest

from capibr import banks
from capibr.banks import Bank

BANCO_DO_BRASIL = Bank(
    ispb="00000000",
    short_name="BCO DO BRASIL S.A.",
    code="001",
    compe=True,
    main_access="RSFN",
    full_name="Banco do Brasil S.A.",
    start_date=date(2002, 4, 22),
)

SEPARATORS = ["\t", "\n", "\v", "\f", "\r", " "]


def test_exports_the_three_functions_and_the_value_object() -> None:
    assert sorted(banks.__all__) == ["Bank", "all", "find_by_code", "find_by_ispb"]


class TestFindByCode:
    def test_answers_every_field_of_the_participant(self) -> None:
        assert banks.find_by_code("001") == BANCO_DO_BRASIL
        itau = banks.find_by_code("341")
        assert itau is not None
        assert itau.short_name == "ITAÚ UNIBANCO S.A."

    def test_takes_an_int_and_pads_it_with_zeros(self) -> None:
        assert banks.find_by_code(1) == BANCO_DO_BRASIL
        assert banks.find_by_code("1") == BANCO_DO_BRASIL
        assert banks.find_by_code("01") == BANCO_DO_BRASIL
        santander = banks.find_by_code(33)
        assert santander is not None
        assert santander.ispb == "90400888"
        assert banks.find_by_code(-1) is None
        assert banks.find_by_code(1000) is None

    @pytest.mark.parametrize("sep", SEPARATORS)
    def test_drops_ascii_whitespace_anywhere(self, sep: str) -> None:
        assert banks.find_by_code(f"{sep}0{sep}0{sep}1{sep}") == BANCO_DO_BRASIL

    @pytest.mark.parametrize(
        "value",
        [
            "",
            " ",
            "0001",
            "0011",
            "x001",
            "1234",
            "a01",
            "01a",
            "1-1",
            "+1",
            "1.0",
            "\u00a0001",
            "\x85001",
            "001\u2003",
            "001\x00",
            "\uff13\uff14\uff11",
            "\u0663\u0664\u0661",
        ],
    )
    def test_rejects_a_value_that_is_not_one_to_three_ascii_digits(self, value: str) -> None:
        assert banks.find_by_code(value) is None

    @pytest.mark.parametrize("value", ["0", "000", "n/a", "None", 0])
    def test_never_finds_a_participant_without_a_code(self, value: str | int) -> None:
        assert banks.find_by_code(value) is None

    def test_answers_none_for_a_code_no_participant_has(self) -> None:
        assert banks.find_by_code("999") is None
        assert banks.find_by_code(2) is None

    @pytest.mark.parametrize("value", [None, True, 1.0, Decimal(1), ["001"], b"001"])
    def test_rejects_a_value_that_is_neither_str_nor_int(self, value: object) -> None:
        assert banks.find_by_code(value) is None  # type: ignore[arg-type]


class TestFindByIspb:
    def test_answers_every_field_of_the_participant(self) -> None:
        assert banks.find_by_ispb("00000000") == BANCO_DO_BRASIL
        itau = banks.find_by_ispb("60701190")
        assert itau is not None
        assert itau.code == "341"

    def test_finds_a_participant_without_a_code(self) -> None:
        assert banks.find_by_ispb("00038121") == Bank(
            ispb="00038121",
            short_name="Selic",
            code=None,
            compe=False,
            main_access="RSFN",
            full_name="Banco Central do Brasil - Selic",
            start_date=date(2002, 4, 22),
        )

    def test_takes_an_int_and_pads_it_with_zeros(self) -> None:
        assert banks.find_by_ispb(0) == BANCO_DO_BRASIL
        assert banks.find_by_ispb("0") == BANCO_DO_BRASIL
        brb = banks.find_by_ispb(208)
        assert brb is not None
        assert brb.code == "070"
        assert banks.find_by_ispb(123456789) is None

    @pytest.mark.parametrize("sep", SEPARATORS)
    def test_drops_ascii_whitespace_anywhere(self, sep: str) -> None:
        itau = banks.find_by_ispb(f"{sep}6070{sep}1190{sep}")
        assert itau is not None
        assert itau.code == "341"

    @pytest.mark.parametrize(
        "value",
        [
            "",
            "123456789",
            "000000000",
            "000000001",
            "x00000000",
            "6070119a",
            "a6070119",
            "60.701.190",
            "\u00a060701190",
            "None",
        ],
    )
    def test_rejects_a_value_that_is_not_one_to_eight_ascii_digits(self, value: str) -> None:
        assert banks.find_by_ispb(value) is None

    def test_answers_none_for_an_ispb_no_participant_has(self) -> None:
        assert banks.find_by_ispb("99999999") is None
        assert banks.find_by_ispb(1) is None

    @pytest.mark.parametrize("value", [None, False, 0.0, Decimal(0), ["00000000"]])
    def test_rejects_a_value_that_is_neither_str_nor_int(self, value: object) -> None:
        assert banks.find_by_ispb(value) is None  # type: ignore[arg-type]


class TestAll:
    def test_lists_every_participant_in_ascending_ispb_order(self) -> None:
        entries = banks.all()
        ispbs = [bank.ispb for bank in entries]
        assert len(entries) == 473
        assert entries[0] == BANCO_DO_BRASIL
        assert ispbs == sorted(set(ispbs))
        assert [bank.short_name for bank in entries if bank.code is None] == [
            "Selic",
            "Bacen",
            "CIP SA Siloc",
            "CIP SA Sitraf",
            "CERC S.A.",
            "Balcão B3",
            "CIP SA C3",
            "CSDBR",
            "Câmara B3",
            "Câmbio B3",
        ]

    def test_gives_a_new_list_each_time(self) -> None:
        entries = banks.all()
        entries.clear()
        assert len(banks.all()) == 473


class TestBank:
    def test_is_frozen(self) -> None:
        with pytest.raises(dataclasses.FrozenInstanceError):
            BANCO_DO_BRASIL.code = "999"  # type: ignore[misc]

    def test_to_dict_gives_the_typescript_keys(self) -> None:
        assert BANCO_DO_BRASIL.to_dict() == {
            "ispb": "00000000",
            "shortName": "BCO DO BRASIL S.A.",
            "code": "001",
            "compe": True,
            "mainAccess": "RSFN",
            "fullName": "Banco do Brasil S.A.",
            "startDate": "2002-04-22",
        }
