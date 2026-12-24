from __future__ import annotations

import datetime

import pytest

from capibr import ncm
from capibr.ncm import NcmInfo, NcmItem

TRIMMED = [" ", "\t", "\n", "\r", "\0", "\v"]


def codes(found: list[NcmInfo]) -> list[str]:
    return [info.code for info in found]


def test_exports_the_functions_and_the_value_objects() -> None:
    assert sorted(ncm.__all__) == [
        "NcmInfo",
        "NcmItem",
        "chapter",
        "find",
        "format",
        "is_valid",
        "is_valid_on",
        "search",
    ]


@pytest.mark.parametrize("edge", TRIMMED, ids=["space", "tab", "lf", "cr", "nul", "vt"])
def test_takes_off_the_characters_of_php_trim_at_either_end(edge: str) -> None:
    assert ncm.is_valid(f"{edge}01012100")
    assert ncm.is_valid(f"0101.21.00{edge}")
    assert ncm.is_valid(f"{edge}{edge}0101.21.00{edge}{edge}")
    assert not ncm.is_valid(f"0101{edge}2100")


@pytest.mark.parametrize(
    "edge",
    ["\f", "\u00a0", "\u2003", "\ufeff", "\x1c", "\x85", "-", ".", "x"],
    ids=["ff", "nbsp", "em-space", "bom", "fs", "nel", "dash", "dot", "letter"],
)
def test_keeps_other_characters_at_the_ends(edge: str) -> None:
    assert not ncm.is_valid(f"{edge}01012100")
    assert not ncm.is_valid(f"01012100{edge}")


def test_takes_digits_only_or_the_dotted_mask_of_the_table() -> None:
    assert ncm.format("01") == "01"
    assert ncm.format("0101") == "0101"
    assert ncm.format("01012") == "0101.2"
    assert ncm.format("0101.2") == "0101.2"
    assert ncm.format("010121") == "0101.21"
    assert ncm.format("0101.21") == "0101.21"
    assert ncm.format("0101211") == "0101.21.1"
    assert ncm.format("0101.21.1") == "0101.21.1"
    assert ncm.format("01012100") == "0101.21.00"
    assert ncm.format("0101.21.00") == "0101.21.00"
    for bad in ["0", "010", "010121000", "0101.", "01.01", "0101.21.", "01012.100", "0.101"]:
        assert ncm.format(bad) is None, bad
    assert ncm.format("٠١٠١٢١٠٠") is None
    assert ncm.format("\uff10\uff11\uff10\uff11\uff12\uff11\uff10\uff10") is None
    assert ncm.format("01012100\n0") is None


@pytest.mark.parametrize(
    "value", [None, 1012100, ["01012100"], b"01012100"], ids=["none", "int", "list", "bytes"]
)
def test_answers_no_for_a_value_that_is_not_a_string(value: object) -> None:
    assert ncm.is_valid(value) is False  # type: ignore[arg-type]
    assert ncm.find(value) is None  # type: ignore[arg-type]
    assert ncm.format(value) is None  # type: ignore[arg-type]
    assert ncm.chapter(value) is None  # type: ignore[arg-type]
    assert ncm.is_valid_on(value, "2024-01-01") is False  # type: ignore[arg-type]


def test_is_valid_accepts_an_8_digit_code_of_the_table_only() -> None:
    assert ncm.is_valid("01012100") is True
    assert ncm.is_valid("97069000") is True
    assert ncm.is_valid("01012101") is False
    assert ncm.is_valid("02071200") is False
    for level in ["01", "0101", "01012", "010229", "0102291"]:
        assert ncm.find(level) is not None, level
        assert ncm.is_valid(level) is False, level


def test_find_answers_the_item_with_its_start_date_and_the_items_above_it() -> None:
    found = ncm.find("0207.12.10")
    assert found is not None
    assert found.code == "02071210"
    assert found.formatted == "0207.12.10"
    assert found.description == "Com miudezas"
    assert found.start_date == datetime.date(2023, 4, 1)
    assert [item.code for item in found.hierarchy] == ["02", "0207", "02071", "020712"]
    assert found.hierarchy[2] == NcmItem("02071", "0207.1", "De aves da espécie Gallus domesticus:")
    assert found.hierarchy[3].to_dict() == {
        "code": "020712",
        "formatted": "0207.12",
        "description": "Não cortadas em pedaços, congeladas",
    }
    chapter = ncm.find("01")
    assert chapter is not None
    assert chapter.to_dict() == {
        "code": "01",
        "formatted": "01",
        "description": "Animais vivos.",
        "startDate": "2022-04-01",
        "hierarchy": [],
    }


def test_chapter_answers_the_chapter_of_a_well_formed_code() -> None:
    assert ncm.chapter("0101.21.99") == NcmItem("01", "01", "Animais vivos.")
    found = ncm.chapter("97")
    assert found is not None
    assert found.code == "97"
    assert ncm.chapter("7701.00.00") is None
    assert ncm.chapter("9999") is None
    assert ncm.chapter("0") is None
    assert ncm.chapter("") is None


def test_search_matches_every_word_in_code_order() -> None:
    assert codes(ncm.search("cavalos")) == ["01012100", "01012900", "01013000", "01019000"]
    assert codes(ncm.search("cavalos raca pura")) == ["01012100"]
    assert codes(ncm.search("cavalos", 2)) == ["01012100", "01012900"]
    assert ncm.search("cavalos", limit=1) == [ncm.find("01012100")]


