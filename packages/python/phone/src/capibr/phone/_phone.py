"""O validador de números de telefone, pelo plano de numeração da Anatel."""

from __future__ import annotations

import re
from dataclasses import dataclass
from typing import Literal

from capibr.core import (
    AbstractValidatableDocument,
    DocumentMeta,
    ReasonCode,
    ValidationError,
    random_digits,
    random_int,
)
from capibr.ddd import all as all_ddds
from capibr.ddd import info as ddd_info
from capibr.telefone._short_codes import SHORT_CODES

ShortCodeType = Literal["emergency", "public_utility"]
"""Tipo de um código curto designado (código de acesso a Serviço de Utilidade Pública)."""

TelefoneType = Literal[
    "landline",
    "mobile",
    "satellite",
    "shared_cost",
    "donation",
    "toll_free",
    "premium_rate",
    "emergency",
    "public_utility",
]
"""Tipo de um número de telefone brasileiro, pelo plano de numeração da Anatel.

- ``landline``: código de usuário de 8 dígitos começando com 2 a 6 (telefonia fixa e
  serviço multimídia).
- ``mobile``: código de usuário de 9 dígitos começando com 7, 8 ou 9 (Serviço Móvel
  Pessoal).
- ``satellite``: código de usuário de 9 dígitos começando com 700 (Serviço Móvel Global
  por Satélite).
- ``shared_cost`` (0300, 0303), ``donation`` (0500), ``toll_free`` (0800),
  ``premium_rate`` (0900): números não geográficos.
- ``emergency``, ``public_utility``: códigos curtos designados, como 190 e 192.
"""

NON_GEOGRAPHIC: dict[str, TelefoneType] = {
    "300": "shared_cost",
    "303": "shared_cost",
    "500": "donation",
    "800": "toll_free",
    "900": "premium_rate",
}
"""Séries dos códigos não geográficos (Código Não Geográfico, 10 dígitos depois do prefixo 0).

Resolução Anatel 749/2022, art. 18.
"""

SEPARATORS = re.compile(r"[\t\n\v\f\r ().-]")
"""O que o número descarta: espaço em branco ASCII, pontos, hífens e parênteses."""

AREA_CODE_TYPES: tuple[TelefoneType, ...] = ("landline", "mobile", "satellite")
"""Os tipos de número que têm DDD."""

LANDLINE = re.compile(r"([1-9][0-9])([0-9]{4})([0-9]{4})")
"""DDD e código de usuário de 8 dígitos, divididos nos grupos da máscara nacional."""

MOBILE = re.compile(r"([1-9][0-9])([0-9]{5})([0-9]{4})")
"""DDD e código de usuário de 9 dígitos, divididos nos grupos da máscara nacional."""

NON_GEOGRAPHIC_MASK = re.compile(r"(0[0-9]{3})([0-9]{3})([0-9]{4})")
"""Um número não geográfico, dividido nos grupos da sua máscara."""


@dataclass(frozen=True)
class TelefoneInfo:
    """O que um número válido é: o seu tipo e, quando tem DDD, o DDD e o estado.

    Espelha a interface ``TelefoneInfo`` do TypeScript e a classe ``TelefoneInfo`` do PHP;
    :meth:`to_dict` dá as chaves das outras linguagens (e de ``spec/``).
    """

    type: TelefoneType
    """O tipo do número."""

    ddd: str | None
    """O DDD de dois dígitos (Código Nacional), ou None nos números sem DDD."""

    uf: str | None
    """O estado a que o DDD pertence, ou None nos números sem DDD."""

    def to_dict(self) -> dict[str, str | None]:
        """Os campos como dados simples, no formato do objeto TypeScript."""
        return {"type": self.type, "ddd": self.ddd, "uf": self.uf}


