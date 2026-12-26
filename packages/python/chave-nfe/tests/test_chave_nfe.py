from __future__ import annotations

import random
import re
from collections.abc import Callable, Iterator
from typing import Any, cast

import pytest

from capibr import chave_nfe
from capibr.chave_nfe import (
    ChaveNfe,
    ChaveNfeInfo,
    DocumentMeta,
    ReasonCode,
    ValidationError,
    ValidationResult,
)
from capibr.chave_nfe._chave_nfe import MODELS, UFS, _check_digit
from capibr.core import use_source

# O exemplo resolvido do MOC (Manual de Orientação do Contribuinte) da NF-e e da NFC-e.
MOC = "52060433009911002506550120000007800267301615"
MOC_FORMATTED = "5206 0433 0099 1100 2506 5501 2000 0007 8002 6730 1615"


@pytest.fixture(autouse=True)
def _restore_source() -> Iterator[None]:
    yield
    use_source(None)


def draws(first: list[int]) -> Callable[[int, int], int]:
    """Uma fonte que devolve ``first`` em ordem e depois números sorteados com semente."""
    queue = list(first)
    seeded = random.Random(7)

    def source(minimum: int, maximum: int) -> int:
        return queue.pop(0) if queue else seeded.randint(minimum, maximum)

    return source


def key(body: str) -> str:
    """``body`` (43 caracteres) seguido do seu dígito verificador."""
    return f"{body}{_check_digit(body)}"


def reason(value: str) -> ReasonCode | None:
    return ChaveNfe(value).validate().reason


def test_tables() -> None:
    assert UFS == {
        "11": "RO",
        "12": "AC",
        "13": "AM",
        "14": "RR",
        "15": "PA",
        "16": "AP",
        "17": "TO",
        "21": "MA",
        "22": "PI",
        "23": "CE",
        "24": "RN",
        "25": "PB",
        "26": "PE",
        "27": "AL",
        "28": "SE",
        "29": "BA",
        "31": "MG",
        "32": "ES",
        "33": "RJ",
        "35": "SP",
        "41": "PR",
        "42": "SC",
        "43": "RS",
        "50": "MS",
        "51": "MT",
        "52": "GO",
        "53": "DF",
    }
    assert MODELS == {
        "55": ("NF-e", "nfe", 8),
        "57": ("CT-e", "cte", 8),
        "58": ("MDF-e", "mdfe", 8),
        "62": ("NFCom", "nfcom", 7),
        "63": ("BP-e", "bpe", 8),
        "64": ("GTV-e", "gtve", 8),
        "65": ("NFC-e", "nfce", 8),
        "66": ("NF3e", "nf3e", 7),
        "67": ("CT-e OS", "cteos", 8),
        "75": ("NFAg", "nfag", 7),
        "76": ("NFGas", "nfgas", 7),
        "99": ("DC-e", "dce", 6),
    }


def test_validates_the_worked_example_of_the_moc() -> None:
    assert ChaveNfe(MOC).validate() == ValidationResult(
        True, None, MOC, DocumentMeta(uf="GO", type="nfe", is_alphanumeric=False)
    )


def test_check_digit() -> None:
    assert _check_digit(MOC[:43]) == 5
    assert _check_digit("0" * 43) == 0
    assert _check_digit("0" * 42 + "1") == 9  # 11 - 2
    assert _check_digit("0" * 41 + "1" + "0") == 8  # peso 3
    assert _check_digit("1" + "0" * 42) == 7  # 42 posições a partir da direita: peso 4
    assert _check_digit("A" + "0" * 42) == 9  # 'A' vale 17: 17 * 4 = 68, resto 2
    assert _check_digit("0" * 35 + "1" + "0" * 7) == 2  # peso 9
    assert _check_digit("0" * 34 + "1" + "0" * 8) == 9  # peso 2 depois do 9


def test_removes_each_separator() -> None:
    for sep in ("\t", "\n", "\v", "\f", "\r", " ", ".", "/", "-"):
        value = f"{MOC[:4]}{sep}{MOC[4:20]}{sep}{MOC[20:]}"
        assert ChaveNfe(value).strip() == MOC


def test_keeps_any_other_character() -> None:
    for other in ("_", ",", "\\", "\0", "\u00a0", "\ufeff", "\x1c"):
        value = f"{MOC[:43]}{other}"
        assert ChaveNfe(value).strip() == value
    assert reason(f"{MOC[:43]}_") is ReasonCode.INVALID_FORMAT


def test_uppercases_ascii_letters_only() -> None:
    assert ChaveNfe("ab").strip() == "AB"
    assert ChaveNfe("\u00e9").strip() == "\u00e9"
    assert ChaveNfe("\u00df").strip() == "\u00df"