@pytest.mark.parametrize(
    "space",
    ["\t", "\n", "\v", "\f", "\r", " ", "  "],
    ids=["tab", "lf", "vt", "ff", "cr", "space", "two-spaces"],
)
def test_search_splits_words_on_each_ascii_whitespace_character(space: str) -> None:
    assert codes(ncm.search(f"cavalos{space}pura")) == ["01012100"]


def test_search_ignores_case_and_accents() -> None:
    coffee = codes(ncm.search("cafe torrado", 50))
    assert len(coffee) == 12
    assert codes(ncm.search("CAFÉ TORRADO", 50)) == coffee
    assert codes(ncm.search("cafe\u0301 torrado", 50)) == coffee
    assert ncm.search("cavalos\u00a0pura") == []


def test_search_leaves_the_chapter_out() -> None:
    assert ncm.search("floricultura") == []


def test_search_returns_20_codes_by_default_and_stops_at_the_limit() -> None:
    assert len(ncm.search("outros")) == 20
    assert len(ncm.search("outros", 21)) == 21
    assert len(ncm.search("reprodutores raca pura", 50)) == 9
    assert len(ncm.search("reprodutores raca pura", 9)) == 9


@pytest.mark.parametrize(
    "text",
    ["", " ", " \t\n", "\u0301", "zzzz", "cavalos zzzz"],
    ids=["empty", "space", "spaces", "mark", "no-match", "one-missing"],
)
def test_search_answers_nothing_for_a_text_with_no_words_or_no_match(text: str) -> None:
    assert ncm.search(text) == []


def test_search_answers_nothing_for_a_value_that_is_not_a_string() -> None:
    assert ncm.search(None) == []  # type: ignore[arg-type]
    assert ncm.search(42) == []  # type: ignore[arg-type]


@pytest.mark.parametrize(
    "limit", [0, -1, 1.5, "20", None], ids=["zero", "negative", "float", "str", "none"]
)
def test_search_rejects_a_limit_that_is_not_a_positive_integer(limit: object) -> None:
    with pytest.raises(ValueError, match=rf"^The limit must be a positive integer, got {limit}\.$"):
        ncm.search("cavalos", limit)  # type: ignore[arg-type]


def test_is_valid_on_reads_the_current_table_from_the_start_date() -> None:
    assert ncm.is_valid_on("02071210", "2023-03-31") is False
    assert ncm.is_valid_on("02071210", "2023-04-01") is True
    assert ncm.is_valid_on("01012100", "2022-04-01") is True
    assert ncm.is_valid_on("01012100", "9999-12-31") is True


def test_is_valid_on_reads_the_ended_periods_both_ends_included() -> None:
    assert ncm.is_valid_on("02071200", "2022-04-01") is True
    assert ncm.is_valid_on("02071200", "2023-03-31") is True
    assert ncm.is_valid_on("02071200", "2023-04-01") is False
    assert ncm.is_valid_on("0207.12.00", "2022-12-31") is True


def test_is_valid_on_answers_false_for_a_code_that_is_not_an_8_digit_code() -> None:
    for code in ["0101", "01", "0101.21", ""]:
        assert ncm.is_valid_on(code, "2024-01-01") is False, code


def test_is_valid_on_takes_a_date_or_a_datetime_with_its_own_day() -> None:
    tz = datetime.timezone(datetime.timedelta(hours=-3))
    assert ncm.is_valid_on("02071210", datetime.date(2023, 4, 1)) is True
    assert ncm.is_valid_on("02071210", datetime.datetime(2023, 3, 31, 23, 59, tzinfo=tz)) is False
    assert ncm.is_valid_on("02071200", datetime.datetime(2023, 3, 31, 23, 59, tzinfo=tz)) is True
    assert ncm.is_valid_on("02071210", datetime.datetime(2023, 4, 1, tzinfo=tz)) is True


def test_is_valid_on_rejects_a_date_before_2022_04_01() -> None:
    with pytest.raises(ValueError, match=r"^The history starts on 2022-04-01, got 2022-03-31\.$"):
        ncm.is_valid_on("01012100", "2022-03-31")
    with pytest.raises(ValueError, match=r"^The history starts on 2022-04-01, got 0999-01-01\.$"):
        ncm.is_valid_on("01012100", datetime.date(999, 1, 1))


def test_is_valid_on_rejects_a_string_that_is_not_a_calendar_date() -> None:
    with pytest.raises(ValueError, match=r"^Expected a date as yyyy-mm-dd, got '2024-1-01'\.$"):
        ncm.is_valid_on("01012100", "2024-1-01")
    with pytest.raises(ValueError, match=r"^Expected a date as yyyy-mm-dd, got '٢٠٢٤-01-01'\.$"):
        ncm.is_valid_on("01012100", "٢٠٢٤-01-01")
    for text in ["2023-02-29", "2024-04-31", "2024-13-01", "2024-00-10", "2024-01-00"]:
        with pytest.raises(ValueError, match=rf"^{text} is not a calendar date\.$"):
            ncm.is_valid_on("01012100", text)
    for text in ["2024-02-29", "2024-04-30", "2024-12-31", "2024-01-01"]:
        assert ncm.is_valid_on("01012100", text) is True, text


@pytest.mark.parametrize("value", [None, 20240101, ["2024-01-01"]], ids=["none", "int", "list"])
def test_is_valid_on_rejects_a_value_of_another_type(value: object) -> None:
    with pytest.raises(TypeError, match=r"^Expected a yyyy-mm-dd string or a datetime\.date\.$"):
        ncm.is_valid_on("01012100", value)  # type: ignore[arg-type]


def test_is_valid_on_checks_the_date_before_the_code() -> None:
    with pytest.raises(ValueError, match="history starts"):
        ncm.is_valid_on("abc", "2021-01-01")
