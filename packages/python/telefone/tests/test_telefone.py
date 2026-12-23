from __future__ import annotations

import json
import re
from collections.abc import Callable, Iterator
from pathlib import Path
from typing import Any, cast, get_args

import pytest

from capibr import telefone
from capibr.core import use_source
from capibr.ddd import all as all_ddds
from capibr.telefone import (
    DocumentMeta,
    ReasonCode,
    ShortCodeType,
    Telefone,
    TelefoneInfo,
    TelefoneType,
    ValidationError,
    ValidationResult,
)
from capibr.telefone._short_codes import SHORT_CODES
from capibr.telefone._telefone import AREA_CODE_TYPES, NON_GEOGRAPHIC, SEPARATORS


@pytest.fixture(autouse=True)
def _restore_source() -> Iterator[None]:
    yield
    use_source(None)


def find_source(start: Path) -> Path:
    """Walks up from ``start`` to packages/js/telefone/scripts/codigos-utilidade-publica.json."""
    for directory in (start, *start.parents):
        candidate = directory / "js" / "telefone" / "scripts" / "codigos-utilidade-publica.json"
        if candidate.is_file():
            return candidate
    raise FileNotFoundError(f"codigos-utilidade-publica.json not found above {start}")


def reason(value: str) -> ReasonCode | None:
    return Telefone(value).validate().reason


def kind(value: str) -> str | None:
    found = Telefone(value).info()
    return None if found is None else found.type


def picks(*indexes: int) -> Callable[[int, int], int]:
    """A source that returns ``indexes`` in order, then the lowest number of each range."""
    queue = list(indexes)

    def source(minimum: int, _maximum: int) -> int:
        return queue.pop(0) if queue else minimum

    return source


def test_short_codes_are_the_json_regenerated() -> None:
    source = json.loads(find_source(Path(__file__).parent).read_text(encoding="utf-8"))
    assert [{"code": c, "type": t} for c, t in SHORT_CODES.items()] == source["codes"]


def test_find_source_reports_a_missing_file(tmp_path: Path) -> None:
    with pytest.raises(FileNotFoundError, match=r"codigos-utilidade-publica\.json not found"):
        find_source(tmp_path)


def test_constants() -> None:
    assert NON_GEOGRAPHIC == {
        "300": "shared_cost",
        "303": "shared_cost",
        "500": "donation",
        "800": "toll_free",
        "900": "premium_rate",
    }
    assert AREA_CODE_TYPES == ("landline", "mobile", "satellite")
    assert SEPARATORS.pattern == r"[\t\n\v\f\r ().-]"
    assert get_args(ShortCodeType) == ("emergency", "public_utility")
    assert len(get_args(TelefoneType)) == 9


def test_accepts_every_area_code_in_force() -> None:
    for entry in all_ddds():
        assert Telefone(f"{entry.ddd}23456789").info() == TelefoneInfo(
            "landline", entry.ddd, entry.uf
        )
        assert Telefone(f"{entry.ddd}987654321").info() == TelefoneInfo(
            "mobile", entry.ddd, entry.uf
        )


def test_checks_the_first_digit_of_the_user_code() -> None:
    for d in "0123456789":
        landline = None if "2" <= d <= "6" else ReasonCode.INVALID_FORMAT
        mobile = None if d >= "7" else ReasonCode.INVALID_FORMAT
        assert reason(f"11{d}2345678") is landline, d
        assert reason(f"11{d}23456789") is mobile, d
    assert reason("1112345678") is ReasonCode.INVALID_FORMAT
    assert reason("1172345678") is ReasonCode.INVALID_FORMAT
    assert reason("11612345789") is ReasonCode.INVALID_FORMAT
    assert reason("11198765432") is ReasonCode.INVALID_FORMAT


def test_tells_satellite_from_mobile() -> None:
    assert kind("11700123456") == "satellite"
    assert kind("11701234567") == "mobile"
    assert kind("11770012345") == "mobile"
    assert kind("70012345678") is None


def test_unknown_area_code() -> None:
    for ddd in ("10", "20", "23", "30", "52", "56", "90"):
        assert reason(f"{ddd}987654321") is ReasonCode.UNKNOWN_UF
    assert reason("20187654321") is ReasonCode.INVALID_FORMAT


