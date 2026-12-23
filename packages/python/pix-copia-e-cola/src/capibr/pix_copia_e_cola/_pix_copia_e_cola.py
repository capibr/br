"""The PIX copia e cola (BR Code) reader, validator and builder."""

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
"""A static BR Code carries the PIX key; a dynamic one carries the URL of a payload."""

GUI = "br.gov.bcb.pix"
"""The GUI of the PIX arrangement in a Merchant Account Information template."""

TRIMMED = " \t\n\r\0\v"
"""What PHP's trim() removes: space, tab, line feed, carriage return, NUL and vertical tab."""

MANDATORY: tuple[str, ...] = ("52", "53", "58", "59", "60", "62")
"""Root objects every PIX BR Code carries besides 00 (first), 63 (last) and the PIX MAI."""

ROOT_MAX: dict[str, int] = {"54": 13, "59": 25, "60": 15}
"""Maximum length of each root object (EMV QRCPS and Manual do BR Code tables)."""

ROOT_FIXED: dict[str, int] = {"00": 2, "01": 2, "52": 4, "53": 3, "58": 2, "63": 4}
"""Fixed length of each root object that has one."""

SURROGATE = re.compile("[\ud800-\udfff]")
"""A lone surrogate: a Python ``str`` that is not Unicode text (invalid UTF-8 in PHP)."""

AMOUNT = re.compile(r"[0-9]+\.?[0-9]*|\.[0-9]+")
"""An amount as field 54 writes it: digits with an optional decimal point."""

TXID = re.compile(r"\*\*\*|[A-Za-z0-9]+")
"""A transaction id: letters and digits, or ``***`` (no id)."""

URL_PROTOCOL = re.compile("https?://")
"""The protocol a payload URL must not carry (matched on the URL in lower case)."""

ASCII_LOWER = str.maketrans(string.ascii_uppercase, string.ascii_lowercase)
"""Lower-cases the ASCII letters A to Z only, as the TypeScript and PHP packages do."""

KEY_TYPES: dict[str | None, PixKeyType] = {key_type: key_type for key_type in get_args(PixKeyType)}
"""Each PIX key type, by the name ``meta.key_type`` gives it."""