def test_counts_the_length_in_utf8_bytes() -> None:
    assert reason(f"{MOC[:42]}\u00e9") is ReasonCode.INVALID_FORMAT
    assert reason(f"{MOC[:43]}\u00e9") is ReasonCode.WRONG_LENGTH
    assert reason(f"{MOC[:41]}\ud800") is ReasonCode.INVALID_FORMAT  # três bytes, como o U+FFFD
    assert reason(f"{MOC[:42]}\ud800") is ReasonCode.WRONG_LENGTH
    assert reason(MOC[:43]) is ReasonCode.WRONG_LENGTH
    assert reason(MOC + "0") is ReasonCode.WRONG_LENGTH


def test_validate_or_fail() -> None:
    ChaveNfe(MOC).validate_or_fail()
    with pytest.raises(ValidationError) as caught:
        ChaveNfe("123").validate_or_fail()
    assert caught.value.document == "chave-nfe"
    assert caught.value.reason is ReasonCode.WRONG_LENGTH


def test_lists_and_parse() -> None:
    assert ChaveNfe(MOC).deny_list([MOC_FORMATTED]).validate().reason is ReasonCode.DENIED
    info = ChaveNfe(MOC).deny_list([MOC]).parse()
    assert info is not None
    assert info.uf == "GO"
    allowed = ChaveNfe("123").allow_list(["1.2.3"])
    assert allowed.validate() == ValidationResult(True, None, "123")
    assert allowed.parse() is None


def test_not_a_string_is_invalid_format() -> None:
    assert reason(cast(Any, 42)) is ReasonCode.INVALID_FORMAT


def test_masks_only_44_letters_and_digits() -> None:
    assert ChaveNfe(MOC.lower()).format() == MOC_FORMATTED
    assert ChaveNfe(MOC[:43]).format() == MOC[:43]
    assert ChaveNfe(f"{MOC[:43]}_").format() == f"{MOC[:43]}_"
    assert ChaveNfe(f"{MOC}0").format() == f"{MOC}0"
    assert ChaveNfe(f"_{MOC}").format() == f"_{MOC}"
    assert ChaveNfe("AB12" * 11).format() == " ".join(["AB12"] * 11)
    assert ChaveNfe("ab12" * 11).format() == " ".join(["AB12"] * 11)


def test_letters_only_in_the_cnpj_body() -> None:
    for position in (0, 5, 18, 19, 20, 43):
        assert reason(MOC[:position] + "A" + MOC[position + 1 :]) is ReasonCode.INVALID_FORMAT
    for position in (6, 17):
        assert reason(MOC[:position] + "A" + MOC[position + 1 :]) is ReasonCode.BAD_CHECK_DIGIT
    assert reason(MOC[:10] + "\u0661" + MOC[11:]) is ReasonCode.WRONG_LENGTH


def test_state_month_and_model() -> None:
    for code in ("00", "10", "18", "34", "54", "99"):
        assert reason(key(code + MOC[2:43])) is ReasonCode.UNKNOWN_UF
    for month in ("00", "13", "99"):
        assert reason(key(MOC[:4] + month + MOC[6:43])) is ReasonCode.INVALID_FORMAT
    for month in ("01", "12"):
        assert reason(key(MOC[:4] + month + MOC[6:43])) is None
    for model in ("01", "54", "56", "59", "98"):
        assert reason(key(MOC[:20] + model + MOC[22:43])) is ReasonCode.INVALID_FORMAT
    for model in MODELS:
        assert reason(key(MOC[:20] + model + MOC[22:43])) is None


def test_check_digit_and_issuer() -> None:
    assert reason(MOC[:43] + "6") is ReasonCode.BAD_CHECK_DIGIT
    # Um CNPJ errado com o dígito verificador da chave certo.
    assert reason(key(MOC[:19] + "7" + MOC[20:43])) is ReasonCode.BAD_CHECK_DIGIT
    # Um CPF completado com zeros à esquerda.
    cpf = key(MOC[:6] + "000" + "52998224725" + MOC[20:43])
    info = ChaveNfe(cpf).parse()
    assert info is not None
    assert (info.issuer, info.issuer_type) == ("52998224725", "cpf")
    assert reason(key(MOC[:6] + "000" + "52998224724" + MOC[20:43])) is ReasonCode.BAD_CHECK_DIGIT
    assert reason(key(MOC[:6] + "001" + "52998224725" + MOC[20:43])) is ReasonCode.BAD_CHECK_DIGIT
    assert reason(key(MOC[:6] + "100" + "52998224725" + MOC[20:43])) is ReasonCode.BAD_CHECK_DIGIT


def test_parses_the_moc_example() -> None:
    assert ChaveNfe(MOC_FORMATTED).parse() == ChaveNfeInfo(
        uf="GO",
        uf_code="52",
        year=2006,
        month=4,
        issuer="33009911002506",
        issuer_type="cnpj",
        model="55",
        model_name="NF-e",
        model_type="nfe",
        series="012",
        number="000000780",
        emission_type="0",
        site=None,
        issuer_kind=None,
        numeric_code="26730161",
        check_digit="5",
    )
    assert ChaveNfe("123").parse() is None


