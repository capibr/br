from __future__ import annotations

import re
from collections.abc import Iterator
from typing import Any, cast, get_args

import pytest

from capibr import pix_copia_e_cola as brcode
from capibr.core import use_source
from capibr.pix import PixKeyType
from capibr.pix_copia_e_cola import (
    DocumentMeta,
    PixCopiaECola,
    ReasonCode,
    ValidationError,
    ValidationResult,
)
from capibr.pix_copia_e_cola._pix_copia_e_cola import (
    GUI,
    KEY_TYPES,
    MANDATORY,
    ROOT_FIXED,
    ROOT_MAX,
    TRIMMED,
    _crc16,
)

# Os exemplos estático e dinâmico do Manual de Padrões para Iniciação do Pix.
STATIC = (
    "00020126580014br.gov.bcb.pix0136123e4567-e12b-12d1-a456-426655440000"
    "5204000053039865802BR5913Fulano de Tal6008BRASILIA62070503***63041D3D"
)
DYNAMIC = (
    "00020101021226700014br.gov.bcb.pix2548pix.example.com/8b3da2f39a4140d1a91abd93113bd441"
    "5204000053039865802BR5913Fulano de Tal6008BRASILIA62070503***630464E4"
)
KEY = "123e4567-e12b-12d1-a456-426655440000"
NAME = "Fulano de Tal"
CITY = "BRASILIA"


@pytest.fixture(autouse=True)
def _restore_source() -> Iterator[None]:
    yield
    use_source(None)


def tlv(object_id: str, value: str) -> str:
    return f"{object_id}{len(value):02d}{value}"


def code(*objects: str) -> str:
    """Um código feito de ``objects`` seguido do campo 63 com o CRC certo."""
    payload = "".join(objects) + "6304"
    return payload + _crc16(payload)


def static(
    *,
    head: str = tlv("00", "01"),
    mai: str = tlv("26", tlv("00", GUI) + tlv("01", KEY)),
    middle: str = tlv("52", "0000") + tlv("53", "986"),
    tail: str = tlv("58", "BR") + tlv("59", NAME) + tlv("60", CITY),
    additional: str = tlv("62", tlv("05", "***")),
) -> str:
    return code(head, mai, middle, tail, additional)


def reason(value: str) -> ReasonCode | None:
    return PixCopiaECola(value).validate().reason


def test_constants() -> None:
    assert GUI == "br.gov.bcb.pix"
    assert TRIMMED == " \t\n\r\0\v"
    assert MANDATORY == ("52", "53", "58", "59", "60", "62")
    assert ROOT_MAX == {"54": 13, "59": 25, "60": 15}
    assert ROOT_FIXED == {"00": 2, "01": 2, "52": 4, "53": 3, "58": 2, "63": 4}
    assert list(KEY_TYPES) == list(get_args(PixKeyType))
    assert all(name == key_type for name, key_type in KEY_TYPES.items())


def test_helpers_rebuild_the_manual_example() -> None:
    assert static() == STATIC


def test_validates_the_examples_of_the_manual() -> None:
    assert PixCopiaECola(STATIC).validate() == ValidationResult(
        True, None, STATIC, DocumentMeta(type="static", key_type="evp")
    )
    assert PixCopiaECola(DYNAMIC).validate().meta == DocumentMeta(type="dynamic")


def test_parses_the_dynamic_example() -> None:
    info = PixCopiaECola(DYNAMIC).parse()
    assert info is not None
    assert info.to_dict() == {
        "type": "dynamic",
        "pointOfInitiationMethod": "12",
        "key": None,
        "keyType": None,
        "url": "pix.example.com/8b3da2f39a4140d1a91abd93113bd441",
        "additionalInfo": None,
        "fss": None,
        "merchantCategoryCode": "0000",
        "transactionCurrency": "986",
        "amount": None,
        "countryCode": "BR",
        "merchantName": "Fulano de Tal",
        "merchantCity": "BRASILIA",
        "postalCode": None,
        "txid": None,
        "crc": "64E4",
    }


