"""O validador de CPF."""

from __future__ import annotations

import re

from capibr.core import AbstractValidatableDocument, DocumentMeta, ReasonCode, random_digits

FISCAL_REGIONS: tuple[str, ...] = (
    "RS",
    "DF-GO-MS-MT-TO",
    "AC-AM-AP-PA-RO-RR",
    "CE-MA-PI",
    "AL-PB-PE-RN",
    "BA-SE",
    "MG",
    "ES-RJ",
    "SP",
    "PR-SC",
)
"""Região fiscal pelo 9º dígito (índice 8): um grupo de estados, não uma UF só."""


class Cpf(AbstractValidatableDocument):
    """Valida números de CPF (Cadastro de Pessoas Físicas).

    Aplica o módulo 11 com dois dígitos verificadores. Use como objeto
    (``Cpf(value).validate()``, com listas de permissão e de bloqueio) ou pelas funções
    do módulo ``validate``, ``is_valid``, ``format``, ``strip`` e ``generate``, que
    espelham as funções do TypeScript.
    """

    @staticmethod
    def generate(*, formatted: bool = False) -> str:
        """Gera um CPF válido, com máscara (000.000.000-00) quando ``formatted`` é verdadeiro."""
        # 9 dígitos base sorteados, sem a sequência de dígitos iguais (reservada como inválida).
        base = random_digits(9)
        while _is_repeated(base):
            base = random_digits(9)

        dv1 = _check_digit(base, 10)
        value = f"{base}{dv1}{_check_digit(f'{base}{dv1}', 11)}"

        return Cpf(value).format() if formatted else value

    def _document_name(self) -> str:
        return "cpf"

    def _do_validate(self) -> ReasonCode | None:
        digits = self._sanitize(self._raw)

        if len(digits) != 11:
            return ReasonCode.WRONG_LENGTH

        # A Receita Federal reserva as sequências de 11 dígitos iguais (000...000,
        # 111...111) como inválidas: nenhum CPF válido tem todos os dígitos iguais.
        if _is_repeated(digits):
            return ReasonCode.KNOWN_INVALID

        # DV1: soma ponderada dos 9 primeiros dígitos (pesos de 10 a 2), módulo 11.
        # DV2: soma ponderada dos 10 primeiros, DV1 incluído (pesos de 11 a 2).
        # Nos dois, resto menor que 2 dá 0; senão, 11 - resto.
        dv1 = _check_digit(digits[:9], 10)
        dv2 = _check_digit(digits[:10], 11)

        if digits[9:] != f"{dv1}{dv2}":
            return ReasonCode.BAD_CHECK_DIGIT

        return None

    def _extract_meta(self, normalized: str) -> DocumentMeta:
        """Região fiscal (grupo de estados) deduzida do 9º dígito."""
        return DocumentMeta(uf=FISCAL_REGIONS[int(normalized[8])])

    def _mask(self, stripped: str) -> str:
        """Máscara canônica do CPF: 000.000.000-00."""
        match = re.fullmatch(r"([0-9]{3})([0-9]{3})([0-9]{3})([0-9]{2})", stripped)
        return match.expand(r"\1.\2.\3-\4") if match else stripped


def _check_digit(digits: str, start_weight: int) -> int:
    """DV do módulo 11 com pesos decrescentes a partir de ``start_weight``; resto < 2 dá 0."""
    rest = sum(int(d) * (start_weight - i) for i, d in enumerate(digits)) % 11
    return 0 if rest < 2 else 11 - rest


def _is_repeated(digits: str) -> bool:
    """Verdadeiro quando todos os caracteres de ``digits`` são iguais (000..., 111... etc.)."""
    return len(set(digits)) == 1
