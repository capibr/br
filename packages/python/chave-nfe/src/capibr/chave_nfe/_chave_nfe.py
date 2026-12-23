"""O validador da chave de acesso da NF-e e dos outros documentos fiscais eletrônicos."""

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
"""Se o emitente na chave é um CNPJ ou um CPF."""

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
"""Os códigos do IBGE das 27 unidades federativas."""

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
"""Os modelos de documento cuja chave de acesso tem este leiaute.

Cada um com o nome, o identificador curto e o tamanho do código numérico: 8 (cNF depois
de tpEmis), 7 (nSiteAutoriz e depois o código) ou 6 (DC-e: tpEmit, nSiteAutoriz e depois
o código).
"""

SHAPE = re.compile("[0-9]{6}[0-9A-Z]{12}[0-9]{26}")
"""Letras só nas posições 7 a 18 (a base do CNPJ); todas as outras posições são dígitos."""

KEY = re.compile("[0-9A-Z]{44}")
"""Uma chave de 44 letras e dígitos, o único valor que :meth:`ChaveNfe.format` formata."""

SEPARATORS = re.compile(r"[\t\n\v\f\r ./-]")
"""Os separadores que a chave descarta: espaço em branco ASCII, '.', '/' e '-'."""

ASCII_UPPER = str.maketrans(string.ascii_lowercase, string.ascii_uppercase)
"""Passa para maiúsculas só as letras ASCII de a a z (``str.upper()`` também muda 'é' e 'ß')."""