def test_parses_every_field() -> None:
    value = code(
        tlv("00", "01"),
        tlv("01", "11"),
        tlv(
            "26",
            tlv("00", GUI)
            + tlv("01", "pix@bcb.gov.br")
            + tlv("02", "Pedido")
            + tlv("03", "12345678"),
        ),
        tlv("52", "5812"),
        tlv("53", "986"),
        tlv("54", "10.50"),
        tlv("58", "BR"),
        tlv("59", NAME),
        tlv("60", CITY),
        tlv("61", "01001000"),
        tlv("62", tlv("05", "ABC123")),
    )
    info = PixCopiaECola(value).parse()
    assert info is not None
    assert info.to_dict() == {
        "type": "static",
        "pointOfInitiationMethod": "11",
        "key": "pix@bcb.gov.br",
        "keyType": "email",
        "url": None,
        "additionalInfo": "Pedido",
        "fss": "12345678",
        "merchantCategoryCode": "5812",
        "transactionCurrency": "986",
        "amount": "10.50",
        "countryCode": "BR",
        "merchantName": NAME,
        "merchantCity": CITY,
        "postalCode": "01001000",
        "txid": "ABC123",
        "crc": value[-4:],
    }
    assert PixCopiaECola(value).validate().meta == DocumentMeta(type="static", key_type="email")


def test_trims_what_php_trims_and_nothing_else() -> None:
    for char in TRIMMED:
        assert PixCopiaECola(f"{char}{char}{STATIC}{char}{char}").strip() == STATIC
    for char in ("\f", "\u00a0", "\u2028", "\ufeff", "\x1c", "\x85"):
        assert PixCopiaECola(f"{char}{STATIC}{char}").strip() == f"{char}{STATIC}{char}"
        assert reason(f"{char}{STATIC}") is ReasonCode.INVALID_FORMAT


def test_rejects_a_lone_surrogate() -> None:
    assert reason(f"{STATIC[:40]}\ud800{STATIC[41:]}") is ReasonCode.INVALID_FORMAT
    assert reason(f"{STATIC[:40]}\udc00{STATIC[41:]}") is ReasonCode.INVALID_FORMAT
    assert reason(f"{STATIC[:40]}\udfff{STATIC[41:]}") is ReasonCode.INVALID_FORMAT
    # No nome, onde nada mais o recusaria.
    assert reason(STATIC.replace("Fulano de Tal", "Fulano\ud800de Tal")) is (
        ReasonCode.INVALID_FORMAT
    )


def test_counts_lengths_in_code_points() -> None:
    name = "A" * 24 + "\U0001f600"
    value = PixCopiaECola.build(KEY, name, "SÃO PAULO")
    assert f"5925{name}6009SÃO PAULO" in value
    info = PixCopiaECola(value).parse()
    assert info is not None
    assert info.merchant_name == name


def test_validate_or_fail() -> None:
    PixCopiaECola(STATIC).validate_or_fail()
    with pytest.raises(ValidationError) as caught:
        PixCopiaECola("pix").validate_or_fail()
    assert caught.value.document == "pix-copia-e-cola"
    assert caught.value.reason is ReasonCode.INVALID_FORMAT


def test_lists_and_parse() -> None:
    assert PixCopiaECola(STATIC).deny_list([f" {STATIC}"]).validate().reason is ReasonCode.DENIED
    info = PixCopiaECola(STATIC).deny_list([STATIC]).parse()
    assert info is not None
    assert info.crc == "1D3D"
    allowed = PixCopiaECola("pix").allow_list(["pix"])
    assert allowed.validate() == ValidationResult(True, None, "pix")
    assert allowed.parse() is None


def test_not_a_string_is_invalid_format() -> None:
    assert reason(cast(Any, None)) is ReasonCode.INVALID_FORMAT


