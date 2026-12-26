from __future__ import annotations

from capibr.ncm import _data


def test_reads_every_row_in_code_order_with_the_start_date_or_2022_04_01() -> None:
    codes = list(_data.ROWS)
    assert _data.HISTORY_START == "2022-04-01"
    assert _data.ROWS["01"] == ("Animais vivos.", "2022-04-01")
    assert codes[0] == "01"
    assert codes[-1] == "97069000"
    assert codes == sorted(codes)
    assert _data.ROWS["02071210"] == ("Com miudezas", "2023-04-01")
    assert _data.ROWS["38249983"][1] == "2026-11-01"


def test_reads_the_ended_periods_of_each_code_in_date_order() -> None:
    assert _data.PERIODS["29309051"] == [
        ("2022-04-01", "2024-03-31"),
        ("2024-04-01", "2026-01-31"),
    ]
    assert _data.PERIODS["02071200"] == [("2022-04-01", "2023-03-31")]
    assert "01012100" not in _data.PERIODS


def test_tells_whether_a_day_falls_in_a_period_both_ends_included() -> None:
    periods = [("2023-01-01", "2023-06-30"), ("2024-04-01", "2026-01-31")]
    assert _data.in_periods(periods, "2022-12-31") is False
    assert _data.in_periods(periods, "2023-01-01") is True
    assert _data.in_periods(periods, "2023-06-30") is True
    assert _data.in_periods(periods, "2023-07-01") is False
    assert _data.in_periods(periods, "2024-03-31") is False
    assert _data.in_periods(periods, "2024-04-01") is True
    assert _data.in_periods(periods, "2026-02-01") is False
    assert _data.in_periods([], "2024-04-01") is False


def test_finds_the_rows_above_a_code_from_the_chapter_down() -> None:
    assert _data.ancestors("01012100") == ["01", "0101", "01012"]
    assert _data.ancestors("01022911") == ["01", "0102", "01022", "010229", "0102291"]
    assert _data.ancestors("04090000") == ["04"]
    assert _data.ancestors("0101") == ["01"]
    assert _data.ancestors("01") == []


def test_keeps_the_text_each_8_digit_code_is_searched_in_without_the_chapter() -> None:
    assert len(_data.LEAVES) == 10516
    assert all(len(code) == 8 for code in _data.LEAVES)
    assert next(iter(_data.LEAVES)) == "01012100"
    assert _data.LEAVES["01012100"] == (
        "cavalos, asininos e muares, vivos.\ncavalos:\nreprodutores de raca pura"
    )
    assert _data.LEAVES["04090000"] == "mel natural."


def test_fold_lowercases_ascii_and_takes_the_accent_off_the_latin_1_letters() -> None:
    assert _data.fold("ABCDEFGHIJKLMNOPQRSTUVWXYZ") == "abcdefghijklmnopqrstuvwxyz"
    assert _data.fold("ÀÁÂÃÄÅàáâãäå") == "aaaaaaaaaaaa"
    assert _data.fold("Çç") == "cc"
    assert _data.fold("ÈÉÊËẼèéêëẽ") == "eeeeeeeeee"
    assert _data.fold("ÌÍÎÏìíîï") == "iiiiiiii"
    assert _data.fold("Ññ") == "nn"
    assert _data.fold("ÒÓÔÕÖòóôõö") == "oooooooooo"
    assert _data.fold("ÙÚÛÜùúûü") == "uuuuuuuu"
    assert _data.fold("Ýýÿ") == "yyy"


def test_fold_drops_the_combining_marks_from_u0300_to_u036f_only() -> None:
    marks = "".join(chr(cp) for cp in range(0x300, 0x370))
    assert _data.fold("e\u0301a\u0300o\u0303c\u0327") == "eaoc"
    assert _data.fold(f"a{marks}b") == "ab"
    assert _data.fold("a\u02ffb\u0370c") == "a\u02ffb\u0370c"


def test_fold_keeps_everything_else() -> None:
    assert _data.fold("abc 123 .,;:-/()") == "abc 123 .,;:-/()"
    assert _data.fold("ßÆæØøÐÞ\u00d7÷µ°ºª³ΩΣЖ") == "ßÆæØøÐÞ\u00d7÷µ°ºª³ΩΣЖ"
    assert _data.fold("\U0001d400\u00a0\t") == "\U0001d400\u00a0\t"
    assert _data.fold("") == ""
