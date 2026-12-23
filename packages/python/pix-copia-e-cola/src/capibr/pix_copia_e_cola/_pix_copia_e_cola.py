"""O leitor, validador e montador do PIX copia e cola (BR Code)."""

from __future__ import annotations

import re
import string
from dataclasses import dataclass
from typing import Literal, NamedTuple, get_args

from capibr.core import (
    AbstractValidatableDocument,
    DocumentMeta,
    ReasonCode,
    random_digits,
    random_int,
)
from capibr.pix import Pix, PixKeyType

BrCodeType = Literal["static", "dynamic"]
"""O BR Code estático traz a chave PIX; o dinâmico traz a URL de um payload."""

GUI = "br.gov.bcb.pix"
"""O GUI do arranjo PIX num template de Merchant Account Information."""

TRIMMED = " \t\n\r\0\v"
"""O que o trim() do PHP remove: espaço, tab, LF, CR, NUL e tab vertical."""

MANDATORY: tuple[str, ...] = ("52", "53", "58", "59", "60", "62")
"""Objetos raiz que todo BR Code PIX traz além de 00 (o primeiro), 63 (o último) e o MAI PIX."""

ROOT_MAX: dict[str, int] = {"54": 13, "59": 25, "60": 15}
"""Tamanho máximo de cada objeto raiz (tabelas do EMV QRCPS e do Manual do BR Code)."""

ROOT_FIXED: dict[str, int] = {"00": 2, "01": 2, "52": 4, "53": 3, "58": 2, "63": 4}
"""Tamanho fixo de cada objeto raiz que tem um."""

SURROGATE = re.compile("[\ud800-\udfff]")
"""Um surrogate solto: uma ``str`` do Python que não é texto Unicode (UTF-8 inválido no PHP)."""

AMOUNT = re.compile(r"[0-9]+\.?[0-9]*|\.[0-9]+")
"""Um valor como o campo 54 o escreve: dígitos com um ponto decimal opcional."""

TXID = re.compile(r"\*\*\*|[A-Za-z0-9]+")
"""Um identificador de transação: letras e dígitos, ou ``***`` (sem identificador)."""

URL_PROTOCOL = re.compile("https?://")
"""O protocolo que a URL do payload não pode trazer (casado com a URL em minúsculas)."""

ASCII_LOWER = str.maketrans(string.ascii_uppercase, string.ascii_lowercase)
"""Passa para minúsculas só as letras ASCII de A a Z, como os pacotes TypeScript e PHP."""

KEY_TYPES: dict[str | None, PixKeyType] = {key_type: key_type for key_type in get_args(PixKeyType)}
"""Cada tipo de chave PIX, pelo nome que ``meta.key_type`` dá a ele."""


@dataclass(frozen=True)
class PixCopiaEColaInfo:
    """Os campos de um PIX copia e cola (BR Code) válido, como :meth:`PixCopiaECola.parse` devolve.

    Os campos espelham a interface ``PixCopiaEColaInfo`` do TypeScript e a classe de mesmo
    nome do PHP, em snake_case; :meth:`to_dict` dá as chaves em camelCase das outras
    linguagens (e de ``spec/``).
    """

    type: BrCodeType
    """``static`` (uma chave PIX, campo 26-01) ou ``dynamic`` (a URL de um payload, campo 26-25)."""

    point_of_initiation_method: str | None
    """Campo 01, Point of Initiation Method: ``11`` (estático), ``12`` (uso único) ou None."""

    key: str | None
    """Campo 26-01, a chave PIX, ou None quando o código não tem chave."""

    key_type: PixKeyType | None
    """O tipo da chave (``cpf``, ``cnpj``, ``email``, ``phone`` ou ``evp``), ou None."""

    url: str | None
    """Campo 26-25, a URL do payload sem o protocolo, ou None."""

    additional_info: str | None
    """Campo 26-02, o texto livre para quem paga, ou None."""

    fss: str | None
    """Campo 26-03, o ISPB do facilitador de saque (Pix Saque), ou None."""

    merchant_category_code: str
    """Campo 52, Merchant Category Code (``0000`` quando não informado)."""

    transaction_currency: str
    """Campo 53, Transaction Currency (``986``, o real)."""

    amount: str | None
    """Campo 54, Transaction Amount como escrito no código (``100.50``), ou None."""

    country_code: str
    """Campo 58, Country Code (``BR``)."""

    merchant_name: str
    """Campo 59, Merchant Name (quem recebe)."""

    merchant_city: str
    """Campo 60, Merchant City."""

    postal_code: str | None
    """Campo 61, Postal Code, ou None."""

    txid: str | None
    """Campo 62-05, o identificador da transação, ou None se ausente ou ``***`` (sem txid)."""

    crc: str
    """Campo 63, o CRC16 como escrito no código."""

    def to_dict(self) -> dict[str, str | None]:
        """Todos os campos, com as chaves em camelCase do objeto TypeScript e de ``spec/``."""
        return {
            "type": self.type,
            "pointOfInitiationMethod": self.point_of_initiation_method,
            "key": self.key,
            "keyType": self.key_type,
            "url": self.url,
            "additionalInfo": self.additional_info,
            "fss": self.fss,
            "merchantCategoryCode": self.merchant_category_code,
            "transactionCurrency": self.transaction_currency,
            "amount": self.amount,
            "countryCode": self.country_code,
            "merchantName": self.merchant_name,
            "merchantCity": self.merchant_city,
            "postalCode": self.postal_code,
            "txid": self.txid,
            "crc": self.crc,
        }