def test_structure() -> None:
    assert reason("") is ReasonCode.INVALID_FORMAT
    assert reason("0002") is ReasonCode.INVALID_FORMAT  # tamanho 0
    assert reason("000201") is ReasonCode.INVALID_FORMAT  # sem 63 no fim
    assert reason("0003") is ReasonCode.INVALID_FORMAT  # mais curto que o seu tamanho
    assert reason("00020") is ReasonCode.INVALID_FORMAT  # um cabeçalho incompleto
    assert reason("0A0201") is ReasonCode.INVALID_FORMAT
    assert reason(STATIC + "0") is ReasonCode.INVALID_FORMAT
    # 00 tem de vir primeiro e 63 por último.
    assert reason(static(head="")) is ReasonCode.INVALID_FORMAT
    moved = tlv("52", "0000") + tlv("00", "01") + tlv("53", "986")
    assert reason(static(head="", middle=moved)) is ReasonCode.INVALID_FORMAT
    assert reason(STATIC + tlv("64", "x")) is ReasonCode.INVALID_FORMAT
    # Um objeto raiz repetido.
    assert reason(static(middle=tlv("52", "0000") * 2 + tlv("53", "986"))) is (
        ReasonCode.INVALID_FORMAT
    )


@pytest.mark.parametrize("missing", ["52", "53", "58", "59", "60"])
def test_every_mandatory_object(missing: str) -> None:
    objects = {"52": "0000", "53": "986", "58": "BR", "59": NAME, "60": CITY}
    del objects[missing]
    body = "".join(tlv(i, v) for i, v in objects.items())
    assert reason(static(middle=body, tail="")) is ReasonCode.INVALID_FORMAT


def test_the_additional_data_template() -> None:
    assert reason(static(additional="")) is ReasonCode.INVALID_FORMAT
    assert reason(static(additional=tlv("62", "0599"))) is ReasonCode.INVALID_FORMAT
    # Os outros objetos de 62 ficam; um template sem 05 vale como sem txid.
    value = static(additional=tlv("62", tlv("50", "x")))
    info = PixCopiaECola(value).parse()
    assert info is not None
    assert info.txid is None
    assert PixCopiaECola(static(additional=tlv("62", tlv("05", "id1") + tlv("50", "x")))).parse()


def test_the_pix_template() -> None:
    other = tlv("27", tlv("00", "com.example") + tlv("01", "x"))
    assert reason(static(mai=other)) is ReasonCode.INVALID_FORMAT
    assert reason(static(mai=other + tlv("26", tlv("00", GUI) + tlv("01", KEY)))) is None
    assert reason(static(mai=tlv("27", "x") + tlv("26", tlv("00", GUI) + tlv("01", KEY)))) is (
        ReasonCode.INVALID_FORMAT
    )
    no_gui = tlv("27", tlv("01", "x"))
    assert reason(static(mai=no_gui + tlv("26", tlv("00", GUI) + tlv("01", KEY)))) is None
    # O GUI é comparado sem diferenciar caixa (só letras ASCII).
    upper = tlv("26", tlv("00", "BR.GOV.BCB.PIX") + tlv("01", KEY))
    assert reason(static(mai=upper)) is None
    dotted = tlv("26", tlv("00", "br.gov.bcb.p\u0130x") + tlv("01", KEY))
    assert reason(static(mai=dotted)) is ReasonCode.INVALID_FORMAT
    # Vale o primeiro template PIX; um posterior é ignorado.
    second = tlv("27", tlv("00", GUI) + tlv("01", "pix@bcb.gov.br"))
    info = PixCopiaECola(static(mai=tlv("26", tlv("00", GUI) + tlv("01", KEY)) + second)).parse()
    assert info is not None
    assert info.key == KEY
    # Os templates ficam de 26 a 51.
    for object_id in ("25", "52"):
        outside = tlv(object_id, tlv("00", GUI) + tlv("01", KEY))
        assert reason(static(mai=outside)) is ReasonCode.INVALID_FORMAT
    for object_id in ("26", "51"):
        inside = tlv(object_id, tlv("00", GUI) + tlv("01", KEY))
        assert reason(static(mai=inside)) is None
    # Uma chave ou uma URL.
    assert reason(static(mai=tlv("26", tlv("00", GUI)))) is ReasonCode.INVALID_FORMAT
    assert reason(static(mai=tlv("26", tlv("00", GUI) + tlv("02", "info")))) is (
        ReasonCode.INVALID_FORMAT
    )