def test_parses_the_site_and_the_issuer_kind() -> None:
    tail = "123456789012345678901"  # série, número e as posições 35 a 43
    for model, site, kind, code in (
        ("55", None, None, "45678901"),
        ("62", "4", None, "5678901"),
        ("99", "5", "4", "678901"),
    ):
        value = key(MOC[:20] + model + tail)
        info = ChaveNfe(value).parse()
        assert info is not None
        assert info.series == "123"
        assert info.number == "456789012"
        assert info.emission_type == "3"
        assert (info.site, info.issuer_kind, info.numeric_code) == (site, kind, code)
        assert info.check_digit == value[43]
        assert info.to_dict()["numericCode"] == code


def test_meta() -> None:
    assert ChaveNfe(key("35" + MOC[2:20] + "65" + MOC[22:43])).validate().meta == DocumentMeta(
        uf="SP", type="nfce", is_alphanumeric=False
    )
    value = ChaveNfe.generate("57", alphanumeric=True)
    meta = ChaveNfe(value).validate().meta
    assert meta is not None
    assert (meta.type, meta.is_alphanumeric) == ("cte", True)


def test_decodes_the_state_of_each_ibge_code() -> None:
    for index, (code, uf) in enumerate(UFS.items()):
        use_source(draws([index]))
        result = ChaveNfe(ChaveNfe.generate()).validate()
        assert result.normalized[:2] == code
        assert result.meta is not None
        assert result.meta.uf == uf


def test_generates_an_unformatted_key_with_a_numeric_cnpj_by_default() -> None:
    for _ in range(20):
        assert re.fullmatch("[0-9]{20}55[0-9]{22}", ChaveNfe.generate())


@pytest.mark.parametrize("model", list(MODELS))
def test_generates_valid_keys_of_every_model(model: str) -> None:
    for _ in range(50):
        info = ChaveNfe(ChaveNfe.generate(model)).parse()
        assert info is not None
        assert info.model == model
        assert info.issuer_type == "cnpj"
        assert 1 <= info.month <= 12


def test_generates_keys_with_an_alphanumeric_cnpj_when_asked() -> None:
    for _ in range(50):
        result = ChaveNfe(ChaveNfe.generate("55", alphanumeric=True)).validate()
        assert result.valid
        assert result.meta is not None
        assert result.meta.is_alphanumeric


def test_formatted() -> None:
    value = ChaveNfe.generate(formatted=True)
    assert re.fullmatch("([0-9]{4} ){10}[0-9]{4}", value)
    assert ChaveNfe(value).is_valid()


def test_draws_the_state_and_the_month_from_their_whole_ranges() -> None:
    use_source(draws([0, 0, 0, 1]))
    assert ChaveNfe.generate().startswith("110001")
    use_source(draws([26, 9, 9, 12]))
    assert ChaveNfe.generate().startswith("539912")


def test_draw_order() -> None:
    calls: list[tuple[int, int]] = []
    seeded = draws([])

    def source(minimum: int, maximum: int) -> int:
        calls.append((minimum, maximum))
        return seeded(minimum, maximum)

    use_source(source)
    value = ChaveNfe.generate("57")
    assert calls[:4] == [(0, 26), (0, 9), (0, 9), (1, 12)]
    assert calls[-21:] == [(0, 9)] * 21
    assert value[20:22] == "57"
    assert ChaveNfe(value).is_valid()


def test_rejects_an_unknown_model() -> None:
    with pytest.raises(ValueError, match=r"^Unknown model: 01$"):
        ChaveNfe.generate("01")
    with pytest.raises(ValueError, match=r"^Unknown model: None$"):
        ChaveNfe.generate(cast(Any, None))


def test_module_functions() -> None:
    assert chave_nfe.is_valid(MOC_FORMATTED)
    assert not chave_nfe.is_valid(MOC[:43] + "6")
    assert chave_nfe.validate(MOC).meta == DocumentMeta(uf="GO", type="nfe", is_alphanumeric=False)
    assert chave_nfe.format(MOC) == MOC_FORMATTED
    assert chave_nfe.strip(MOC_FORMATTED) == MOC
    info = chave_nfe.parse(MOC)
    assert info is not None
    assert info.number == "000000780"
    assert chave_nfe.parse("123") is None
    assert re.fullmatch("[0-9]{20}55[0-9]{22}", chave_nfe.generate())
    assert chave_nfe.generate("65")[20:22] == "65"
    assert " " in chave_nfe.generate(formatted=True)
    assert re.search("[A-Z]", chave_nfe.generate(alphanumeric=True))


def test_exports() -> None:
    assert sorted(chave_nfe.__all__) == sorted(
        [
            "ChaveNfe",
            "ChaveNfeInfo",
            "DocumentMeta",
            "IssuerType",
            "ReasonCode",
            "ValidationError",
            "ValidationException",
            "ValidationResult",
            "format",
            "generate",
            "is_valid",
            "parse",
            "strip",
            "validate",
        ]
    )