class _Parsed(NamedTuple):
    """Os objetos lidos de um BR Code bem formado."""

    root: dict[str, str]
    mai: dict[str, str]
    additional: dict[str, str]


class PixCopiaECola(AbstractValidatableDocument):
    """Lê, valida e monta o PIX copia e cola.

    O texto do BR Code (EMV QRCPS Merchant-Presented Mode, como o Banco Central o adota
    no PIX) que quem paga cola no app do banco. A validação confere a estrutura (objetos
    de ID, tamanho e valor, 00 primeiro e 63 por último, sem objeto repetido), os
    objetos obrigatórios, o Merchant Account Information do PIX (GUI ``br.gov.bcb.pix``
    com uma chave ou uma URL), o tamanho e o conteúdo de cada objeto conhecido, a chave
    PIX (por ``capibr.pix``) e o CRC16. Funciona sem rede: não busca o payload de um
    código dinâmico nem consulta a chave no DICT.
    """

    @staticmethod
    def build(  # noqa: PLR0913 (os campos do BR Code)
        key: str,
        merchant_name: str,
        merchant_city: str,
        *,
        amount_in_cents: int | None = None,
        txid: str = "***",
        additional_info: str | None = None,
        postal_code: str | None = None,
        merchant_category_code: str = "0000",
        unique: bool = False,
    ) -> str:
        """Monta um BR Code estático (PIX copia e cola) a partir dos seus campos.

        Lança :class:`ValueError` quando um campo não cabe no BR Code: um valor que não é
        inteiro positivo de centavos, um campo com mais de 99 caracteres ou um código que
        não passaria na validação (uma chave inválida, um nome com mais de 25
        caracteres, uma cidade com mais de 15, um txid com algo além de letras e dígitos
        etc.).
        """
        if amount_in_cents is not None and (
            not isinstance(amount_in_cents, int)
            or isinstance(amount_in_cents, bool)
            or amount_in_cents < 1
        ):
            raise ValueError("amount_in_cents must be a positive integer")
        mai = (
            _tlv("00", GUI)
            + _tlv("01", key)
            + ("" if additional_info is None else _tlv("02", additional_info))
        )
        payload = (
            _tlv("00", "01")
            + (_tlv("01", "12") if unique else "")
            + _tlv("26", mai)
            + _tlv("52", merchant_category_code)
            + _tlv("53", "986")
            + (
                ""
                if amount_in_cents is None
                else _tlv("54", f"{amount_in_cents // 100}.{amount_in_cents % 100:02d}")
            )
            + _tlv("58", "BR")
            + _tlv("59", merchant_name)
            + _tlv("60", merchant_city)
            + ("" if postal_code is None else _tlv("61", postal_code))
            + _tlv("62", _tlv("05", txid))
            + "6304"
        )
        code = payload + _crc16(payload)

        result = PixCopiaECola(code).validate()
        if result.reason is not None:
            raise ValueError(f"Invalid BR Code: {result.reason.value}")
        return code

    @staticmethod
    def generate(key_type: PixKeyType = "evp") -> str:
        """Gera um BR Code estático válido para dados de teste.

        Uma chave gerada do tipo dado (por padrão, uma chave aleatória), um recebedor
        fictício, um valor sorteado e um txid sorteado.
        """
        return PixCopiaECola.build(
            Pix.generate(key_type),
            "FULANO DE TAL",
            "BRASILIA",
            amount_in_cents=random_int(1, 1_000_000),
            txid=f"CAPIBR{random_digits(10)}",
        )

    def _document_name(self) -> str:
        return "pix-copia-e-cola"

    def _sanitize(self, value: str) -> str:
        """Remove das pontas os caracteres que o trim() do PHP remove, e nada mais.

        O BR Code é texto: o valor fica como foi digitado, para que toda linguagem apare as
        pontas do mesmo jeito.
        """
        return value.strip(TRIMMED)

    def _do_validate(self) -> ReasonCode | None:
        value = self._sanitize(self._raw)
        parsed = _structure(value)
        if parsed is None:
            return ReasonCode.INVALID_FORMAT
        root, mai, additional = parsed

        # Os limites do manual para a chave (77), o additionalInfo (72) e a URL (77) não
        # precisam de verificação própria: são o que o template de 99 caracteres deixa ao
        # lado do GUI de 14 caracteres.
        if (
            _bad_length(root, ROOT_FIXED, ROOT_MAX)
            or _bad_length(mai, {"03": 8}, {})
            or _bad_length(additional, {}, {"05": 25})
        ):
            return ReasonCode.WRONG_LENGTH

        # Uma URL ausente vale '' (uma presente tem pelo menos 1 caractere), um fss ausente
        # vale '' e um txid ausente vale '***' (sem identificador), para que cada
        # verificação abaixo leia um só valor.
        key = mai.get("01")
        url = mai.get("25", "")
        amount = root.get("54")
        if (
            root["00"] != "01"
            or root.get("01") not in ("11", "12", None)
            or _has_non_digit(root["52"])
            or root["53"] != "986"
            or (amount is not None and not (AMOUNT.fullmatch(amount) and _has_nonzero(amount)))
            or root["58"] != "BR"
            or re.search("[^0-9A-Fa-f]", root["63"]) is not None
            or (key is None and url == "")
            or URL_PROTOCOL.match(url.translate(ASCII_LOWER)) is not None
            or _has_non_digit(mai.get("03", ""))
            or TXID.fullmatch(additional.get("05", "***")) is None
        ):
            return ReasonCode.INVALID_FORMAT
        if key is not None:
            result = Pix(key).validate()
            if result.reason is not None:
                return result.reason
            if result.normalized != key:
                return ReasonCode.INVALID_FORMAT

        return None if _crc16(value[:-4]) == root["63"].upper() else ReasonCode.BAD_CHECK_DIGIT

    def parse(self) -> PixCopiaEColaInfo | None:
        """Os campos lidos de um código válido, ou None. As listas não são consultadas."""
        if self._do_validate() is not None:
            return None
        parsed = _structure(self._sanitize(self._raw))
        assert parsed is not None  # um código válido tem a sua estrutura
        root, mai, additional = parsed
        key = mai.get("01")
        txid = additional.get("05")

        return PixCopiaEColaInfo(
            type="dynamic" if "25" in mai else "static",
            point_of_initiation_method=root.get("01"),
            key=key,
            key_type=None if key is None else _key_type(key),
            url=mai.get("25"),
            additional_info=mai.get("02"),
            fss=mai.get("03"),
            merchant_category_code=root["52"],
            transaction_currency=root["53"],
            amount=root.get("54"),
            country_code=root["58"],
            merchant_name=root["59"],
            merchant_city=root["60"],
            postal_code=root.get("61"),
            txid=None if txid == "***" else txid,
            crc=root["63"],
        )

    def _extract_meta(self, normalized: str) -> DocumentMeta:
        """Se o código é estático ou dinâmico, e o tipo da sua chave PIX."""
        info = self.parse()
        assert info is not None  # só é chamado com um valor válido
        return DocumentMeta(type=info.type, key_type=info.key_type)


