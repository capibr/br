from __future__ import annotations

import re
from typing import Any, cast

import pytest

from capibr import number_to_words
from capibr.number_to_words import moeda, numero, ordinal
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
    assert [numero(n) for n in range(20)] == BELOW_TWENTY


def test_writes_the_tens() -> None:
    assert numero(20) == "vinte"
    assert numero(21) == "vinte e um"
    assert numero(30) == "trinta"
    assert numero(45) == "quarenta e cinco"
    assert numero(50) == "cinquenta"
    assert numero(60) == "sessenta"
    assert numero(77) == "setenta e sete"
    assert numero(80) == "oitenta"
    assert numero(90) == "noventa"
    assert numero(99) == "noventa e nove"


def test_writes_the_hundreds() -> None:
    assert numero(100) == "cem"
    assert numero(101) == "cento e um"
    assert numero(110) == "cento e dez"
    assert numero(200) == "duzentos"
    assert numero(300) == "trezentos"
    assert numero(400) == "quatrocentos"
    assert numero(500) == "quinhentos"
    assert numero(600) == "seiscentos"
    assert numero(700) == "setecentos"
    assert numero(800) == "oitocentos"
    assert numero(999) == "novecentos e noventa e nove"
    assert numero(200, feminino=True) == "duzentas"
    assert numero(100, feminino=True) == "cem"
    assert numero(101, feminino=True) == "cento e uma"
    assert numero(302, feminino=True) == "trezentas e duas"


def test_joins_the_classes() -> None:
    assert numero(1000) == "mil"
    assert numero(1001) == "mil e um"
    assert numero(1099) == "mil e noventa e nove"
    assert numero(1100) == "mil e cem"
    assert numero(1101) == "mil cento e um"
    assert numero(1200) == "mil e duzentos"
    assert numero(1999) == "mil novecentos e noventa e nove"
    assert numero(2000) == "dois mil"
    assert numero(100000) == "cem mil"
    assert numero(101000) == "cento e um mil"
    assert numero(1000001) == "um milhão e um"
    assert numero(1100100) == "um milhão e cem mil e cem"
    assert numero(1234567) == (
        "um milhão duzentos e trinta e quatro mil quinhentos e sessenta e sete"
    )


def test_writes_every_class_up_to_the_quatrilhoes() -> None:
    assert numero(1_000_000) == "um milhão"
    assert numero(2_000_000) == "dois milhões"
    assert numero(1_000_000_000) == "um bilhão"
    assert numero(3_000_000_000) == "três bilhões"
    assert numero(1_000_000_000_000) == "um trilhão"
    assert numero(4_000_000_000_000) == "quatro trilhões"
    assert numero(1_000_000_000_000_000) == "um quatrilhão"
    assert numero(5_000_000_000_000_000) == "cinco quatrilhões"


def test_keeps_millions_masculine_in_the_feminine() -> None:
    assert numero(1, feminino=True) == "uma"
    assert numero(2, feminino=True) == "duas"
    assert numero(3, feminino=True) == "três"
    assert numero(1001, feminino=True) == "mil e uma"
    assert numero(201000, feminino=True) == "duzentas e uma mil"
    assert numero(1_000_000, feminino=True) == "um milhão"
    assert numero(2_200_002, feminino=True) == "dois milhões e duzentas mil e duas"
    assert numero(12, feminino=True) == "doze"
    assert numero(21, feminino=True) == "vinte e uma"


def test_quatorze() -> None:
    assert numero(14, quatorze=True) == "quatorze"
    assert numero(14) == "catorze"
    assert numero(14_014_000, quatorze=True) == "quatorze milhões e quatorze mil"
    assert numero(1516, quatorze=True) == "mil quinhentos e dezesseis"
    assert numero(4, quatorze=True) == "quatro"


def test_takes_ints_and_digit_strings() -> None:
    assert numero(-1) == "menos um"
    assert numero(-0) == "zero"
    assert numero("0012") == "doze"
    assert numero("-0012") == "menos doze"
    assert numero("000") == "zero"
    assert numero("-0") == "zero"
    assert numero(2**53 - 1) == (
        "nove quatrilhões e sete trilhões cento e noventa e nove bilhões duzentos e cinquenta e"
        " quatro milhões setecentos e quarenta mil novecentos e noventa e um"
    )
    assert numero(2**53) == (
        "nove quatrilhões e sete trilhões cento e noventa e nove bilhões duzentos e cinquenta e"
        " quatro milhões setecentos e quarenta mil novecentos e noventa e dois"
    )


