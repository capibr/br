"""O validador de CNPJ, numérico e alfanumérico."""

from __future__ import annotations

import re
import string

from capibr.core import (
    AbstractValidatableDocument,
    DocumentMeta,
    ReasonCode,
    random_digits,
    random_int,
)

ALPHABET = string.digits + string.ascii_uppercase
"""Caracteres da base do CNPJ alfanumérico, na ordem em que o gerador os sorteia."""


class Cnpj(AbstractValidatableDocument):
    """Valida números de CNPJ (Cadastro Nacional da Pessoa Jurídica).

    Aceita o CNPJ numérico e o alfanumérico que a Receita Federal emite a partir de
    julho de 2026: as 12 primeiras posições podem ser dígitos ou letras A-Z e as duas
    últimas (os dígitos verificadores) são sempre dígitos. Os dois usam o mesmo
    módulo 11, com cada caractere valendo o seu código ASCII menos 48 ('0'-'9' valem
    0-9, 'A'-'Z' valem 17-42). Use como objeto (``Cnpj(value).validate()``, com listas
    de permissão e de bloqueio) ou pelas funções do módulo, que espelham as do
    TypeScript.
    """

    @staticmethod
    def generate(*, formatted: bool = False, alphanumeric: bool = False) -> str:
        """Gera um CNPJ válido.

        ``formatted`` devolve com máscara (00.000.000/0000-00). ``alphanumeric`` sorteia
        as 12 primeiras posições entre 0-9 e A-Z, com pelo menos uma letra; sem ele, são
        só dígitos (nunca um mesmo dígito repetido doze vezes).
        """
        base = _random_base(alphanumeric=alphanumeric)
        while not re.search("[A-Z]", base) if alphanumeric else _is_repeated(base):
            base = _random_base(alphanumeric=alphanumeric)

        dv1 = _check_digit(base)
        value = f"{base}{dv1}{_check_digit(f'{base}{dv1}')}"

        return Cnpj(value).format() if formatted else value

    def _document_name(self) -> str:
        return "cnpj"

    def _sanitize(self, value: str) -> str:
        """Remove os separadores e passa as letras ASCII para maiúsculas.

        O CNPJ mantém letras, então não basta ficar só com os dígitos: remove espaço em
        branco ASCII, '.', '/' e '-' e passa a-z para maiúsculas (``str.upper()`` também
        mudaria letras como 'é' e 'ß', que o TypeScript e o PHP mantêm). Qualquer outro
        caractere fica, para que a validação o aponte como ``invalid_format``.
        """
        stripped = re.sub(r"[\t\n\v\f\r ./-]", "", value)
        return stripped.translate(str.maketrans(string.ascii_lowercase, string.ascii_uppercase))

    def _do_validate(self) -> ReasonCode | None:
        value = self._sanitize(self._raw)

        # O CNPJ tem 14 caracteres, contados em bytes UTF-8 como fazem o strlen() do PHP e
        # o TextEncoder do TypeScript (um surrogate solto conta 3, como o U+FFFD dele).
        if len(value.encode("utf-8", "surrogatepass")) != 14:
            return ReasonCode.WRONG_LENGTH

        # As 12 primeiras posições são [0-9A-Z]; os DVs (13 e 14) são dígitos.
        if not re.fullmatch("[0-9A-Z]{12}[0-9]{2}", value):
            return ReasonCode.INVALID_FORMAT

        # A Receita Federal reserva as sequências de 14 dígitos iguais (00.000.000/0000-00
        # etc.). Os DVs são dígitos, então só um valor todo numérico repete um caractere.
        if _is_repeated(value):
            return ReasonCode.KNOWN_INVALID

        dv1 = _check_digit(value[:12])
        dv2 = _check_digit(value[:12] + str(dv1))

        return None if value[12:] == f"{dv1}{dv2}" else ReasonCode.BAD_CHECK_DIGIT

    def _extract_meta(self, normalized: str) -> DocumentMeta:
        """Matriz (número de ordem 0001 nas posições 9 a 12) e se o CNPJ é alfanumérico."""
        return DocumentMeta(
            is_head_office=normalized[8:12] == "0001",
            is_alphanumeric=re.search("[A-Z]", normalized) is not None,
        )

    def _mask(self, stripped: str) -> str:
        """Máscara canônica XX.XXX.XXX/XXXX-00, com letras permitidas nas 12 primeiras posições."""
        match = re.fullmatch(
            "([0-9A-Z]{2})([0-9A-Z]{3})([0-9A-Z]{3})([0-9A-Z]{4})([0-9]{2})", stripped
        )
        return match.expand(r"\1.\2.\3/\4-\5") if match else stripped


def _random_base(*, alphanumeric: bool) -> str:
    """Doze dígitos, ou doze caracteres sorteados entre 0-9 e A-Z."""
    if not alphanumeric:
        return random_digits(12)
    return "".join(ALPHABET[random_int(0, len(ALPHABET) - 1)] for _ in range(12))


def _check_digit(chars: str) -> int:
    """DV do módulo 11 sobre ``chars``.

    Os pesos vão de 2 a 9 a partir do caractere mais à direita e recomeçam em 2 (no
    DV1, sobre 12 caracteres: 5 4 3 2 9 8 7 6 5 4 3 2). Resto menor que 2 dá 0; senão,
    11 - resto.
    """
    total = sum((ord(c) - 48) * (2 + i % 8) for i, c in enumerate(reversed(chars)))
    rest = total % 11
    return 0 if rest < 2 else 11 - rest


def _is_repeated(value: str) -> bool:
    """Verdadeiro quando todos os caracteres de ``value`` são iguais (000..., 111... etc.)."""
    return len(set(value)) == 1
