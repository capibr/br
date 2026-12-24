from __future__ import annotations

from typing import Any, cast

import pytest

from capibr import payment_card
from capibr.payment_card import (
    DocumentMeta,
    PaymentCard,
    ReasonCode,
    ValidationError,
    ValidationResult,
)
from capibr.payment_card._payment_card import BRAND_RULES, DOUBLED, GENERATE_BRANDS


def reason(value: str) -> ReasonCode | None:
    return PaymentCard(value).validate().reason


def luhn(body: str) -> str:
    """``body`` seguido do seu dígito verificador de Luhn (calculado aqui, por conta própria)."""
    total = 0
    for i, char in enumerate(reversed(body)):
        d = int(char) * (2 if i % 2 == 0 else 1)
        total += d - 9 if d > 9 else d
    return body + str((10 - total % 10) % 10)


def brand(value: str) -> str | None:
    meta = PaymentCard(value).validate().meta
    assert meta is not None, value
    return meta.brand


def test_accepts_numbers_that_pass_luhn() -> None:
    assert PaymentCard("4111 1111 1111 1111").validate() == ValidationResult(
        True, None, "4111111111111111", DocumentMeta(brand="visa")
    )
    for value in ("79927398713", "12345674", "4111111111111111110", "30569309025904"):
        assert PaymentCard(value).is_valid()


def test_rejects_numbers_that_fail_luhn() -> None:
    for value in ("4111111111111112", "4111111111111111111", "123456740", "378282246310006"):
        assert reason(value) is ReasonCode.BAD_CHECK_DIGIT


def test_accepts_8_to_19_digits() -> None:
    assert reason("1234567") is ReasonCode.WRONG_LENGTH
    assert reason(luhn("1234567")) is None
    assert reason(luhn("4" * 18)) is None
    assert reason(luhn("4" * 18) + "0") is ReasonCode.WRONG_LENGTH
    assert reason("") is ReasonCode.WRONG_LENGTH


def test_rejects_one_digit_repeated() -> None:
    for value in ("00000000", "0000000000000000", "9999999999999999999", "1111 1111 1111 1111"):
        assert reason(value) is ReasonCode.KNOWN_INVALID


def test_doubled_values() -> None:
    assert tuple(2 * d - 9 if 2 * d > 9 else 2 * d for d in range(10)) == DOUBLED


def test_brand_rules_are_pinned() -> None:
    assert [(name, [p.pattern for p in patterns]) for name, patterns in BRAND_RULES] == [
        (
            "elo",
            [
                "401178|401179|431274|438935|451416|457393|457631|457632|504175",
                "627780|636297|636368",
                "506699|5067[0-6][0-9]|50677[0-8]",
                "509",
                "65003[1-3]|65003[5-9]|6500[45][0-9]",
                "65040[5-9]|6504[1-3][0-9]|65048[5-9]|65049[0-9]|6505[0-2][0-9]|65053[0-8]",
                "65054[1-9]|6505[5-8][0-9]|65059[0-8]|6507[0-6][0-9]|65077[0-8]|65081[0-9]"
                "|6508[2-8][0-9]",
                "65165[2-9]|6516[6-7][0-9]|65500[0-9]|6550[1-4][0-9]|65505[0-8]",
            ],
        ),
        ("hipercard", ["384100|384140|384160|606282|637095|637568|637599|637609|637612"]),
        ("amex", ["3[47]"]),
        ("visa", ["4"]),
        ("mastercard", ["5[1-5]|222[1-9]|22[3-9][0-9]|2[3-6]|27[01][0-9]|2720"]),
    ]


# Um BIN por limite de cada faixa de BRAND_RULES (a mesma tabela dos testes do TypeScript).
@pytest.mark.parametrize(
    ("bin_", "expected"),
    [
        ("401178", "elo"),
        ("401179", "elo"),
        ("431274", "elo"),
        ("438935", "elo"),
        ("451416", "elo"),
        ("457393", "elo"),
        ("457631", "elo"),
        ("457632", "elo"),
        ("504175", "elo"),
        ("627780", "elo"),
        ("636297", "elo"),
        ("636368", "elo"),
        ("506699", "elo"),
        ("506700", "elo"),
        ("506769", "elo"),
        ("506770", "elo"),
        ("506778", "elo"),
        ("509000", "elo"),
        ("509999", "elo"),
        ("650031", "elo"),
        ("650033", "elo"),
        ("650035", "elo"),
        ("650039", "elo"),
        ("650040", "elo"),
        ("650049", "elo"),
        ("650050", "elo"),
        ("650059", "elo"),
        ("650405", "elo"),
        ("650409", "elo"),
        ("650410", "elo"),
        ("650439", "elo"),
        ("650485", "elo"),
        ("650489", "elo"),
        ("650490", "elo"),
        ("650499", "elo"),
        ("650500", "elo"),
        ("650529", "elo"),
        ("650530", "elo"),
        ("650538", "elo"),
        ("650541", "elo"),
        ("650549", "elo"),
        ("650550", "elo"),
        ("650589", "elo"),
        ("650590", "elo"),
        ("650598", "elo"),
        ("650700", "elo"),
        ("650769", "elo"),
        ("650770", "elo"),
        ("650778", "elo"),
        ("650810", "elo"),
        ("650819", "elo"),
        ("650820", "elo"),
        ("650889", "elo"),
        ("651652", "elo"),
        ("651659", "elo"),
        ("651660", "elo"),
        ("651679", "elo"),
        ("655000", "elo"),
        ("655009", "elo"),
        ("655010", "elo"),
        ("655049", "elo"),
        ("655050", "elo"),
        ("655058", "elo"),
        ("384100", "hipercard"),
        ("384140", "hipercard"),
        ("384160", "hipercard"),
        ("606282", "hipercard"),
        ("637095", "hipercard"),
        ("637568", "hipercard"),
        ("637599", "hipercard"),
        ("637609", "hipercard"),
        ("637612", "hipercard"),
        ("340000", "amex"),
        ("370000", "amex"),
        ("400000", "visa"),
        ("499999", "visa"),
        ("510000", "mastercard"),
        ("550000", "mastercard"),
        ("222100", "mastercard"),
        ("222900", "mastercard"),
        ("223000", "mastercard"),
        ("229900", "mastercard"),
        ("230000", "mastercard"),
        ("269900", "mastercard"),
        ("270000", "mastercard"),
        ("271900", "mastercard"),
        ("272000", "mastercard"),
        ("601111", None),
        ("305693", None),
    ],
)
def test_detects_the_brand_from_the_bin(bin_: str, expected: str | None) -> None:
    assert brand(luhn(bin_ + "000000000")) == expected