def test_non_geographic_numbers() -> None:
    assert kind("08001234567") == "toll_free"
    assert kind("03001234567") == "shared_cost"
    assert kind("03031234567") == "shared_cost"
    assert kind("05001234567") == "donation"
    assert kind("09001234567") == "premium_rate"
    assert reason("0800123456") is ReasonCode.WRONG_LENGTH
    assert reason("080012345678") is ReasonCode.INVALID_FORMAT
    assert reason("0800123456789") is ReasonCode.WRONG_LENGTH
    assert reason("0800") is ReasonCode.INVALID_FORMAT
    assert reason("0123456789") is ReasonCode.WRONG_LENGTH
    assert reason("0301123456") is ReasonCode.WRONG_LENGTH
    assert Telefone("03011234567").strip() == "3011234567"
    assert Telefone("08011234567").strip() == "8011234567"


def test_short_codes() -> None:
    for code, short_type in SHORT_CODES.items():
        assert Telefone(code).info() == TelefoneInfo(short_type, None, None)
    for value in ("120", "1031", "10399", "999", "0100", "01331"):
        assert reason(value) is ReasonCode.INVALID_FORMAT, value
    assert reason("12") is ReasonCode.WRONG_LENGTH
    assert reason("199999") is ReasonCode.WRONG_LENGTH


def test_other_lengths() -> None:
    for value in ("", "23456789", "987654321", "119876543210", "1198765432101"):
        assert reason(value) is ReasonCode.WRONG_LENGTH, value


def test_rejects_any_character_it_does_not_drop() -> None:
    for other in ("_", "/", ",", "+", "#", "*", "\0", "\u00a0", "\u2028", "\uff15", "\u0661"):
        assert reason(f"11987654321{other}") is ReasonCode.INVALID_FORMAT, other
    assert reason("+1 202 555 0100") is ReasonCode.INVALID_FORMAT
    assert reason("+055 11 98765-4321") is ReasonCode.INVALID_FORMAT


def test_not_a_string() -> None:
    assert reason(cast(Any, None)) is ReasonCode.INVALID_FORMAT
    assert not Telefone(cast(Any, 11987654321)).is_valid()


def test_strip_drops_the_separators() -> None:
    for sep in ("\t", "\n", "\v", "\f", "\r", " ", ".", "-", "(", ")"):
        assert Telefone(f"11{sep}98765{sep}4321").strip() == "11987654321"


def test_strip_drops_plus_55() -> None:
    assert Telefone("+5511987654321").strip() == "11987654321"
    assert Telefone("+55190").strip() == "190"
    assert Telefone("+55").strip() == ""
    assert Telefone("+5").strip() == "+5"
    assert Telefone("+65511987654321").strip() == "+65511987654321"


def test_strip_drops_a_bare_55_before_10_or_11_digits() -> None:
    assert Telefone("551123456789").strip() == "1123456789"
    assert Telefone("5511987654321").strip() == "11987654321"
    assert Telefone("55987654321").strip() == "55987654321"
    assert Telefone("5523456789").strip() == "5523456789"
    assert Telefone("55119876543210").strip() == "55119876543210"
    assert Telefone("x5511987654321").strip() == "x5511987654321"
    assert Telefone("5511987654321x").strip() == "5511987654321x"


def test_strip_drops_0_and_a_carrier_selection_code() -> None:
    assert Telefone("0211123456789").strip() == "1123456789"
    assert Telefone("02111987654321").strip() == "11987654321"
    assert Telefone("0991123456789").strip() == "1123456789"
    assert Telefone("0101123456789").strip() == "0101123456789"
    assert Telefone("0011123456789").strip() == "0011123456789"
    assert Telefone("021119876543210").strip() == "021119876543210"
    assert Telefone("x0211123456789").strip() == "x0211123456789"
    assert Telefone("0211123456789x").strip() == "0211123456789x"


def test_strip_drops_the_national_prefix() -> None:
    assert Telefone("01123456789").strip() == "1123456789"
    assert Telefone("011987654321").strip() == "11987654321"
    assert Telefone("0123456789").strip() == "0123456789"
    assert Telefone("x01123456789").strip() == "x01123456789"
    assert Telefone("01123456789x").strip() == "01123456789x"
    assert Telefone("0800 123 4567").strip() == "08001234567"
    assert Telefone("0303 123 4567").strip() == "03031234567"