@dataclass(frozen=True)
class PixCopiaEColaInfo:
    """The fields of a valid PIX copia e cola (BR Code), as :meth:`PixCopiaECola.parse` returns.

    The fields mirror the TypeScript ``PixCopiaEColaInfo`` interface and the PHP class of
    the same name, in snake_case; :meth:`to_dict` gives the camelCase keys the other
    languages (and ``spec/``) use.
    """

    type: BrCodeType
    """``static`` (a PIX key, field 26-01) or ``dynamic`` (a payload URL, field 26-25)."""

    point_of_initiation_method: str | None
    """Field 01, Point of Initiation Method: ``11`` (static), ``12`` (single use) or None."""

    key: str | None
    """Field 26-01, the PIX key, or None when the code has none."""

    key_type: PixKeyType | None
    """The type of the key (``cpf``, ``cnpj``, ``email``, ``phone`` or ``evp``), or None."""

    url: str | None
    """Field 26-25, the payload URL without the protocol, or None."""

    info_adicional: str | None
    """Field 26-02, the free text for the payer, or None."""

    fss: str | None
    """Field 26-03, the ISPB of the cash-out facilitator (Pix Saque), or None."""

    merchant_category_code: str
    """Field 52, Merchant Category Code (``0000`` when not informed)."""

    transaction_currency: str
    """Field 53, Transaction Currency (``986``, the real)."""

    amount: str | None
    """Field 54, Transaction Amount as written in the code (``100.50``), or None."""

    country_code: str
    """Field 58, Country Code (``BR``)."""

    merchant_name: str
    """Field 59, Merchant Name (the payee)."""

    merchant_city: str
    """Field 60, Merchant City."""

    postal_code: str | None
    """Field 61, Postal Code, or None."""

    txid: str | None
    """Field 62-05, the transaction id, or None when absent or ``***`` (no id)."""

    crc: str
    """Field 63, the CRC16 as written in the code."""

    def to_dict(self) -> dict[str, str | None]:
        """Every field, under the camelCase key the TypeScript object and ``spec/`` use."""
        return {
            "type": self.type,
            "pointOfInitiationMethod": self.point_of_initiation_method,
            "key": self.key,
            "keyType": self.key_type,
            "url": self.url,
            "infoAdicional": self.info_adicional,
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
    """The parsed objects of a well-formed BR Code."""

    root: dict[str, str]
    mai: dict[str, str]
    additional: dict[str, str]


class PixCopiaECola(AbstractValidatableDocument):
    """Reads, validates and builds the PIX copia e cola.

    The BR Code text (EMV QRCPS Merchant-Presented Mode, as the Banco Central adopts it
    for PIX) that a payer pastes into the bank app. Validation checks the structure (ID,
    length and value objects, 00 first and 63 last, no repeated object), the mandatory
    objects, the PIX Merchant Account Information (GUI ``br.gov.bcb.pix`` with a key or a
    URL), the length and the content of each known object, the PIX key (through
    ``capibr.pix``) and the CRC16. It works offline: it does not fetch the payload of a
    dynamic code or look the key up in the DICT.
    """

    @staticmethod
    def build(  # noqa: PLR0913 (the fields of the BR Code)
        key: str,
        merchant_name: str,
        merchant_city: str,
        *,
        amount_in_cents: int | None = None,
        txid: str = "***",
        info_adicional: str | None = None,
        postal_code: str | None = None,
        merchant_category_code: str = "0000",
        unique: bool = False,
    ) -> str:
        """Builds a static BR Code (PIX copia e cola) from its fields.

        Raises :class:`ValueError` when a field does not fit the BR Code: an amount that is
        not a positive integer of cents, a value longer than 99 characters, or a code that
        would not validate (an invalid key, a name over 25 characters, a city over 15, a
        txid with other characters than letters and digits, and so on).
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
            + ("" if info_adicional is None else _tlv("02", info_adicional))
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
        """Generates a valid static BR Code for test data.

        A generated key of the given type (a random key by default), a fictitious payee,
        a random amount and a random txid.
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
        """Removes the surrounding characters that PHP's trim() removes, nothing else.

        The BR Code is text: the value is kept as typed, so that every language trims the
        same way.
        """
        return value.strip(TRIMMED)

    def _do_validate(self) -> ReasonCode | None:
        value = self._sanitize(self._raw)
        parsed = _structure(value)
        if parsed is None:
            return ReasonCode.INVALID_FORMAT
        root, mai, additional = parsed

        # The key (77), infoAdicional (72) and URL (77) limits of the manual need no check
        # of their own: they are what the 99-character template leaves next to the
        # 14-character GUI.
        if (
            _bad_length(root, ROOT_FIXED, ROOT_MAX)
            or _bad_length(mai, {"03": 8}, {})
            or _bad_length(additional, {}, {"05": 25})
        ):
            return ReasonCode.WRONG_LENGTH

        # An absent URL reads as '' (a present one has at least 1 character), an absent fss
        # as '' and an absent txid as '***' (no id), so that each check below reads one value.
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
        """The parsed fields of a valid code, or None. The allow and deny lists are not read."""
        if self._do_validate() is not None:
            return None
        parsed = _structure(self._sanitize(self._raw))
        assert parsed is not None  # a valid code has its structure
        root, mai, additional = parsed
        key = mai.get("01")
        txid = additional.get("05")

        return PixCopiaEColaInfo(
            type="dynamic" if "25" in mai else "static",
            point_of_initiation_method=root.get("01"),
            key=key,
            key_type=None if key is None else _key_type(key),
            url=mai.get("25"),
            info_adicional=mai.get("02"),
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
        """Whether the code is static or dynamic, and the type of its PIX key."""
        info = self.parse()
        assert info is not None  # only called on a valid value
        return DocumentMeta(type=info.type, key_type=info.key_type)


def _parse_tlv(value: str) -> list[tuple[str, str]] | None:
    """Splits ``value`` into ID, length and value objects (EMV TLV).

    A two-digit ID, a two-digit length from 01 to 99 counted in characters, then the
    value. None when it does not split.
    """
    objects: list[tuple[str, str]] = []
    i = 0
    # Each object takes at least 5 characters, so the loop ends long before this bound.
    for _ in range(len(value)):
        if i >= len(value):
            break
        # At most 4 characters: the ID and the length, all digits.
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
    """One data object written as ID, two-digit length and value."""
    length = len(value)
    if length < 1 or length > 99:
        raise ValueError(f"Field {object_id} must have 1 to 99 characters")
    return f"{object_id}{length:02d}{value}"


def _crc16(text: str) -> str:
    """CRC16-CCITT-FALSE (polynomial 0x1021, initial value 0xFFFF) over the UTF-8 bytes.

    Returned as 4 upper-case hexadecimal digits.
    """
    crc = 0xFFFF
    for byte in text.encode():
        crc ^= byte << 8
        for _ in range(8):
            crc = ((crc << 1) ^ 0x1021) & 0xFFFF if crc & 0x8000 else (crc << 1) & 0xFFFF
    return f"{crc:04X}"


def _key_type(key: str) -> PixKeyType:
    """The type of a valid PIX key."""
    meta = Pix(key).validate().meta
    assert meta is not None  # a valid key has its type
    return KEY_TYPES[meta.key_type]


def _structure(value: str) -> _Parsed | None:
    """Splits the code into its objects and finds the PIX template.

    None when the text is not Unicode, does not split into objects, repeats a root
    object, does not start with 00 or end with 63, lacks a mandatory object, has a
    template that does not split, or has no PIX template.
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
    """True when an object present in ``objects`` breaks its length in ``fixed`` or ``maximum``."""
    for object_id, content in objects.items():
        length = len(content)
        if (object_id in fixed and length != fixed[object_id]) or (
            object_id in maximum and length > maximum[object_id]
        ):
            return True
    return False


def _has_non_digit(value: str) -> bool:
    """True when ``value`` has a character that is not an ASCII digit."""
    return re.search("[^0-9]", value) is not None


def _has_nonzero(value: str) -> bool:
    """True when ``value`` has a digit from 1 to 9 (an amount above zero)."""
    return re.search("[1-9]", value) is not None
