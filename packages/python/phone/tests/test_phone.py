from __future__ import annotations

import json
import re
from collections.abc import Callable, Iterator
from pathlib import Path
from typing import Any, cast, get_args

import pytest

from capibr import phone
from capibr.core import use_source
from capibr.ddd import all as all_ddds
from capibr.phone import (
    DocumentMeta,
    Phone,
    PhoneInfo,
    PhoneType,
    ReasonCode,
    ShortCodeType,
    ValidationError,
    ValidationResult,
)
from capibr.phone._phone import AREA_CODE_TYPES, NON_GEOGRAPHIC, SEPARATORS
from capibr.phone._short_codes import SHORT_CODES


@pytest.fixture(autouse=True)
def _restore_source() -> Iterator[None]:
    yield
    use_source(None)


def find_source(start: Path) -> Path:
    """Sobe desde ``start`` até packages/js/phone/scripts/public-utility-codes.json."""
    for directory in (start, *start.parents):
        candidate = directory / "js" / "phone" / "scripts" / "public-utility-codes.json"
        if candidate.is_file():
            return candidate
    raise FileNotFoundError(f"public-utility-codes.json not found above {start}")


def reason(value: str) -> ReasonCode | None:
    return Phone(value).validate().reason


def kind(value: str) -> str | None:
    found = Phone(value).info()
    return None if found is None else found.type


def picks(*indexes: int) -> Callable[[int, int], int]:
    """Uma fonte que devolve ``indexes`` em ordem e depois o menor número de cada faixa."""
    queue = list(indexes)

    def source(minimum: int, _maximum: int) -> int:
        return queue.pop(0) if queue else minimum

    return source


def test_short_codes_are_the_json_regenerated() -> None:
    source = json.loads(find_source(Path(__file__).parent).read_text(encoding="utf-8"))
    assert [{"code": c, "type": t} for c, t in SHORT_CODES.items()] == source["codes"]


def test_find_source_reports_a_missing_file(tmp_path: Path) -> None:
    with pytest.raises(FileNotFoundError, match=r"public-utility-codes\.json not found"):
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
    assert len(get_args(PhoneType)) == 9


def test_accepts_every_area_code_in_force() -> None:
    for entry in all_ddds():
        assert Phone(f"{entry.ddd}23456789").info() == PhoneInfo("landline", entry.ddd, entry.uf)
        assert Phone(f"{entry.ddd}987654321").info() == PhoneInfo("mobile", entry.ddd, entry.uf)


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
    assert Phone("03011234567").strip() == "3011234567"
    assert Phone("08011234567").strip() == "8011234567"


def test_short_codes() -> None:
    for code, short_type in SHORT_CODES.items():
        assert Phone(code).info() == PhoneInfo(short_type, None, None)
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
    assert not Phone(cast(Any, 11987654321)).is_valid()


def test_strip_drops_the_separators() -> None:
    for sep in ("\t", "\n", "\v", "\f", "\r", " ", ".", "-", "(", ")"):
        assert Phone(f"11{sep}98765{sep}4321").strip() == "11987654321"


def test_strip_drops_plus_55() -> None:
    assert Phone("+5511987654321").strip() == "11987654321"
    assert Phone("+55190").strip() == "190"
    assert Phone("+55").strip() == ""
    assert Phone("+5").strip() == "+5"
    assert Phone("+65511987654321").strip() == "+65511987654321"


def test_strip_drops_a_bare_55_before_10_or_11_digits() -> None:
    assert Phone("551123456789").strip() == "1123456789"
    assert Phone("5511987654321").strip() == "11987654321"
    assert Phone("55987654321").strip() == "55987654321"
    assert Phone("5523456789").strip() == "5523456789"
    assert Phone("55119876543210").strip() == "55119876543210"
    assert Phone("x5511987654321").strip() == "x5511987654321"
    assert Phone("5511987654321x").strip() == "5511987654321x"


def test_strip_drops_0_and_a_carrier_selection_code() -> None:
    assert Phone("0211123456789").strip() == "1123456789"
    assert Phone("02111987654321").strip() == "11987654321"
    assert Phone("0991123456789").strip() == "1123456789"
    assert Phone("0101123456789").strip() == "0101123456789"
    assert Phone("0011123456789").strip() == "0011123456789"
    assert Phone("021119876543210").strip() == "021119876543210"
    assert Phone("x0211123456789").strip() == "x0211123456789"
    assert Phone("0211123456789x").strip() == "0211123456789x"