def test_format() -> None:
    assert Telefone("1123456789").format() == "(11) 2345-6789"
    assert Telefone("9123456789").format() == "(91) 2345-6789"
    assert Telefone("91987654321").format() == "(91) 98765-4321"
    assert Telefone("11987654321").format() == "(11) 98765-4321"
    assert Telefone("08001234567").format() == "0800 123 4567"
    assert Telefone("190").format() == "190"
    assert Telefone("0123456789").format() == "0123456789"
    assert Telefone("1198765432").format() == "(11) 9876-5432"
    assert Telefone("11234567890").format() == "(11) 23456-7890"
    assert Telefone("119876543210").format() == "119876543210"
    assert Telefone("080012345678").format() == "(80) 01234-5678"
    assert Telefone("0800123456789").format() == "0800123456789"
    assert Telefone("x1123456789").format() == "x1123456789"
    assert Telefone("1123456789x").format() == "1123456789x"


def test_format_e164() -> None:
    assert Telefone("(11) 2345-6789").format_e164() == "+551123456789"
    assert Telefone("11987654321").format_e164() == "+5511987654321"
    assert Telefone("0800 123 4567").format_e164() == "08001234567"
    assert Telefone("190").format_e164() == "190"
    assert Telefone("987654321").format_e164() == "987654321"
    assert Telefone("119876543210").format_e164() == "119876543210"
    assert Telefone("x1123456789").format_e164() == "x1123456789"
    assert Telefone("1123456789x").format_e164() == "1123456789x"


def test_info_and_meta() -> None:
    assert Telefone("2345-6789").info() is None
    allowed = Telefone("123").allow_list(["123"])
    assert allowed.validate() == ValidationResult(True, None, "123")
    assert allowed.info() is None
    assert Telefone("(61) 3333-4444").validate().meta == DocumentMeta(type="landline", uf="DF")
    assert Telefone("0800 123 4567").validate().meta == DocumentMeta(type="toll_free")
    assert Telefone("11700123456").info() == TelefoneInfo("satellite", "11", "SP")
    assert TelefoneInfo("mobile", "11", "SP").to_dict() == {
        "type": "mobile",
        "ddd": "11",
        "uf": "SP",
    }


def test_lists_and_validate_or_fail() -> None:
    denied = Telefone("+55 11 98765-4321").deny_list(["11987654321"])
    assert denied.validate().reason is ReasonCode.DENIED
    assert Telefone("(11) 1234-5678").allow_list(["011 1234 5678"]).is_valid()
    Telefone("11987654321").validate_or_fail()
    with pytest.raises(ValidationError) as caught:
        Telefone("(20) 98765-4321").validate_or_fail()
    assert caught.value.document == "telefone"
    assert caught.value.reason is ReasonCode.UNKNOWN_UF


@pytest.mark.parametrize("telefone_type", get_args(TelefoneType))
def test_generates_valid_numbers_of_every_kind(telefone_type: TelefoneType) -> None:
    for _ in range(300):
        value = Telefone.generate(telefone_type)
        assert kind(value) == telefone_type, value


def test_uses_mobile_by_default_and_the_ranges_in_use() -> None:
    for _ in range(300):
        assert re.fullmatch("[1-9]{2}9[0-9]{8}", Telefone.generate())
        assert re.fullmatch("[1-9]{2}[2-5][0-9]{7}", Telefone.generate("landline"))
        assert re.fullmatch("[1-9]{2}700[0-9]{6}", Telefone.generate("satellite"))


def test_keeps_the_area_code_it_is_given() -> None:
    assert re.fullmatch("619[0-9]{8}", Telefone.generate("mobile", "61"))
    assert re.fullmatch("21[2-5][0-9]{7}", Telefone.generate("landline", 21))
    assert re.fullmatch("119[0-9]{8}", Telefone.generate("mobile", "(011)"))
    assert re.fullmatch("11700[0-9]{6}", Telefone.generate("satellite", "11"))


def test_draws_the_area_code_among_the_codes_in_force() -> None:
    codes = all_ddds()
    use_source(picks(0))
    assert Telefone.generate("mobile") == "11900000000"
    use_source(picks(len(codes) - 1))
    assert Telefone.generate("mobile")[:2] == "99"
    use_source(picks(4))
    assert Telefone.generate("landline", "11") == "1140000000"
    use_source(lambda _minimum, maximum: maximum)
    assert Telefone.generate("landline", "11") == "1159999999"
    assert Telefone.generate("satellite", "11") == "11700999999"
    assert Telefone.generate("mobile") == "99999999999"


