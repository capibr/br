from __future__ import annotations

import re
from typing import Any, cast

import pytest

from capibr import number_to_words
from capibr.number_to_words import cardinal, currency, ordinal
from capibr.number_to_words._number_to_words import MAX_DIGITS, MAX_ORDINAL, MONEY, WHOLE
from capibr.number_to_words._words import (
    CLASSES,
    HUNDREDS,
    ORDINAL_HUNDREDS,
    ORDINAL_TENS,
    ORDINAL_UNITS,
    TENS,
    UNITS,
)

BELOW_TWENTY = [
    "zero",
    "um",
    "dois",
    "três",
    "quatro",
    "cinco",
    "seis",
    "sete",
    "oito",
    "nove",
    "dez",
    "onze",
    "doze",
    "treze",
    "catorze",
    "quinze",
    "dezesseis",
    "dezessete",
    "dezoito",
    "dezenove",
]
ORDINAL_UNIT_WORDS = [
    "primeiro",
    "segundo",
    "terceiro",
    "quarto",
    "quinto",
    "sexto",
    "sétimo",
    "oitavo",
    "nono",
]
ORDINAL_TEN_WORDS = [
    "décimo",
    "vigésimo",
    "trigésimo",
    "quadragésimo",
    "quinquagésimo",
    "sexagésimo",
    "septuagésimo",
    "octogésimo",
    "nonagésimo",
]
ORDINAL_HUNDRED_WORDS = [
    "centésimo",
    "ducentésimo",
    "tricentésimo",
    "quadringentésimo",
    "quingentésimo",
    "sexcentésimo",
    "septingentésimo",
    "octingentésimo",
    "noningentésimo",
]


def test_constants() -> None:
    assert (MAX_DIGITS, MAX_ORDINAL) == (18, 1999)
    assert WHOLE.pattern == "(-?)([0-9]+)"
    assert MONEY.pattern == "(-?)([0-9]+)(?:[.,]([0-9]{1,2}))?"
    assert list(UNITS) == ["", *BELOW_TWENTY[1:]]
    assert TENS[:2] == ("", "")
    assert HUNDREDS[0] == ""
    assert CLASSES[0] == ("milhão", "milhões")
    assert list(ORDINAL_UNITS) == ["", *ORDINAL_UNIT_WORDS]
    assert list(ORDINAL_TENS) == ["", *ORDINAL_TEN_WORDS]
    assert list(ORDINAL_HUNDREDS) == ["", *ORDINAL_HUNDRED_WORDS]


def test_writes_every_number_below_twenty() -> None:
    assert [cardinal(n) for n in range(20)] == BELOW_TWENTY


def test_writes_the_tens() -> None:
    assert cardinal(20) == "vinte"
    assert cardinal(21) == "vinte e um"
    assert cardinal(30) == "trinta"
    assert cardinal(45) == "quarenta e cinco"
    assert cardinal(50) == "cinquenta"
    assert cardinal(60) == "sessenta"
    assert cardinal(77) == "setenta e sete"
    assert cardinal(80) == "oitenta"
    assert cardinal(90) == "noventa"
    assert cardinal(99) == "noventa e nove"


def test_writes_the_hundreds() -> None:
    assert cardinal(100) == "cem"
    assert cardinal(101) == "cento e um"
    assert cardinal(110) == "cento e dez"
    assert cardinal(200) == "duzentos"
    assert cardinal(300) == "trezentos"
    assert cardinal(400) == "quatrocentos"
    assert cardinal(500) == "quinhentos"
    assert cardinal(600) == "seiscentos"
    assert cardinal(700) == "setecentos"
    assert cardinal(800) == "oitocentos"
    assert cardinal(999) == "novecentos e noventa e nove"
    assert cardinal(200, feminine=True) == "duzentas"
    assert cardinal(100, feminine=True) == "cem"
    assert cardinal(101, feminine=True) == "cento e uma"
    assert cardinal(302, feminine=True) == "trezentas e duas"