def _parse_tlv(value: str) -> list[tuple[str, str]] | None:
    """Divide ``value`` em objetos de ID, tamanho e valor (TLV do EMV).

    Um ID de dois dígitos, um tamanho de dois dígitos de 01 a 99 contado em caracteres,
    e então o valor. None quando não se divide.
    """
    objects: list[tuple[str, str]] = []
    i = 0
    # Cada objeto ocupa pelo menos 5 caracteres, então o laço termina bem antes desse limite.
    for _ in range(len(value)):
        if i >= len(value):
            break
        # No máximo 4 caracteres: o ID e o tamanho, todos dígitos.
        head = value[i : i + 4]
        if not re.fullmatch("[0-9]{4}", head):
            return None
        length = int(head[2:])
        if length == 0 or i + 4 + length > len(value):
            return None
        objects.append((head[:2], value[i + 4 : i + 4 + length]))
        i += 4 + length
    return objects


def _tlv(object_id: str, value: str) -> str:
    """Um objeto de dados escrito como ID, tamanho de dois dígitos e valor."""
    length = len(value)
    if length < 1 or length > 99:
        raise ValueError(f"Field {object_id} must have 1 to 99 characters")
    return f"{object_id}{length:02d}{value}"


def _crc16(text: str) -> str:
    """CRC16-CCITT-FALSE (polinômio 0x1021, valor inicial 0xFFFF) sobre os bytes UTF-8.

    Devolvido como 4 dígitos hexadecimais em maiúsculas.
    """
    crc = 0xFFFF
    for byte in text.encode():
        crc ^= byte << 8
        for _ in range(8):
            crc = ((crc << 1) ^ 0x1021) & 0xFFFF if crc & 0x8000 else (crc << 1) & 0xFFFF
    return f"{crc:04X}"


