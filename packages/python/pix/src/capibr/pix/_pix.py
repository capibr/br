"""O validador de chaves PIX."""

from __future__ import annotations

import re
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

PixKeyType = Literal["cpf", "cnpj", "email", "phone", "evp"]
"""Os cinco tipos de chave PIX (DICT do Banco Central)."""

EVP = re.compile("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}")
"""Chave aleatória (EVP): um UUID em grupos hexadecimais 8-4-4-4-12, qualquer versão e caixa."""

PHONE = re.compile(r"\+[1-9][0-9]{2,14}")
"""Chave de telefone em E.164: '+', um primeiro dígito diferente de zero, de 3 a 15 dígitos."""

EMAIL = re.compile(r"[^@\t\n\v\f\r ]+@[^@\t\n\v\f\r ]+\.[^@\t\n\v\f\r ]+")
"""Formato prático de e-mail: algo, '@', algo, '.', algo.

Sem '@' nem espaço em branco ASCII nas partes. A classe é escrita por extenso (e não
``\\s``) porque ``\\s`` casa espaços Unicode no Python e no JavaScript, mas só os ASCII
no PHP.
"""

EMAIL_MAX_LENGTH = 77
"""O DICT limita a chave de e-mail a 77 caracteres (contados em bytes UTF-8)."""

TRIMMED = " \t\n\r\0\v"
"""O que o trim() do PHP remove: espaço, tab, LF, CR, NUL e tab vertical."""

DDDS: tuple[str, ...] = (
    *("11", "12", "13", "14", "15", "16", "17", "18", "19"),
    *("21", "22", "24", "27", "28"),
    *("31", "32", "33", "34", "35", "37", "38"),
    *("41", "42", "43", "44", "45", "46", "47", "48", "49"),
    *("51", "53", "54", "55"),
    *("61", "62", "63", "64", "65", "66", "67", "68", "69"),
    *("71", "73", "74", "75", "77", "79"),
    *("81", "82", "83", "84", "85", "86", "87", "88", "89"),
    *("91", "92", "93", "94", "95", "96", "97", "98", "99"),
)
"""Os 67 códigos de área (DDD) que a Anatel atribui no Brasil, usados no gerador de telefone."""


class Pix(AbstractValidatableDocument):
    """Valida chaves PIX (DICT do Banco Central), um composto dos cinco tipos de chave.

    CPF, CNPJ, e-mail, telefone (E.164) e a chave aleatória (EVP, um UUID). A validação
    confere só o formato e o dígito verificador (as chaves CPF e CNPJ passam pelos seus
    validadores); não consulta se a chave está registrada no DICT, o que exige uma
    consulta online. O tipo detectado fica em ``meta.key_type``.
    """

    @staticmethod
    def generate(key_type: PixKeyType = "evp") -> str:
        """Gera uma chave PIX válida do tipo dado (por padrão, uma chave aleatória).

        As chaves CPF e CNPJ vêm sem máscara; o e-mail usa o domínio reservado
        ``example.com``; o telefone é um celular brasileiro em E.164 (``+55``, um DDD
        real e 9 dígitos começando por 9). Só para dados de teste: nenhuma delas está
        registrada no DICT. Lança :class:`ValueError` quando ``key_type`` não é um dos
        valores de :data:`PixKeyType`.
        """
        if key_type == "cpf":
            return Cpf.generate()
        if key_type == "cnpj":
            return Cnpj.generate()
        if key_type == "email":
            return f"pix{random_digits(8)}@example.com"
        if key_type == "phone":
            return f"+55{DDDS[random_int(0, len(DDDS) - 1)]}9{random_digits(8)}"
        if key_type == "evp":
            return _random_uuid()
        raise ValueError(f"Unknown PIX key type: {key_type}")

    def _document_name(self) -> str:
        return "pix"

    def _sanitize(self, value: str) -> str:
        """Remove das pontas os caracteres que o trim() do PHP remove, e nada mais.

        Chave PIX não é só de dígitos: o valor fica como foi digitado, para que toda
        linguagem apare as pontas do mesmo jeito.
        """
        return value.strip(TRIMMED)

    def _do_validate(self) -> ReasonCode | None:
        value = self._sanitize(self._raw)
        key_type = _detect_type(value)
        if key_type is None:
            return ReasonCode.INVALID_FORMAT
        if key_type == "cpf":
            return None if Cpf(value).is_valid() else ReasonCode.BAD_CHECK_DIGIT
        if key_type == "cnpj":
            return None if Cnpj(value).is_valid() else ReasonCode.BAD_CHECK_DIGIT
        return None

    def _extract_meta(self, normalized: str) -> DocumentMeta:
        """O tipo de chave detectado."""
        return DocumentMeta(key_type=_detect_type(normalized))


def _detect_type(value: str) -> PixKeyType | None:
    """Classifica a chave pelo formato.

    A ordem importa: '+' e '@' não deixam dúvida; o UUID é verificado antes dos
    tamanhos só de dígitos do CPF (11) e do CNPJ (14).
    """
    if value.startswith("+"):
        return "phone" if PHONE.fullmatch(value) else None
    if "@" in value:
        # Contado em bytes UTF-8, como fazem o strlen() do PHP e o TextEncoder do
        # TypeScript (um surrogate solto conta 3, como o U+FFFD do TextEncoder).
        length = len(value.encode("utf-8", "surrogatepass"))
        return "email" if length <= EMAIL_MAX_LENGTH and EMAIL.fullmatch(value) else None
    if EVP.fullmatch(value):
        return "evp"
    if re.fullmatch("[0-9]{11}", value):
        return "cpf"
    if re.fullmatch("[0-9]{14}", value):
        return "cnpj"
    return None


def _random_uuid() -> str:
    """Um UUID versão 4 sorteado, em minúsculas (sorteia a variante antes, como o TypeScript)."""
    variant = "89ab"[random_int(0, 3)]
    return f"{_hex(8)}-{_hex(4)}-4{_hex(3)}-{variant}{_hex(3)}-{_hex(12)}"


def _hex(count: int) -> str:
    """``count`` dígitos hexadecimais sorteados, em minúsculas."""
    return "".join(f"{random_int(0, 15):x}" for _ in range(count))