def test_joins_the_classes() -> None:
    assert cardinal(1000) == "mil"
    assert cardinal(1001) == "mil e um"
    assert cardinal(1099) == "mil e noventa e nove"
    assert cardinal(1100) == "mil e cem"
    assert cardinal(1101) == "mil cento e um"
    assert cardinal(1200) == "mil e duzentos"
    assert cardinal(1999) == "mil novecentos e noventa e nove"
    assert cardinal(2000) == "dois mil"
    assert cardinal(100000) == "cem mil"
    assert cardinal(101000) == "cento e um mil"
    assert cardinal(1000001) == "um milhão e um"
    assert cardinal(1100100) == "um milhão e cem mil e cem"
    assert cardinal(1234567) == (
        "um milhão duzentos e trinta e quatro mil quinhentos e sessenta e sete"
    )


def test_writes_every_class_up_to_the_quadrillions() -> None:
    assert cardinal(1_000_000) == "um milhão"
    assert cardinal(2_000_000) == "dois milhões"
    assert cardinal(1_000_000_000) == "um bilhão"
    assert cardinal(3_000_000_000) == "três bilhões"
    assert cardinal(1_000_000_000_000) == "um trilhão"
    assert cardinal(4_000_000_000_000) == "quatro trilhões"
    assert cardinal(1_000_000_000_000_000) == "um quatrilhão"
    assert cardinal(5_000_000_000_000_000) == "cinco quatrilhões"


def test_keeps_millions_masculine_in_the_feminine() -> None:
    assert cardinal(1, feminine=True) == "uma"
    assert cardinal(2, feminine=True) == "duas"
    assert cardinal(3, feminine=True) == "três"
    assert cardinal(1001, feminine=True) == "mil e uma"
    assert cardinal(201000, feminine=True) == "duzentas e uma mil"
    assert cardinal(1_000_000, feminine=True) == "um milhão"
    assert cardinal(2_200_002, feminine=True) == "dois milhões e duzentas mil e duas"
    assert cardinal(12, feminine=True) == "doze"
    assert cardinal(21, feminine=True) == "vinte e uma"


def test_alternate_fourteen() -> None:
    assert cardinal(14, alternate_fourteen=True) == "quatorze"
    assert cardinal(14) == "catorze"
    assert cardinal(14_014_000, alternate_fourteen=True) == "quatorze milhões e quatorze mil"
    assert cardinal(1516, alternate_fourteen=True) == "mil quinhentos e dezesseis"
    assert cardinal(4, alternate_fourteen=True) == "quatro"


def test_takes_ints_and_digit_strings() -> None:
    assert cardinal(-1) == "menos um"
    assert cardinal(-0) == "zero"
    assert cardinal("0012") == "doze"
    assert cardinal("-0012") == "menos doze"
    assert cardinal("000") == "zero"
    assert cardinal("-0") == "zero"
    assert cardinal(2**53 - 1) == (
        "nove quatrilhões e sete trilhões cento e noventa e nove bilhões duzentos e cinquenta e"
        " quatro milhões setecentos e quarenta mil novecentos e noventa e um"
    )
    assert cardinal(2**53) == (
        "nove quatrilhões e sete trilhões cento e noventa e nove bilhões duzentos e cinquenta e"
        " quatro milhões setecentos e quarenta mil novecentos e noventa e dois"
    )


def test_rejects_what_is_not_a_whole_number_up_to_18_digits() -> None:
    with pytest.raises(ValueError, match=r"^Expected an integer, got '1e3'\.$"):
        cardinal("1e3")
    for value in ("12 ", "--1", "+5", "", "\u0665", "1.0"):
        with pytest.raises(ValueError, match=r"^Expected an integer"):
            cardinal(value)
    with pytest.raises(ValueError, match=r"^Up to 999 quatrilhões \(18 digits\)\.$"):
        cardinal(10**18)
    assert cardinal(10**18 - 1).startswith("novecentos e noventa e nove quatrilhões")
    assert cardinal("000999999999999999999").startswith("novecentos e noventa e nove quatrilhões")
    for other in (None, 1.5, 2.0, True, b"1"):
        with pytest.raises(TypeError, match=r"^Expected an int or a string of digits\.$"):
            cardinal(cast(Any, other))