class Telefone(AbstractValidatableDocument):
    """Valida telefones brasileiros pelo plano de numeração da Anatel (Resolução 749/2022).

    Números com DDD (fixo, celular, satélite), números não geográficos (0300, 0303, 0500,
    0800, 0900) e códigos curtos designados (190, 192 e outros). A entrada pode trazer o
    código do país (``+55``), o prefixo nacional ``0``, um código de seleção de
    prestadora (``0 21 11 ...``), espaço em branco ASCII, pontos, hífens e parênteses.
    """

    @staticmethod
    def generate(
        telefone_type: TelefoneType = "mobile",
        ddd: str | int | None = None,
        *,
        formatted: bool = False,
    ) -> str:
        """Gera um número válido do tipo dado, para dados de teste.

        Os celulares começam com 9 e os fixos com 2 a 5, as faixas em uso; o plano também
        reserva 7 e 8 (celular) e 6 (fixo) para uso futuro. ``ddd`` é o DDD dos números
        fixos, celulares e de satélite (sorteado quando None; os outros tipos o ignoram).
        ``formatted`` devolve a forma nacional. Lança :class:`ValidationError` (motivo
        ``unknown_uf``) quando ``ddd`` não é um Código Nacional em vigor, e
        :class:`ValueError` quando ``telefone_type`` não é um :data:`TelefoneType`.
        """
        value = _draw(telefone_type, ddd)
        return Telefone(value).format() if formatted else value

    def _document_name(self) -> str:
        return "telefone"

    def _sanitize(self, value: str) -> str:
        """Leva o número à forma nacional.

        Descarta espaço em branco ASCII, pontos, hífens e parênteses, depois o código do
        país (``+55``, ou ``55`` antes de 10 ou 11 dígitos), o prefixo nacional ``0`` com
        um código de seleção de prestadora (``0`` + 2 dígitos antes de 10 ou 11 dígitos)
        ou sozinho (antes de 10 ou 11 dígitos). Um número não geográfico mantém o seu
        ``0``. Qualquer outro caractere fica, para que a validação o aponte como
        ``invalid_format``.
        """
        s = SEPARATORS.sub("", value)
        if s.startswith("+55"):
            return s[3:]
        if re.fullmatch("55[0-9]{10,11}", s):
            return s[2:]
        if re.fullmatch("0[1-9]{2}[0-9]{10,11}", s):
            return s[3:]
        if re.fullmatch("0[0-9]{10,11}", s) and not _is_non_geographic(s):
            return s[1:]
        return s

    def _do_validate(self) -> ReasonCode | None:
        n = self._sanitize(self._raw)

        if re.search("[^0-9]", n):
            return ReasonCode.INVALID_FORMAT

        # Códigos curtos: 3 dígitos (art. 13), alguns com dígitos de extensão (art. 14, § 3).
        if 3 <= len(n) <= 5:
            return None if n in SHORT_CODES else ReasonCode.INVALID_FORMAT

        # Um número que ainda começa com 0 só pode ser não geográfico (art. 18).
        if n.startswith("0"):
            return None if _is_non_geographic(n) else ReasonCode.WRONG_LENGTH

        # DDD + código de usuário de 8 dígitos começando com 2 a 6 (art. 11), ou + código
        # de usuário de 9 dígitos começando com 7, 8 ou 9 (art. 12).
        first = {10: "[2-6]", 11: "[7-9]"}.get(len(n))
        if first is None:
            return ReasonCode.WRONG_LENGTH
        if not re.match(first, n[2:]):
            return ReasonCode.INVALID_FORMAT

        return ReasonCode.UNKNOWN_UF if ddd_info(n[:2]) is None else None

    def _extract_meta(self, normalized: str) -> DocumentMeta:
        """O tipo de um número válido e o estado do seu DDD, quando ele tem um."""
        telefone_type = _type_of(normalized)
        return DocumentMeta(type=telefone_type, uf=_uf_of(normalized, telefone_type))

    def info(self) -> TelefoneInfo | None:
        """Tipo, DDD e estado de um número válido.

        None quando o número não é válido ou só foi aceito pela lista de permissão (o que
        não prova nada sobre o seu formato).
        """
        result = self.validate()
        if result.meta is None:
            return None
        telefone_type = _type_of(result.normalized)
        has_area_code = telefone_type in AREA_CODE_TYPES
        return TelefoneInfo(
            type=telefone_type,
            ddd=result.normalized[:2] if has_area_code else None,
            uf=result.meta.uf,
        )

    def format_e164(self) -> str:
        """O número na forma E.164 (``+5511987654321``) quando ele tem DDD.

        Qualquer outro valor volta como :meth:`strip` o dá (sem validar).
        """
        n = self.strip()
        return f"+55{n}" if re.fullmatch("[1-9][0-9]{9,10}", n) else n

    def _mask(self, stripped: str) -> str:
        """Forma nacional: ``(11) 2345-6789``, ``(11) 98765-4321``, ``0800 123 4567``.

        Um código curto ou um valor que não cabe em nenhuma máscara volta como
        :meth:`strip` o dá.
        """
        for pattern, template in (
            (LANDLINE, r"(\1) \2-\3"),
            (MOBILE, r"(\1) \2-\3"),
            (NON_GEOGRAPHIC_MASK, r"\1 \2 \3"),
        ):
            match = pattern.fullmatch(stripped)
            if match:
                return match.expand(template)
        return stripped