def test_lengths() -> None:
    assert reason(static(head=tlv("00", "011"))) is ReasonCode.WRONG_LENGTH
    assert reason(static(head=tlv("00", "01") + tlv("01", "1"))) is ReasonCode.WRONG_LENGTH
    assert reason(static(middle=tlv("52", "000") + tlv("53", "986"))) is ReasonCode.WRONG_LENGTH
    assert reason(static(middle=tlv("52", "0000") + tlv("53", "9860"))) is ReasonCode.WRONG_LENGTH
    assert reason(static(tail=tlv("58", "BRA") + tlv("59", NAME) + tlv("60", CITY))) is (
        ReasonCode.WRONG_LENGTH
    )
    amount = tlv("52", "0000") + tlv("53", "986")
    assert reason(static(middle=amount + tlv("54", "9" * 10 + ".99"))) is None
    assert reason(static(middle=amount + tlv("54", "9" * 11 + ".99"))) is ReasonCode.WRONG_LENGTH
    tail = tlv("58", "BR") + tlv("59", "N" * 25) + tlv("60", "C" * 15)
    assert reason(static(tail=tail)) is None
    tail = tlv("58", "BR") + tlv("59", "N" * 26) + tlv("60", CITY)
    assert reason(static(tail=tail)) is ReasonCode.WRONG_LENGTH
    tail = tlv("58", "BR") + tlv("59", NAME) + tlv("60", "C" * 16)
    assert reason(static(tail=tail)) is ReasonCode.WRONG_LENGTH
    fss = tlv("26", tlv("00", GUI) + tlv("01", KEY) + tlv("03", "1234567"))
    assert reason(static(mai=fss)) is ReasonCode.WRONG_LENGTH
    fss = tlv("26", tlv("00", GUI) + tlv("01", KEY) + tlv("03", "123456789"))
    assert reason(static(mai=fss)) is ReasonCode.WRONG_LENGTH
    assert reason(static(additional=tlv("62", tlv("05", "A" * 25)))) is None
    assert reason(static(additional=tlv("62", tlv("05", "A" * 26)))) is ReasonCode.WRONG_LENGTH
    # Só os objetos conhecidos de cada template são medidos.
    assert reason(static(additional=tlv("62", tlv("05", "A") + tlv("03", "x")))) is None
    long_info = tlv("26", tlv("00", GUI) + tlv("01", KEY) + tlv("05", "x" * 30))
    assert reason(static(mai=long_info)) is None


def _split(value: str) -> list[str]:
    objects = []
    while value:
        length = int(value[2:4])
        objects.append(value[: 4 + length])
        value = value[4 + length :]
    return objects


def test_crc_length() -> None:
    assert reason(STATIC[:-1]) is ReasonCode.INVALID_FORMAT  # mais curto que o seu tamanho
    payload = STATIC[:-8]
    assert reason(payload + "63031D3") is ReasonCode.WRONG_LENGTH
    assert reason(payload + "63051D3D0") is ReasonCode.WRONG_LENGTH