def test_currency_writes_reais_and_cents() -> None:
    assert currency(101) == "um real e um centavo"
    assert currency(100) == "um real"
    assert currency(199) == "um real e noventa e nove centavos"
    assert currency(1000) == "dez reais"
    assert currency(100000) == "mil reais"
    assert currency(9) == "nove centavos"
    assert currency(1) == "um centavo"
    assert currency(0) == "zero reais"
    assert currency(-150) == "menos um real e cinquenta centavos"
    assert currency(200, alternate_fourteen=False) == "dois reais"


def test_currency_says_de_reais_after_a_round_million() -> None:
    assert currency("1000000") == "um milhão de reais"
    assert currency("10000000") == "dez milhões de reais"
    assert currency("1001000000") == "um bilhão e um milhão de reais"
    assert currency("1000000000000") == "um trilhão de reais"
    assert currency("1000001") == "um milhão e um reais"
    assert currency("1000100") == "um milhão e cem reais"
    assert currency("100000") == "cem mil reais"
    assert currency("2000000.10") == "dois milhões de reais e dez centavos"


def test_currency_reads_strings_as_reais() -> None:
    assert currency("2") == "dois reais"
    assert currency("2,05") == "dois reais e cinco centavos"
    assert currency("2.5") == "dois reais e cinquenta centavos"
    assert currency("0.01") == "um centavo"
    assert currency("-0.00") == "zero reais"
    assert currency("-1") == "menos um real"
    assert currency("0099,90") == "noventa e nove reais e noventa centavos"
    with pytest.raises(
        ValueError, match=r"^Expected an amount like 1234\.56 or 1234,56, got '2,055'\.$"
    ):
        currency("2,055")
    for value in (".5", "1 000", "1,", "R$ 1,00", "1.5\n", "\u0661"):
        with pytest.raises(ValueError, match=r"^Expected an amount like"):
            currency(value)
    with pytest.raises(TypeError, match=r"^Expected an int or a string of digits\.$"):
        currency(cast(Any, 1.5))


def test_currency_limits_the_reais_to_18_digits() -> None:
    assert re.fullmatch("novecentos .*quatrilhões .* reais", currency("999999999999999999"))
    with pytest.raises(ValueError, match=r"^Up to 999 quatrilhões de reais \(18 digits\)\.$"):
        currency(10**20)
    assert currency(10**20 - 1).endswith("noventa e nove centavos")


def test_currency_alternate_fourteen() -> None:
    assert currency(1414, alternate_fourteen=True) == "quatorze reais e quatorze centavos"
    assert currency(1414) == "catorze reais e catorze centavos"


def test_ordinal_units_tens_and_hundreds() -> None:
    for i, word in enumerate(ORDINAL_UNIT_WORDS):
        assert ordinal(i + 1) == word
    for i, word in enumerate(ORDINAL_TEN_WORDS):
        assert ordinal((i + 1) * 10) == word
    for i, word in enumerate(ORDINAL_HUNDRED_WORDS):
        assert ordinal((i + 1) * 100) == word
    assert ordinal(1000) == "milésimo"
    assert ordinal(999) == "noningentésimo nonagésimo nono"
    assert ordinal(1999) == "milésimo noningentésimo nonagésimo nono"
    assert ordinal(1001) == "milésimo primeiro"
    assert ordinal(105) == "centésimo quinto"
    assert ordinal(1234) == "milésimo ducentésimo trigésimo quarto"


def test_ordinal_feminine() -> None:
    assert ordinal(1, feminine=True) == "primeira"
    assert ordinal(1999, feminine=True) == "milésima noningentésima nonagésima nona"
    assert ordinal(2, feminine=False) == "segundo"


def test_ordinal_takes_strings_and_checks_the_range() -> None:
    assert ordinal("0004") == "quarto"
    for value in (0, 2000, -1, "-1", "99999999999999999999999"):
        with pytest.raises(ValueError, match=r"^An ordinal goes from 1 to 1999\.$"):
            ordinal(value)
    with pytest.raises(TypeError):
        ordinal(cast(Any, None))


def test_exports() -> None:
    assert sorted(number_to_words.__all__) == ["cardinal", "currency", "ordinal"]