def test_a_pattern_only_matches_at_the_start() -> None:
    assert brand(luhn("1401178000000000")) is None
    assert brand(luhn("1400000000000000")) is None


def test_generate_brands() -> None:
    assert GENERATE_BRANDS == {
        "visa": (("47", "48", "49"), 16),
        "mastercard": (("51", "52", "53", "54"), 16),
        "amex": (("34", "37"), 15),
        "elo": (("636368", "504175", "627780"), 16),
        "hipercard": (("606282", "637095"), 16),
    }


def test_format_groups_the_digits_as_printed() -> None:
    assert PaymentCard("378282246310005").format() == "3782 822463 10005"
    assert PaymentCard("30569309025904").format() == "3056 930902 5904"
    assert PaymentCard("36000000000008").format() == "3600 000000 0008"
    assert PaymentCard("38000000000006").format() == "3800 000000 0006"
    assert PaymentCard("4111111111111111").format() == "4111 1111 1111 1111"
    assert PaymentCard("123456789012").format() == "1234 5678 9012"
    assert PaymentCard("4111111111111111110").format() == "4111 1111 1111 1111 110"
    assert PaymentCard("35000000000000").format() == "3500 0000 0000 00"
    assert PaymentCard("340000000000000").format() == "3400 000000 00000"
    assert PaymentCard("3400000000000000").format() == "3400 0000 0000 0000"


def test_format_is_best_effort() -> None:
    for value in ("12345678901", "12345678901234567890", "", "79927398713"):
        assert PaymentCard(value).format() == value


def test_lists_override_the_check_and_ignore_the_mask() -> None:
    assert PaymentCard("4111111111111112").allow_list(["4111 1111 1111 1112"]).validate() == (
        ValidationResult(True, None, "4111111111111112", None)
    )
    assert PaymentCard("4111111111111111").deny_list(["4111-1111-1111-1111"]).validate().reason is (
        ReasonCode.DENIED
    )


def test_validate_or_fail() -> None:
    assert PaymentCard("4111111111111111").validate_or_fail() is None  # type: ignore[func-returns-value]
    with pytest.raises(ValidationError) as caught:
        PaymentCard("4111 1111 1111 1112").validate_or_fail()
    assert caught.value.document == "payment-card"
    assert caught.value.reason is ReasonCode.BAD_CHECK_DIGIT
    assert caught.value.normalized == "4111111111111112"


def test_raw_and_strip() -> None:
    doc = PaymentCard(" 4111-1111-1111-1111 ")
    assert doc.raw() == " 4111-1111-1111-1111 "
    assert doc.strip() == "4111111111111111"


def test_module_functions() -> None:
    assert payment_card.validate("5555555555554444").meta == DocumentMeta(brand="mastercard")
    assert payment_card.is_valid("4111111111111111") is True
    assert payment_card.is_valid("4111111111111112") is False
    assert payment_card.format("4111111111111111") == "4111 1111 1111 1111"
    assert payment_card.strip("4111 1111 1111 1111") == "4111111111111111"


def test_a_value_that_is_not_a_str_is_invalid_format() -> None:
    assert payment_card.validate(cast(Any, None)) == ValidationResult(
        False, ReasonCode.INVALID_FORMAT, "", None
    )


def test_exports() -> None:
    assert sorted(payment_card.__all__) == sorted(
        [
            "CardBrand",
            "PaymentCard",
            "DocumentMeta",
            "ReasonCode",
            "ValidationError",
            "ValidationException",
            "ValidationResult",
            "format",
            "generate",
            "is_valid",
            "strip",
            "validate",
        ]
    )