def _draw(telefone_type: TelefoneType, ddd: str | int | None) -> str:
    """Um número sorteado do tipo dado."""
    short_codes = [code for code, kind in SHORT_CODES.items() if kind == telefone_type]
    if short_codes:
        return short_codes[random_int(0, len(short_codes) - 1)]

    series = [code for code, kind in NON_GEOGRAPHIC.items() if kind == telefone_type]
    if series:
        return f"0{series[random_int(0, len(series) - 1)]}{random_digits(7)}"

    if telefone_type not in AREA_CODE_TYPES:
        raise ValueError(f"telefone: unknown type {telefone_type!r}")

    area = _area_code(ddd)
    if telefone_type == "mobile":
        return f"{area}9{random_digits(8)}"
    if telefone_type == "landline":
        return f"{area}{random_int(2, 5)}{random_digits(7)}"
    return f"{area}700{random_digits(6)}"


def _area_code(ddd: str | int | None) -> str:
    """O DDD dado, conferido, ou um DDD em vigor sorteado."""
    if ddd is None:
        codes = all_ddds()
        return codes[random_int(0, len(codes) - 1)].ddd
    entry = ddd_info(ddd)
    if entry is None:
        raise ValidationError("telefone", ReasonCode.UNKNOWN_UF, str(ddd))
    return entry.ddd


def _is_non_geographic(value: str) -> bool:
    """Verdadeiro para 0 + uma das séries não geográficas + 7 dígitos."""
    return re.fullmatch("0[0-9]{10}", value) is not None and value[1:4] in NON_GEOGRAPHIC


def _type_of(n: str) -> TelefoneType:
    """O tipo de um número válido.

    Um número com DDD nunca casa uma série não geográfica nas posições 2 a 4: o código
    de usuário começa com 2 a 9, e toda série tem um 0 no meio.
    """
    if n in SHORT_CODES:
        return SHORT_CODES[n]
    if n[1:4] in NON_GEOGRAPHIC:
        return NON_GEOGRAPHIC[n[1:4]]
    if len(n) == 10:
        return "landline"
    return "satellite" if n.startswith("700", 2) else "mobile"


def _uf_of(normalized: str, telefone_type: TelefoneType) -> str | None:
    """O estado do DDD de um número válido que tem DDD; senão, None."""
    if telefone_type not in AREA_CODE_TYPES:
        return None
    entry = ddd_info(normalized[:2])
    # Um número válido com DDD tem um DDD em vigor.
    assert entry is not None
    return entry.uf
