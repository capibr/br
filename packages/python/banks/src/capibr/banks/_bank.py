"""O objeto de valor de um participante do STR."""

from __future__ import annotations

from dataclasses import dataclass
from datetime import date


@dataclass(frozen=True)
class Bank:
    """Um participante do STR (Sistema de Transferência de Reservas), pela lista do Banco Central.

    Espelha a interface ``Bank`` do TypeScript e a classe ``Bank`` do PHP, com nomes em
    snake_case e a data como :class:`datetime.date`; :meth:`to_dict` dá as chaves em camelCase
    e a data ``AAAA-MM-DD`` das outras linguagens (e de ``spec/``).
    """

    ispb: str
    """O ISPB de 8 dígitos, o identificador do participante no sistema de pagamentos."""

    short_name: str
    """O nome reduzido, como a lista o traz (``'BCO DO BRASIL S.A.'``)."""

    code: str | None
    """O código de três dígitos (o antigo código COMPE, ``'001'``), ou None sem ele.

    Os sistemas do Banco Central e as câmaras (Selic, CIP, B3) não têm código: a lista os marca
    com ``n/a`` ou ``0``.
    """

    compe: bool
    """Verdadeiro quando o participante está na Compe."""

    main_access: str
    """O acesso principal ao STR: ``'RSFN'`` ou ``'Internet'``."""

    full_name: str
    """O nome completo, como a lista o traz."""

    start_date: date
    """O início da operação."""

    def to_dict(self) -> dict[str, str | bool | None]:
        """Os campos como dados simples, no formato do objeto TypeScript."""
        return {
            "ispb": self.ispb,
            "shortName": self.short_name,
            "code": self.code,
            "compe": self.compe,
            "mainAccess": self.main_access,
            "fullName": self.full_name,
            "startDate": self.start_date.isoformat(),
        }
