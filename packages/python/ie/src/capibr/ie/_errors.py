"""A exceção lançada para um estado que não é uma UF do Brasil."""

from __future__ import annotations

from capibr.core import ReasonCode, ValidationError


class InvalidStateRuleError(ValidationError):
    """Lançada por :class:`Ie` (construtor e ``generate()``) para um estado que não é UF.

    Traz sempre o motivo ``unknown_uf``. Estende :class:`ValidationError`, então um
    único ``except`` a trata junto com os outros erros de validação. É a
    ``InvalidStateRuleException`` dos pacotes TypeScript e PHP, e esse nome é exportado
    como apelido.
    """

    def __init__(self, document: str = "ie", normalized: str = "") -> None:
        super().__init__(document, ReasonCode.UNKNOWN_UF, normalized)


InvalidStateRuleException = InvalidStateRuleError
"""O nome usado pelos pacotes TypeScript e PHP."""