def test_content_of_the_root_objects() -> None:
    assert reason(static(head=tlv("00", "02"))) is ReasonCode.INVALID_FORMAT
    for method, expected in (("11", None), ("12", None), ("13", ReasonCode.INVALID_FORMAT)):
        assert reason(static(head=tlv("00", "01") + tlv("01", method))) is expected
    assert reason(static(middle=tlv("52", "00a0") + tlv("53", "986"))) is ReasonCode.INVALID_FORMAT
    assert reason(static(middle=tlv("52", "000\u0661") + tlv("53", "986"))) is (
        ReasonCode.INVALID_FORMAT
    )
    assert reason(static(middle=tlv("52", "0000") + tlv("53", "985"))) is ReasonCode.INVALID_FORMAT
    assert reason(static(tail=tlv("58", "br") + tlv("59", NAME) + tlv("60", CITY))) is (
        ReasonCode.INVALID_FORMAT
    )


@pytest.mark.parametrize(
    ("amount", "expected"),
    [
        ("1", None),
        ("1.", None),
        ("1.5", None),
        (".5", None),
        ("0.01", None),
        ("100.50", None),
        ("0", ReasonCode.INVALID_FORMAT),
        ("0.00", ReasonCode.INVALID_FORMAT),
        (".", ReasonCode.INVALID_FORMAT),
        ("1.2.3", ReasonCode.INVALID_FORMAT),
        ("-1", ReasonCode.INVALID_FORMAT),
        ("1,50", ReasonCode.INVALID_FORMAT),
        ("1e2", ReasonCode.INVALID_FORMAT),
        ("\u0661", ReasonCode.INVALID_FORMAT),
        (" 1", ReasonCode.INVALID_FORMAT),
        ("1\n", ReasonCode.INVALID_FORMAT),
    ],
)
def test_amount(amount: str, expected: ReasonCode | None) -> None:
    middle = tlv("52", "0000") + tlv("53", "986") + tlv("54", amount)
    assert reason(static(middle=middle)) is expected


def test_crc_content() -> None:
    payload = STATIC[:-4]
    assert reason(payload + "1d3d") is None
    assert reason(payload + "1D3E") is ReasonCode.BAD_CHECK_DIGIT
    assert reason(payload + "1D3G") is ReasonCode.INVALID_FORMAT
    assert reason(payload + "1d3g") is ReasonCode.INVALID_FORMAT


def test_url_and_fss() -> None:
    for url in ("https://pix.example.com/x", "http://pix.example.com/x", "HTTPS://x", "HtTp://x"):
        mai = tlv("26", tlv("00", GUI) + tlv("25", url))
        assert reason(static(mai=mai)) is ReasonCode.INVALID_FORMAT
    for url in ("pix.example.com/x", "httpx://x", "ftp://x", "x/https://y"):
        mai = tlv("26", tlv("00", GUI) + tlv("25", url))
        assert reason(static(mai=mai)) is None
    mai = tlv("26", tlv("00", GUI) + tlv("01", KEY) + tlv("03", "1234567a"))
    assert reason(static(mai=mai)) is ReasonCode.INVALID_FORMAT
    mai = tlv("26", tlv("00", GUI) + tlv("01", KEY) + tlv("03", "12345678"))
    assert reason(static(mai=mai)) is None


def test_txid() -> None:
    for txid, expected in (
        ("***", None),
        ("abc123", None),
        ("ABC123", None),
        ("a-b", ReasonCode.INVALID_FORMAT),
        ("**", ReasonCode.INVALID_FORMAT),
        ("****", ReasonCode.INVALID_FORMAT),
        ("abc*", ReasonCode.INVALID_FORMAT),
        ("\u00e1", ReasonCode.INVALID_FORMAT),
    ):
        assert reason(static(additional=tlv("62", tlv("05", txid)))) is expected