def test_draw_ranges() -> None:
    calls: list[tuple[int, int]] = []

    def source(minimum: int, maximum: int) -> int:
        calls.append((minimum, maximum))
        return minimum

    use_source(source)
    Telefone.generate("landline")
    assert calls == [(0, 66), (2, 5)] + [(0, 9)] * 7
    calls.clear()
    Telefone.generate("toll_free")
    assert calls == [(0, 0)] + [(0, 9)] * 7
    calls.clear()
    Telefone.generate("emergency")
    emergency = [c for c, t in SHORT_CODES.items() if t == "emergency"]
    assert calls == [(0, len(emergency) - 1)]


def test_draws_among_the_codes_and_series_of_the_kind() -> None:
    use_source(picks(1))
    assert Telefone.generate("shared_cost")[:4] == "0303"
    use_source(picks(0))
    assert Telefone.generate("shared_cost") == "03000000000"
    emergency = [c for c, t in SHORT_CODES.items() if t == "emergency"]
    use_source(picks(0))
    assert Telefone.generate("emergency") == "100"
    use_source(picks(len(emergency) - 1))
    assert Telefone.generate("emergency") == "911"
    use_source(picks(0))
    assert Telefone.generate("public_utility") == "102"


def test_ignores_the_area_code_for_numbers_without_one() -> None:
    assert re.fullmatch("0800[0-9]{7}", Telefone.generate("toll_free", "20"))
    assert re.fullmatch("[0-9]{3,5}", Telefone.generate("emergency", "20"))


def test_formats_when_asked() -> None:
    assert re.fullmatch(
        r"\(11\) 9[0-9]{4}-[0-9]{4}", Telefone.generate("mobile", "11", formatted=True)
    )
    assert re.fullmatch(
        r"\(11\) [2-5][0-9]{3}-[0-9]{4}", Telefone.generate("landline", "11", formatted=True)
    )
    assert re.fullmatch("0800 [0-9]{3} [0-9]{4}", Telefone.generate("toll_free", formatted=True))
    assert re.fullmatch("119[0-9]{8}", Telefone.generate("mobile", "11", formatted=False))


def test_raises_for_an_area_code_not_in_force() -> None:
    with pytest.raises(ValidationError) as caught:
        Telefone.generate("mobile", "20")
    assert caught.value.document == "telefone"
    assert caught.value.reason is ReasonCode.UNKNOWN_UF
    assert caught.value.normalized == "20"
    with pytest.raises(ValidationError) as other:
        Telefone.generate("landline", 52)
    assert other.value.normalized == "52"


def test_raises_for_an_unknown_kind() -> None:
    with pytest.raises(ValueError, match=r"^telefone: unknown type 'fax'$"):
        Telefone.generate(cast(Any, "fax"))


def test_module_functions() -> None:
    assert telefone.is_valid("(11) 98765-4321")
    assert not telefone.is_valid("(11) 9876-5432")
    assert telefone.validate("11987654321").meta == DocumentMeta(type="mobile", uf="SP")
    assert telefone.info("0800 123 4567") == TelefoneInfo("toll_free", None, None)
    assert telefone.info("120") is None
    assert telefone.format("11987654321") == "(11) 98765-4321"
    assert telefone.format_e164("(11) 98765-4321") == "+5511987654321"
    assert telefone.strip("+55 (11) 98765-4321") == "11987654321"
    assert re.fullmatch("[1-9]{2}9[0-9]{8}", telefone.generate())
    assert re.fullmatch("61[2-5][0-9]{7}", telefone.generate("landline", "61"))
    assert telefone.generate("mobile", 11, formatted=True).startswith("(11) 9")


def test_exports() -> None:
    assert sorted(telefone.__all__) == sorted(
        [
            "DocumentMeta",
            "ReasonCode",
            "ShortCodeType",
            "Telefone",
            "TelefoneInfo",
            "TelefoneType",
            "ValidationError",
            "ValidationException",
            "ValidationResult",
            "format",
            "format_e164",
            "generate",
            "info",
            "is_valid",
            "strip",
            "validate",
        ]
    )