def test_strip_drops_the_national_prefix() -> None:
    assert Phone("01123456789").strip() == "1123456789"
    assert Phone("011987654321").strip() == "11987654321"
    assert Phone("0123456789").strip() == "0123456789"
    assert Phone("x01123456789").strip() == "x01123456789"
    assert Phone("01123456789x").strip() == "01123456789x"
    assert Phone("0800 123 4567").strip() == "08001234567"
    assert Phone("0303 123 4567").strip() == "03031234567"


def test_format() -> None:
    assert Phone("1123456789").format() == "(11) 2345-6789"
    assert Phone("9123456789").format() == "(91) 2345-6789"
    assert Phone("91987654321").format() == "(91) 98765-4321"
    assert Phone("11987654321").format() == "(11) 98765-4321"
    assert Phone("08001234567").format() == "0800 123 4567"
    assert Phone("190").format() == "190"
    assert Phone("0123456789").format() == "0123456789"
    assert Phone("1198765432").format() == "(11) 9876-5432"
    assert Phone("11234567890").format() == "(11) 23456-7890"
    assert Phone("119876543210").format() == "119876543210"
    assert Phone("080012345678").format() == "(80) 01234-5678"
    assert Phone("0800123456789").format() == "0800123456789"
    assert Phone("x1123456789").format() == "x1123456789"
    assert Phone("1123456789x").format() == "1123456789x"


def test_format_e164() -> None:
    assert Phone("(11) 2345-6789").format_e164() == "+551123456789"
    assert Phone("11987654321").format_e164() == "+5511987654321"
    assert Phone("0800 123 4567").format_e164() == "08001234567"
    assert Phone("190").format_e164() == "190"
    assert Phone("987654321").format_e164() == "987654321"
    assert Phone("119876543210").format_e164() == "119876543210"
    assert Phone("x1123456789").format_e164() == "x1123456789"
    assert Phone("1123456789x").format_e164() == "1123456789x"


def test_info_and_meta() -> None:
    assert Phone("2345-6789").info() is None
    allowed = Phone("123").allow_list(["123"])
    assert allowed.validate() == ValidationResult(True, None, "123")
    assert allowed.info() is None
    assert Phone("(61) 3333-4444").validate().meta == DocumentMeta(type="landline", uf="DF")
    assert Phone("0800 123 4567").validate().meta == DocumentMeta(type="toll_free")
    assert Phone("11700123456").info() == PhoneInfo("satellite", "11", "SP")
    assert PhoneInfo("mobile", "11", "SP").to_dict() == {
        "type": "mobile",
        "ddd": "11",
        "uf": "SP",
    }


def test_lists_and_validate_or_fail() -> None:
    denied = Phone("+55 11 98765-4321").deny_list(["11987654321"])
    assert denied.validate().reason is ReasonCode.DENIED
    assert Phone("(11) 1234-5678").allow_list(["011 1234 5678"]).is_valid()
    Phone("11987654321").validate_or_fail()
    with pytest.raises(ValidationError) as caught:
        Phone("(20) 98765-4321").validate_or_fail()
    assert caught.value.document == "phone"
    assert caught.value.reason is ReasonCode.UNKNOWN_UF


@pytest.mark.parametrize("phone_type", get_args(PhoneType))
def test_generates_valid_numbers_of_every_kind(phone_type: PhoneType) -> None:
    for _ in range(300):
        value = Phone.generate(phone_type)
        assert kind(value) == phone_type, value


def test_uses_mobile_by_default_and_the_ranges_in_use() -> None:
    for _ in range(300):
        assert re.fullmatch("[1-9]{2}9[0-9]{8}", Phone.generate())
        assert re.fullmatch("[1-9]{2}[2-5][0-9]{7}", Phone.generate("landline"))
        assert re.fullmatch("[1-9]{2}700[0-9]{6}", Phone.generate("satellite"))


def test_keeps_the_area_code_it_is_given() -> None:
    assert re.fullmatch("619[0-9]{8}", Phone.generate("mobile", "61"))
    assert re.fullmatch("21[2-5][0-9]{7}", Phone.generate("landline", 21))
    assert re.fullmatch("119[0-9]{8}", Phone.generate("mobile", "(011)"))
    assert re.fullmatch("11700[0-9]{6}", Phone.generate("satellite", "11"))