def test_the_key() -> None:
    def with_key(key: str) -> str:
        return static(mai=tlv("26", tlv("00", GUI) + tlv("01", key)))

    assert reason(with_key("52998224725")) is None
    assert reason(with_key("52998224726")) is ReasonCode.BAD_CHECK_DIGIT
    assert reason(with_key("not a key")) is ReasonCode.INVALID_FORMAT
    assert reason(with_key(" pix@bcb.gov.br")) is ReasonCode.INVALID_FORMAT
    assert reason(with_key("pix@bcb.gov.br\0")) is ReasonCode.INVALID_FORMAT
    # Uma URL junto da chave é um código dinâmico que também traz a chave.
    both = tlv("26", tlv("00", GUI) + tlv("01", KEY) + tlv("25", "pix.example.com/x"))
    info = PixCopiaECola(static(mai=both)).parse()
    assert info is not None
    assert (info.type, info.key_type) == ("dynamic", "evp")


def test_check_digit() -> None:
    assert reason(STATIC[:-1] + "E") is ReasonCode.BAD_CHECK_DIGIT
    assert reason(STATIC.replace("Fulano", "Fulana")) is ReasonCode.BAD_CHECK_DIGIT


def test_crc16() -> None:
    assert _crc16("") == "FFFF"
    assert _crc16("123456789") == "29B1"
    assert _crc16("\u00e9") == "7ACB"
    assert _crc16("A") == "B915"


def test_builds_the_static_example() -> None:
    assert PixCopiaECola.build(KEY, NAME, CITY) == STATIC
    assert PixCopiaECola.build(KEY, NAME, CITY, unique=False) == STATIC
    assert PixCopiaECola.build(KEY, NAME, CITY, unique=True).startswith("000201010212")


def test_builds_every_field() -> None:
    value = PixCopiaECola.build(
        "pix@bcb.gov.br",
        NAME,
        CITY,
        amount_in_cents=1050,
        txid="ABC123",
        additional_info="Pedido",
        postal_code="01001000",
        merchant_category_code="5812",
    )
    info = PixCopiaECola(value).parse()
    assert info is not None
    assert (info.amount, info.txid, info.additional_info, info.postal_code) == (
        "10.50",
        "ABC123",
        "Pedido",
        "01001000",
    )
    assert info.merchant_category_code == "5812"
    assert info.point_of_initiation_method is None


def test_writes_the_amount_with_two_decimals() -> None:
    def amount(cents: int) -> str | None:
        info = PixCopiaECola(PixCopiaECola.build(KEY, NAME, CITY, amount_in_cents=cents)).parse()
        assert info is not None
        return info.amount

    assert amount(1) == "0.01"
    assert amount(10) == "0.10"
    assert amount(100) == "1.00"
    assert amount(12345) == "123.45"
    assert amount(999_999_999_999) == "9999999999.99"
    with pytest.raises(ValueError, match=r"^Invalid BR Code: wrong_length$"):
        PixCopiaECola.build(KEY, NAME, CITY, amount_in_cents=1_000_000_000_000)


@pytest.mark.parametrize("cents", [0, -1, 1.5, float("nan"), float("inf"), True, False, "100"])
def test_build_rejects_an_amount_that_is_not_a_positive_integer(cents: object) -> None:
    with pytest.raises(ValueError, match=r"^amount_in_cents must be a positive integer$"):
        PixCopiaECola.build(KEY, NAME, CITY, amount_in_cents=cast(Any, cents))


def test_build_rejects_a_value_of_more_than_99_characters_or_none() -> None:
    with pytest.raises(ValueError, match=r"^Field 01 must have 1 to 99 characters$"):
        PixCopiaECola.build("k" * 100, NAME, CITY)
    with pytest.raises(ValueError, match=r"^Field 59 must have 1 to 99 characters$"):
        PixCopiaECola.build(KEY, "", CITY)
    with pytest.raises(ValueError, match=r"^Field 26 must have 1 to 99 characters$"):
        PixCopiaECola.build("k" * 99, NAME, CITY)
    with pytest.raises(ValueError, match=r"^Invalid BR Code: invalid_format$"):
        PixCopiaECola.build("k" * 77, NAME, CITY)


