"""The access key (chave de acesso) validator of NF-e and the other electronic fiscal documents."""

from __future__ import annotations

import re
import string
from dataclasses import dataclass
from typing import Literal

from capibr.cnpj import Cnpj
from capibr.core import (
    AbstractValidatableDocument,
    DocumentMeta,
    ReasonCode,
    random_digits,
    random_int,
)
from capibr.cpf import Cpf

IssuerType = Literal["cnpj", "cpf"]
"""Whether the issuer in the key is a CNPJ or a CPF."""

UFS: dict[str, str] = {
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
"""IBGE codes of the 27 federative units."""

MODELS: dict[str, tuple[str, str, int]] = {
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
"""The document models whose access key has this layout.

Each with its name, short identifier and the size of the numeric code: 8 (cNF after
tpEmis), 7 (nSiteAutoriz, then the code) or 6 (DC-e: tpEmit, nSiteAutoriz, then the code).
"""

SHAPE = re.compile("[0-9]{6}[0-9A-Z]{12}[0-9]{26}")
"""Letters only in positions 7 to 18 (the CNPJ body); every other position is a digit."""

KEY = re.compile("[0-9A-Z]{44}")
"""A key of 44 letters and digits, the only value :meth:`ChaveNfe.format` masks."""

SEPARATORS = re.compile(r"[\t\n\v\f\r ./-]")
"""The separators the key drops: ASCII whitespace, '.', '/' and '-'."""

ASCII_UPPER = str.maketrans(string.ascii_lowercase, string.ascii_uppercase)
"""Uppercases the ASCII letters a to z only (``str.upper()`` also changes 'é' and 'ß')."""


@dataclass(frozen=True)
class ChaveNfeInfo:
    """Everything the 44 characters of a valid access key say, as :meth:`ChaveNfe.parse` returns.

    The fields mirror the TypeScript ``ChaveNfeInfo`` interface and the PHP class of the
    same name, in snake_case; :meth:`to_dict` gives the camelCase keys the other languages
    (and ``spec/``) use.
    """

    uf: str
    """The state of the issuer, e.g. ``SP`` (from cUF, positions 1 and 2)."""

    uf_code: str
    """The IBGE code of the state, e.g. ``35`` (cUF)."""

    year: int
    """Year of issue, 2000 plus the two digits of AAMM (positions 3 and 4)."""

    month: int
    """Month of issue, 1 to 12 (positions 5 and 6)."""

    issuer: str
    """The issuer: a 14-character CNPJ, or an 11-digit CPF (positions 7 to 20)."""

    issuer_type: IssuerType
    """``cnpj`` or ``cpf``."""

    model: str
    """The model code, e.g. ``55`` (mod, positions 21 and 22)."""

    model_name: str
    """The model name, e.g. ``NF-e``."""

    model_type: str
    """The model as a short identifier, e.g. ``nfe`` (also ``meta.type``)."""

    series: str
    """The series, 3 digits (serie, positions 23 to 25)."""

    number: str
    """The document number, 9 digits (positions 26 to 34)."""

    emission_type: str
    """The form of issue (tpEmis, position 35)."""

    site: str | None
    """The authorizer site (nSiteAutoriz) of NFCom, NF3e, NFAg, NFGas and DC-e, else None."""

    issuer_kind: str | None
    """The kind of issuer (tpEmit) of the DC-e, else None."""

    numeric_code: str
    """The numeric code (cNF and its equivalents): 8 digits, or 7 or 6 in some models."""

    check_digit: str
    """The check digit (cDV, position 44)."""

    def to_dict(self) -> dict[str, str | int | None]:
        """Every field, under the camelCase key the TypeScript object and ``spec/`` use."""
        return {
            "uf": self.uf,
            "ufCode": self.uf_code,
            "year": self.year,
            "month": self.month,
            "issuer": self.issuer,
            "issuerType": self.issuer_type,
            "model": self.model,
            "modelName": self.model_name,
            "modelType": self.model_type,
            "series": self.series,
            "number": self.number,
            "emissionType": self.emission_type,
            "site": self.site,
            "issuerKind": self.issuer_kind,
            "numericCode": self.numeric_code,
            "checkDigit": self.check_digit,
        }


class ChaveNfe(AbstractValidatableDocument):
    """Validates, formats, decodes and generates the 44-character access key (chave de acesso).

    Of NF-e, NFC-e, CT-e, CT-e OS, MDF-e, BP-e, GTV-e, NF3e, NFCom, NFAg, NFGas and DC-e.
    Checks the length, the characters (letters only in the 12 first positions of the
    issuer's CNPJ, as the alphanumeric CNPJ allows), the state, the month, the model, the
    check digit (module 11) and the issuer's CNPJ (through ``capibr.cnpj``) or CPF
    (through ``capibr.cpf``).
    """

    @staticmethod
    def generate(model: str = "55", *, formatted: bool = False, alphanumeric: bool = False) -> str:
        """Generates a valid access key of the given model (``55``, NF-e, by default).

        ``formatted`` returns the key in groups of 4 characters; ``alphanumeric`` makes
        the issuer an alphanumeric CNPJ. Raises :class:`ValueError` when ``model`` is not
        one of the known models.
        """
        if model not in MODELS:
            raise ValueError(f"Unknown model: {model}")
        ufs = list(UFS)
        body = (
            ufs[random_int(0, len(ufs) - 1)]
            + random_digits(2)
            + f"{random_int(1, 12):02d}"
            + Cnpj.generate(alphanumeric=alphanumeric)
            + model
            + random_digits(21)
        )
        key = f"{body}{_check_digit(body)}"
        return ChaveNfe(key).format() if formatted else key

    def _document_name(self) -> str:
        return "chave-nfe"

    def _sanitize(self, value: str) -> str:
        """Removes the separators and uppercases ASCII letters.

        The key keeps letters (alphanumeric CNPJ), so it cannot strip to digits only:
        removes ASCII whitespace, '.', '/' and '-' and uppercases a-z. Any other
        character is kept so that validation reports it as ``invalid_format``.
        """
        return SEPARATORS.sub("", value).translate(ASCII_UPPER)

    def _do_validate(self) -> ReasonCode | None:
        value = self._sanitize(self._raw)

        # 44 characters, counted in UTF-8 bytes as PHP's strlen() does (a lone surrogate
        # counts 3, as TextEncoder's U+FFFD).
        if len(value.encode(errors="surrogatepass")) != 44:
            return ReasonCode.WRONG_LENGTH
        # The value has 44 bytes, so a match of these 44 ASCII characters covers all of it.
        if not SHAPE.fullmatch(value):
            return ReasonCode.INVALID_FORMAT
        if value[0:2] not in UFS:
            return ReasonCode.UNKNOWN_UF
        month = int(value[4:6])
        if month < 1 or month > 12 or value[20:22] not in MODELS:
            return ReasonCode.INVALID_FORMAT
        if str(_check_digit(value[0:43])) != value[43]:
            return ReasonCode.BAD_CHECK_DIGIT
        return ReasonCode.BAD_CHECK_DIGIT if _issuer_type(value) is None else None

    def parse(self) -> ChaveNfeInfo | None:
        """The decoded fields of a valid key, or None. The allow and deny lists are not read."""
        if self._do_validate() is not None:
            return None
        value = self._sanitize(self._raw)
        issuer_type = _issuer_type(value)
        assert issuer_type is not None  # a valid key has a valid issuer
        model = value[20:22]
        model_name, model_type, code_size = MODELS[model]

        return ChaveNfeInfo(
            uf=UFS[value[0:2]],
            uf_code=value[0:2],
            year=2000 + int(value[2:4]),
            month=int(value[4:6]),
            issuer=value[6 if issuer_type == "cnpj" else 9 : 20],
            issuer_type=issuer_type,
            model=model,
            model_name=model_name,
            model_type=model_type,
            series=value[22:25],
            number=value[25:34],
            emission_type=value[34],
            site=value[35 if code_size == 7 else 36] if code_size < 8 else None,
            issuer_kind=value[35] if code_size == 6 else None,
            numeric_code=value[43 - code_size : 43],
            check_digit=value[43],
        )

    def _extract_meta(self, normalized: str) -> DocumentMeta:
        """The state, the model (``nfe``, ``cte`` and so on) and whether the CNPJ has letters."""
        return DocumentMeta(
            uf=UFS[normalized[0:2]],
            type=MODELS[normalized[20:22]][1],
            is_alphanumeric=re.search("[A-Z]", normalized) is not None,
        )

    def _mask(self, stripped: str) -> str:
        """Groups of 4 characters separated by spaces, as the DANFE prints the key."""
        if not KEY.fullmatch(stripped):
            return stripped
        return " ".join(stripped[i : i + 4] for i in range(0, 44, 4))


def _check_digit(chars: str) -> int:
    """Module 11 check digit over the first 43 characters.

    Each character is valued at its ASCII code minus 48 (digits are 0 to 9, letters A to
    Z 17 to 42): weights 2 to 9 from the rightmost character, starting again at 2; 0 when
    the remainder is 0 or 1, else 11 minus it.
    """
    total = 0
    weight = 2
    for char in reversed(chars):
        total += (ord(char) - 48) * weight
        weight = 2 if weight == 9 else weight + 1
    rest = total % 11
    return 0 if rest < 2 else 11 - rest


def _issuer_type(value: str) -> IssuerType | None:
    """The issuer in positions 7 to 20.

    ``cnpj`` when they are a valid CNPJ, ``cpf`` when they are 000 followed by a valid
    CPF (the MOC fills a CPF with zeros on the left), else None.
    """
    issuer = value[6:20]
    if Cnpj(issuer).is_valid():
        return "cnpj"
    return "cpf" if issuer.startswith("000") and Cpf(issuer[3:]).is_valid() else None