def test_draws_the_area_code_among_the_codes_in_force() -> None:
    codes = all_ddds()
    use_source(picks(0))
    assert Phone.generate("mobile") == "11900000000"
    use_source(picks(len(codes) - 1))
    assert Phone.generate("mobile")[:2] == "99"
    use_source(picks(4))
    assert Phone.generate("landline", "11") == "1140000000"
    use_source(lambda _minimum, maximum: maximum)
    assert Phone.generate("landline", "11") == "1159999999"
    assert Phone.generate("satellite", "11") == "11700999999"
    assert Phone.generate("mobile") == "99999999999"


def test_draw_ranges() -> None:
    calls: list[tuple[int, int]] = []

    def source(minimum: int, maximum: int) -> int:
        calls.append((minimum, maximum))
        return minimum

    use_source(source)
    Phone.generate("landline")
    assert calls == [(0, 66), (2, 5)] + [(0, 9)] * 7
    calls.clear()
    Phone.generate("toll_free")
    assert calls == [(0, 0)] + [(0, 9)] * 7
    calls.clear()
    Phone.generate("emergency")
    emergency = [c for c, t in SHORT_CODES.items() if t == "emergency"]
    assert calls == [(0, len(emergency) - 1)]


def test_draws_among_the_codes_and_series_of_the_kind() -> None:
    use_source(picks(1))
    assert Phone.generate("shared_cost")[:4] == "0303"
    use_source(picks(0))
    assert Phone.generate("shared_cost") == "03000000000"
    emergency = [c for c, t in SHORT_CODES.items() if t == "emergency"]
    use_source(picks(0))
    assert Phone.generate("emergency") == "100"
    use_source(picks(len(emergency) - 1))
    assert Phone.generate("emergency") == "911"
    use_source(picks(0))
    assert Phone.generate("public_utility") == "102"


def test_ignores_the_area_code_for_numbers_without_one() -> None:
    assert re.fullmatch("0800[0-9]{7}", Phone.generate("toll_free", "20"))
    assert re.fullmatch("[0-9]{3,5}", Phone.generate("emergency", "20"))


def test_formats_when_asked() -> None:
    assert re.fullmatch(
        r"\(11\) 9[0-9]{4}-[0-9]{4}", Phone.generate("mobile", "11", formatted=True)
    )
    assert re.fullmatch(
        r"\(11\) [2-5][0-9]{3}-[0-9]{4}", Phone.generate("landline", "11", formatted=True)
    )
    assert re.fullmatch("0800 [0-9]{3} [0-9]{4}", Phone.generate("toll_free", formatted=True))
    assert re.fullmatch("119[0-9]{8}", Phone.generate("mobile", "11", formatted=False))


def test_raises_for_an_area_code_not_in_force() -> None:
    with pytest.raises(ValidationError) as caught:
        Phone.generate("mobile", "20")
    assert caught.value.document == "phone"
    assert caught.value.reason is ReasonCode.UNKNOWN_UF
    assert caught.value.normalized == "20"
    with pytest.raises(ValidationError) as other:
        Phone.generate("landline", 52)
    assert other.value.normalized == "52"


def test_raises_for_an_unknown_kind() -> None:
    with pytest.raises(ValueError, match=r"^telefone: unknown type 'fax'$"):
        Phone.generate(cast(Any, "fax"))


def test_module_functions() -> None:
    assert phone.is_valid("(11) 98765-4321")
    assert not phone.is_valid("(11) 9876-5432")
    assert phone.validate("11987654321").meta == DocumentMeta(type="mobile", uf="SP")
    assert phone.info("0800 123 4567") == PhoneInfo("toll_free", None, None)
    assert phone.info("120") is None
    assert phone.format("11987654321") == "(11) 98765-4321"
    assert phone.format_e164("(11) 98765-4321") == "+5511987654321"
    assert phone.strip("+55 (11) 98765-4321") == "11987654321"
    assert re.fullmatch("[1-9]{2}9[0-9]{8}", phone.generate())
    assert re.fullmatch("61[2-5][0-9]{7}", phone.generate("landline", "61"))
    assert phone.generate("mobile", 11, formatted=True).startswith("(11) 9")


def test_exports() -> None:
    assert sorted(phone.__all__) == sorted(
        [
            "DocumentMeta",
            "ReasonCode",
            "ShortCodeType",
            "Phone",
            "PhoneInfo",
            "PhoneType",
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