def test_build_rejects_a_code_that_would_not_validate() -> None:
    with pytest.raises(ValueError, match=r"^Invalid BR Code: wrong_length$"):
        PixCopiaECola.build(KEY, "N" * 26, CITY)
    with pytest.raises(ValueError, match=r"^Invalid BR Code: bad_check_digit$"):
        PixCopiaECola.build("52998224726", NAME, CITY)
    with pytest.raises(ValueError, match=r"^Invalid BR Code: invalid_format$"):
        PixCopiaECola.build(KEY, NAME, CITY, txid="a-b")


@pytest.mark.parametrize("key_type", get_args(PixKeyType))
def test_generates_valid_codes_for_each_key_type(key_type: PixKeyType) -> None:
    for _ in range(50):
        info = PixCopiaECola(PixCopiaECola.generate(key_type)).parse()
        assert info is not None
        assert info.key_type == key_type
        assert info.txid is not None
        assert re.fullmatch("CAPIBR[0-9]{10}", info.txid)


def test_draws_the_amount_and_the_txid_from_their_ranges() -> None:
    use_source(lambda minimum, _maximum: minimum)
    assert PixCopiaECola.generate() == (
        "00020126580014br.gov.bcb.pix013600000000-0000-4000-8000-000000000000"
        "52040000530398654040.015802BR5913FULANO DE TAL6008BRASILIA"
        "62200516CAPIBR0000000000630423FA"
    )
    use_source(lambda _minimum, maximum: maximum)
    assert PixCopiaECola.generate("email") == (
        "00020126450014br.gov.bcb.pix0123pix99999999@example.com"
        "520400005303986540810000.005802BR5913FULANO DE TAL6008BRASILIA"
        "62200516CAPIBR99999999996304143A"
    )


def test_draw_order() -> None:
    calls: list[tuple[int, int]] = []

    def source(minimum: int, maximum: int) -> int:
        calls.append((minimum, maximum))
        return minimum

    use_source(source)
    PixCopiaECola.generate("email")
    assert calls == [(0, 9)] * 8 + [(1, 1_000_000)] + [(0, 9)] * 10


def test_module_functions() -> None:
    assert brcode.is_valid(STATIC)
    assert not brcode.is_valid(STATIC[:-1] + "E")
    assert brcode.validate(f" {STATIC}\n") == ValidationResult(
        True, None, STATIC, DocumentMeta(type="static", key_type="evp")
    )
    assert brcode.validate("pix").reason is ReasonCode.INVALID_FORMAT
    assert brcode.format(f"\t{STATIC} ") == STATIC
    assert brcode.strip(f"\t{STATIC} ") == STATIC
    info = brcode.parse(STATIC)
    assert info is not None
    assert info.key == KEY
    assert brcode.parse("pix") is None
    assert brcode.build(KEY, NAME, CITY) == STATIC
    assert brcode.build(
        "pix@bcb.gov.br",
        NAME,
        CITY,
        amount_in_cents=1050,
        txid="ABC123",
        additional_info="Pedido",
        postal_code="01001000",
        merchant_category_code="5812",
        unique=True,
    ) == PixCopiaECola.build(
        "pix@bcb.gov.br",
        NAME,
        CITY,
        amount_in_cents=1050,
        txid="ABC123",
        additional_info="Pedido",
        postal_code="01001000",
        merchant_category_code="5812",
        unique=True,
    )
    for key_type in get_args(PixKeyType):
        parsed = brcode.parse(brcode.generate(key_type))
        assert parsed is not None
        assert parsed.key_type == key_type
    default = brcode.parse(brcode.generate())
    assert default is not None
    assert default.key_type == "evp"


def test_exports() -> None:
    assert sorted(brcode.__all__) == sorted(
        [
            "BrCodeType",
            "DocumentMeta",
            "PixCopiaECola",
            "PixCopiaEColaInfo",
            "PixKeyType",
            "ReasonCode",
            "ValidationError",
            "ValidationException",
            "ValidationResult",
            "build",
            "format",
            "generate",
            "is_valid",
            "parse",
            "strip",
            "validate",
        ]
    )