@dataclass(frozen=True)
class ChaveNfeInfo:
    """Tudo o que os 44 caracteres de uma chave válida dizem, como :meth:`ChaveNfe.parse` devolve.

    Os campos espelham a interface ``ChaveNfeInfo`` do TypeScript e a classe de mesmo nome
    do PHP, em snake_case; :meth:`to_dict` dá as chaves em camelCase das outras
    linguagens (e de ``spec/``).
    """

    uf: str
    """O estado do emitente, por exemplo ``SP`` (do cUF, posições 1 e 2)."""

    uf_code: str
    """O código do IBGE do estado, por exemplo ``35`` (cUF)."""

    year: int
    """Ano de emissão, 2000 mais os dois dígitos de AAMM (posições 3 e 4)."""

    month: int
    """Mês de emissão, de 1 a 12 (posições 5 e 6)."""

    issuer: str
    """O emitente: um CNPJ de 14 caracteres ou um CPF de 11 dígitos (posições 7 a 20)."""

    issuer_type: IssuerType
    """``cnpj`` ou ``cpf``."""

    model: str
    """O código do modelo, por exemplo ``55`` (mod, posições 21 e 22)."""

    model_name: str
    """O nome do modelo, por exemplo ``NF-e``."""

    model_type: str
    """O modelo como identificador curto, por exemplo ``nfe`` (também em ``meta.type``)."""

    series: str
    """A série, 3 dígitos (serie, posições 23 a 25)."""

    number: str
    """O número do documento, 9 dígitos (posições 26 a 34)."""

    emission_type: str
    """A forma de emissão (tpEmis, posição 35)."""

    site: str | None
    """O site autorizador (nSiteAutoriz) de NFCom, NF3e, NFAg, NFGas e DC-e; senão, None."""

    issuer_kind: str | None
    """O tipo de emitente (tpEmit) da DC-e; senão, None."""

    numeric_code: str
    """O código numérico (cNF e equivalentes): 8 dígitos, ou 7 ou 6 em alguns modelos."""

    check_digit: str
    """O dígito verificador (cDV, posição 44)."""

    def to_dict(self) -> dict[str, str | int | None]:
        """Todos os campos, com as chaves em camelCase do objeto TypeScript e de ``spec/``."""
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
    """Valida, formata, decodifica e gera a chave de acesso de 44 caracteres.

    Da NF-e, NFC-e, CT-e, CT-e OS, MDF-e, BP-e, GTV-e, NF3e, NFCom, NFAg, NFGas e DC-e.
    Confere o tamanho, os caracteres (letras só nas 12 primeiras posições do CNPJ do
    emitente, como o CNPJ alfanumérico permite), o estado, o mês, o modelo, o dígito
    verificador (módulo 11) e o CNPJ (por ``capibr.cnpj``) ou CPF (por ``capibr.cpf``) do
    emitente.
    """

    @staticmethod
    def generate(model: str = "55", *, formatted: bool = False, alphanumeric: bool = False) -> str:
        """Gera uma chave de acesso válida do modelo dado (por padrão ``55``, NF-e).

        ``formatted`` devolve a chave em grupos de 4 caracteres; ``alphanumeric`` faz do
        emitente um CNPJ alfanumérico. Lança :class:`ValueError` quando ``model`` não é um
        dos modelos conhecidos.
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
        """Remove os separadores e passa as letras ASCII para maiúsculas.

        A chave mantém letras (CNPJ alfanumérico), então não basta ficar só com os
        dígitos: remove espaço em branco ASCII, '.', '/' e '-' e passa a-z para
        maiúsculas. Qualquer outro caractere fica, para que a validação o aponte como
        ``invalid_format``.
        """
        return SEPARATORS.sub("", value).translate(ASCII_UPPER)

    def _do_validate(self) -> ReasonCode | None:
        value = self._sanitize(self._raw)

        # 44 caracteres, contados em bytes UTF-8 como faz o strlen() do PHP (um surrogate
        # solto conta 3, como o U+FFFD do TextEncoder).
        if len(value.encode(errors="surrogatepass")) != 44:
            return ReasonCode.WRONG_LENGTH
        # O valor tem 44 bytes, então casar estes 44 caracteres ASCII cobre o valor todo.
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
        """Os campos decodificados de uma chave válida, ou None. As listas não são consultadas."""
        if self._do_validate() is not None:
            return None
        value = self._sanitize(self._raw)
        issuer_type = _issuer_type(value)
        assert issuer_type is not None  # uma chave válida tem um emitente válido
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
        """O estado, o modelo (``nfe``, ``cte`` etc.) e se o CNPJ tem letras."""
        return DocumentMeta(
            uf=UFS[normalized[0:2]],
            type=MODELS[normalized[20:22]][1],
            is_alphanumeric=re.search("[A-Z]", normalized) is not None,
        )

    def _mask(self, stripped: str) -> str:
        """Grupos de 4 caracteres separados por espaços, como o DANFE imprime a chave."""
        if not KEY.fullmatch(stripped):
            return stripped
        return " ".join(stripped[i : i + 4] for i in range(0, 44, 4))


def _check_digit(chars: str) -> int:
    """Dígito verificador de módulo 11 sobre os 43 primeiros caracteres.

    Cada caractere vale o seu código ASCII menos 48 (dígitos valem de 0 a 9, letras de A
    a Z de 17 a 42): pesos de 2 a 9 a partir do caractere mais à direita, recomeçando em
    2; 0 quando o resto é 0 ou 1, senão 11 menos o resto.
    """
    total = 0
    weight = 2
    for char in reversed(chars):
        total += (ord(char) - 48) * weight
        weight = 2 if weight == 9 else weight + 1
    rest = total % 11
    return 0 if rest < 2 else 11 - rest


def _issuer_type(value: str) -> IssuerType | None:
    """O emitente nas posições 7 a 20.

    ``cnpj`` quando elas são um CNPJ válido, ``cpf`` quando são 000 seguido de um CPF
    válido (o MOC completa o CPF com zeros à esquerda); senão, None.
    """
    issuer = value[6:20]
    if Cnpj(issuer).is_valid():
        return "cnpj"
    return "cpf" if issuer.startswith("000") and Cpf(issuer[3:]).is_valid() else None
