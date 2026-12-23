"""O validador de RG (carteira de identidade) e CIN."""

from __future__ import annotations

import re
import string
from dataclasses import dataclass
from typing import Literal

from capibr.core import AbstractValidatableDocument, DocumentMeta, ReasonCode, random_digits
from capibr.cpf import Cpf

RgType = Literal["rg", "cin"]
"""``cin`` para a Carteira de Identidade Nacional (número do CPF); ``rg`` nos outros casos."""

UFS: tuple[str, ...] = (
    *("AC", "AL", "AM", "AP", "BA", "CE", "DF", "ES", "GO", "MA", "MG", "MS", "MT", "PA"),
    *("PB", "PE", "PI", "PR", "RJ", "RN", "RO", "RR", "RS", "SC", "SE", "SP", "TO"),
)
"""As 27 unidades federativas."""

ASCII_UPPER = str.maketrans(string.ascii_lowercase, string.ascii_uppercase)
"""Passa para maiúsculas só as letras ASCII, como o strtoupper() do PHP."""

WHITESPACE = re.compile(r"[\t\n\v\f\r ]")
"""Espaço em branco ASCII."""

SEPARATORS = re.compile(r"[\t\n\v\f\r ./-]")
"""O que o RG descarta: espaço em branco ASCII, pontos, hífens e barras."""

SHAPE = re.compile("[0-9]*X?")
"""Dígitos, terminando opcionalmente em X."""


@dataclass(frozen=True)
class RgInfo:
    """O que um número válido é, e se os seus dígitos verificadores foram conferidos.

    Espelha a interface ``RgInfo`` do TypeScript e a classe ``RgInfo`` do PHP;
    :meth:`to_dict` dá as chaves das outras linguagens (e de ``spec/``).
    """

    type: RgType
    """``cin`` para a Carteira de Identidade Nacional (número do CPF); ``rg`` nos outros casos."""

    uf: str | None
    """O estado passado em ``uf``, ou None."""

    checked: bool
    """Verdadeiro quando os dígitos verificadores foram conferidos (a CIN, pela regra do CPF).

    Falso no RG: nenhum estado publica uma regra de dígito verificador que se possa
    confirmar numa fonte oficial, então só o formato do número é conferido.
    """

    def to_dict(self) -> dict[str, str | bool | None]:
        """Os campos como dados simples, no formato do objeto TypeScript."""
        return {"type": self.type, "uf": self.uf, "checked": self.checked}


class Rg(AbstractValidatableDocument):
    """Valida o número do RG (carteira de identidade) e da Carteira de Identidade Nacional.

    O número da CIN é o CPF. Cada estado numera os seus RGs (a Lei 7.116/1983 deixa o
    número a cargo do órgão emissor), e nenhum estado publica uma regra de dígito
    verificador que se possa confirmar numa fonte oficial. Por isso o RG é conferido só
    pelo formato: dígitos, terminando opcionalmente em ``X``, de 5 a 14 caracteres
    depois de descartar os separadores. Com ``cin=True`` o número é um CPF e os seus
    dígitos verificadores são conferidos.

    ``uf`` é o estado emissor (sigla da UF, em qualquer caixa, com espaço em branco ASCII
    permitido), devolvido em ``meta.uf``; um valor que não é estado faz o número dar
    ``unknown_uf``.
    """

    def __init__(self, value: str, *, uf: str | None = None, cin: bool = False) -> None:
        """Guarda ``value`` como foi recebido, com o estado emissor e o tipo de número."""
        super().__init__(value)
        code = WHITESPACE.sub("", uf).translate(ASCII_UPPER) if isinstance(uf, str) else None
        # Um estado desconhecido reprova a validação, então nunca chega a meta.
        self._uf_unknown = code is not None and code not in UFS
        self._uf = code
        self._cin = cin is True

    @staticmethod
    def generate(*, cin: bool = False, formatted: bool = False) -> str:
        """Gera um número para dados de teste.

        Um CPF quando ``cin`` é verdadeiro (com a máscara do CPF, 000.000.000-00, se
        ``formatted``); senão, 9 dígitos sorteados (o formato de um RG; nenhum dígito
        verificador estadual é calculado, já que nenhum pôde ser confirmado).
        """
        return Cpf.generate(formatted=formatted) if cin is True else random_digits(9)

    def _document_name(self) -> str:
        return "rg"

    def _sanitize(self, value: str) -> str:
        """A CIN fica só com os dígitos do CPF.

        O RG descarta espaço em branco ASCII, pontos, hífens e barras e passa as letras
        ASCII para maiúsculas; qualquer outro caractere fica, para que a validação o
        aponte como ``invalid_format``.
        """
        if self._cin:
            return re.sub("[^0-9]", "", value)
        return SEPARATORS.sub("", value).translate(ASCII_UPPER)

    def _do_validate(self) -> ReasonCode | None:
        reason = Cpf(self._raw).validate().reason if self._cin else self._shape_reason()
        if reason is not None:
            return reason
        return ReasonCode.UNKNOWN_UF if self._uf_unknown else None

    def _shape_reason(self) -> ReasonCode | None:
        """Dígitos, terminando opcionalmente em X, de 5 a 14 caracteres."""
        value = self._sanitize(self._raw)
        if not SHAPE.fullmatch(value):
            return ReasonCode.INVALID_FORMAT
        return ReasonCode.WRONG_LENGTH if len(value) < 5 or len(value) > 14 else None

    def _extract_meta(self, normalized: str) -> DocumentMeta:
        """O estado informado e o tipo de número (``rg`` ou ``cin``)."""
        return DocumentMeta(uf=self._uf, type=self._type())

    def _mask(self, stripped: str) -> str:
        """A CIN usa a máscara do CPF (000.000.000-00); o RG não tem máscara nacional."""
        return Cpf(stripped).format() if self._cin else stripped

    def info(self) -> RgInfo | None:
        """Tipo, estado e se os dígitos verificadores foram conferidos, num número válido.

        None quando ele não é válido ou só foi aceito pela lista de permissão.
        """
        meta = self.validate().meta
        return None if meta is None else RgInfo(self._type(), meta.uf, self._cin)

    def _type(self) -> RgType:
        """``cin`` ou ``rg``."""
        return "cin" if self._cin else "rg"
