"""The value object of one Código Nacional."""

from __future__ import annotations

from dataclasses import dataclass


@dataclass(frozen=True)
class DddInfo:
    """One Código Nacional (DDD) of Anatel's numbering plan.

    Mirrors the TypeScript ``DddInfo`` interface and the PHP ``DddInfo`` class, with
    tuples for the lists so that the embedded table cannot change; :meth:`to_dict` gives
    the keys and lists the other languages (and ``spec/``) use.
    """

    ddd: str
    """The two-digit code, e.g. ``'11'``."""

    uf: str
    """The state (UF) the code belongs to, e.g. ``'SP'``."""

    ufs: tuple[str, ...]
    """Every state with a municipality under the code in Anatel's table.

    Usually just ``uf``; ``'61'`` also covers municipalities of Goiás around Brasília.
    """

    cities: tuple[str, ...]
    """Municipalities under the code, as read in Anatel's tables.

    The state capital first when the code covers it, then other large or regional seats.
    Not a full list.
    """

    def to_dict(self) -> dict[str, str | list[str]]:
        """The fields as plain data, with lists, shaped like the TypeScript object."""
        return {
            "ddd": self.ddd,
            "uf": self.uf,
            "ufs": list(self.ufs),
            "cities": list(self.cities),
        }