def test_rejects_what_is_not_a_whole_number_up_to_18_digits() -> None:
    with pytest.raises(ValueError, match=r"^Expected an integer, got '1e3'\.$"):
        numero("1e3")
    for value in ("12 ", "--1", "+5", "", "\u0665", "1.0"):
        with pytest.raises(ValueError, match=r"^Expected an integer"):
            numero(value)
    with pytest.raises(ValueError, match=r"^Up to 999 quatrilhões \(18 digits\)\.$"):
        numero(10**18)
    assert numero(10**18 - 1).startswith("novecentos e noventa e nove quatrilhões")
    assert numero("000999999999999999999").startswith("novecentos e noventa e nove quatrilhões")
    for other in (None, 1.5, 2.0, True, b"1"):
        with pytest.raises(TypeError, match=r"^Expected an int or a string of digits\.$"):
            numero(cast(Any, other))


def test_moeda_writes_reais_and_centavos() -> None:
    assert moeda(101) == "um real e um centavo"
    assert moeda(100) == "um real"
    assert moeda(199) == "um real e noventa e nove centavos"
    assert moeda(1000) == "dez reais"
    assert moeda(100000) == "mil reais"
    assert moeda(9) == "nove centavos"
    assert moeda(1) == "um centavo"
    assert moeda(0) == "zero reais"
    assert moeda(-150) == "menos um real e cinquenta centavos"
    assert moeda(200, quatorze=False) == "dois reais"


def test_moeda_says_de_reais_after_a_round_million() -> None:
    assert moeda("1000000") == "um milhão de reais"
    assert moeda("10000000") == "dez milhões de reais"
    assert moeda("1001000000") == "um bilhão e um milhão de reais"
    assert moeda("1000000000000") == "um trilhão de reais"
    assert moeda("1000001") == "um milhão e um reais"
    assert moeda("1000100") == "um milhão e cem reais"
    assert moeda("100000") == "cem mil reais"
    assert moeda("2000000.10") == "dois milhões de reais e dez centavos"


def test_moeda_reads_strings_as_reais() -> None:
    assert moeda("2") == "dois reais"
    assert moeda("2,05") == "dois reais e cinco centavos"
    assert moeda("2.5") == "dois reais e cinquenta centavos"
    assert moeda("0.01") == "um centavo"
    assert moeda("-0.00") == "zero reais"
    assert moeda("-1") == "menos um real"
    assert moeda("0099,90") == "noventa e nove reais e noventa centavos"
    with pytest.raises(
        ValueError, match=r"^Expected an amount like 1234\.56 or 1234,56, got '2,055'\.$"
    ):
        moeda("2,055")
    for value in (".5", "1 000", "1,", "R$ 1,00", "1.5\n", "\u0661"):
        with pytest.raises(ValueError, match=r"^Expected an amount like"):
            moeda(value)
    with pytest.raises(TypeError, match=r"^Expected an int or a string of digits\.$"):
        moeda(cast(Any, 1.5))


def test_moeda_limits_the_reais_to_18_digits() -> None:
    assert re.fullmatch("novecentos .*quatrilhões .* reais", moeda("999999999999999999"))
    with pytest.raises(ValueError, match=r"^Up to 999 quatrilhões de reais \(18 digits\)\.$"):
        moeda(10**20)
    assert moeda(10**20 - 1).endswith("noventa e nove centavos")


def test_moeda_quatorze() -> None:
    assert moeda(1414, quatorze=True) == "quatorze reais e quatorze centavos"
    assert moeda(1414) == "catorze reais e catorze centavos"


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
    assert ordinal(1, feminino=True) == "primeira"
    assert ordinal(1999, feminino=True) == "milésima noningentésima nonagésima nona"
    assert ordinal(2, feminino=False) == "segundo"


def test_ordinal_takes_strings_and_checks_the_range() -> None:
    assert ordinal("0004") == "quarto"
    for value in (0, 2000, -1, "-1", "99999999999999999999999"):
        with pytest.raises(ValueError, match=r"^An ordinal goes from 1 to 1999\.$"):
            ordinal(value)
    with pytest.raises(TypeError):
        ordinal(cast(Any, None))


def test_exports() -> None:
    assert sorted(number_to_words.__all__) == ["moeda", "numero", "ordinal"]