def _key_type(key: str) -> PixKeyType:
    """O tipo de uma chave PIX válida."""
    meta = Pix(key).validate().meta
    assert meta is not None  # uma chave válida tem o seu tipo
    return KEY_TYPES[meta.key_type]


def _structure(value: str) -> _Parsed | None:
    """Divide o código nos seus objetos e encontra o template PIX.

    None quando o texto não é Unicode, não se divide em objetos, repete um objeto raiz,
    não começa com 00 ou não termina com 63, não tem um objeto obrigatório, tem um
    template que não se divide ou não tem template PIX.
    """
    objects = None if SURROGATE.search(value) else _parse_tlv(value)
    if not objects:
        return None
    root = dict(objects)
    if (
        len(root) != len(objects)
        or objects[0][0] != "00"
        or objects[-1][0] != "63"
        or any(object_id not in root for object_id in MANDATORY)
    ):
        return None
    additional = _parse_tlv(root["62"])
    mai: dict[str, str] | None = None
    for object_id, content in objects:
        if "26" <= object_id <= "51":
            template = _parse_tlv(content)
            if template is None:
                return None
            sub = dict(template)
            if mai is None and str(sub.get("00")).translate(ASCII_LOWER) == GUI:
                mai = sub
    if additional is None or mai is None:
        return None
    return _Parsed(root, mai, dict(additional))


def _bad_length(objects: dict[str, str], fixed: dict[str, int], maximum: dict[str, int]) -> bool:
    """Verdadeiro quando um objeto de ``objects`` foge do tamanho de ``fixed`` ou ``maximum``."""
    for object_id, content in objects.items():
        length = len(content)
        if (object_id in fixed and length != fixed[object_id]) or (
            object_id in maximum and length > maximum[object_id]
        ):
            return True
    return False


def _has_non_digit(value: str) -> bool:
    """Verdadeiro quando ``value`` tem algum caractere que não é dígito ASCII."""
    return re.search("[^0-9]", value) is not None


def _has_nonzero(value: str) -> bool:
    """Verdadeiro quando ``value`` tem um dígito de 1 a 9 (um valor acima de zero)."""
    return re.search("[1-9]", value) is not None
