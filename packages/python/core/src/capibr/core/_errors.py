"""Exceções lançadas pelos validadores da Capibr."""

from __future__ import annotations

from capibr.core._reason import ReasonCode


class ValidationError(ValueError):
    """Exceção raiz de todos os erros de validação.

    Capture-a para tratar qualquer falha de um validador da Capibr. Ela traz o
    contexto estruturado (o tipo de documento, o :class:`ReasonCode` legível por
    máquina e a entrada normalizada), para que quem chama decida pelo código em vez
    de interpretar a mensagem. É a ``ValidationException`` dos pacotes TypeScript e
    PHP, e esse nome é exportado como apelido.
    """

    def __init__(self, document: str, reason: ReasonCode, normalized: str) -> None:
        super().__init__(f"{document}: {reason.value}")
        self.document = document
        self.reason = reason
        self.normalized = normalized


ValidationException = ValidationError
"""O nome usado pelos pacotes TypeScript e PHP."""
