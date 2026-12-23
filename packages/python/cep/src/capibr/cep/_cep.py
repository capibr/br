"""O validador de CEP."""

from __future__ import annotations

import re

from capibr.core import AbstractValidatableDocument, ReasonCode, random_digits


class Cep(AbstractValidatableDocument):
    """Valida números de CEP (Código de Endereçamento Postal).

    Só o formato: um CEP é válido quando sobram exatamente 8 dígitos depois de remover
    todos os outros caracteres. Não há dígito verificador. Use como objeto
    (``Cep(value).validate()``, com listas de permissão e de bloqueio) ou pelas funções
    do módulo, que espelham as do TypeScript.
    """

    @staticmethod
    def generate(*, formatted: bool = False) -> str:
        """Gera um CEP válido (8 dígitos sorteados), com máscara (00000-000) se ``formatted``."""
        value = random_digits(8)
        return Cep(value).format() if formatted else value

    def _document_name(self) -> str:
        return "cep"

    def _do_validate(self) -> ReasonCode | None:
        # O CEP tem 8 dígitos. Aqui só se confere o formato: faixas e localidades ficam
        # com a aplicação que usa o pacote, já que os Correios (ECT) podem criar faixas
        # novas depois desta versão.
        return None if len(self._sanitize(self._raw)) == 8 else ReasonCode.WRONG_LENGTH

    def _mask(self, stripped: str) -> str:
        """Máscara canônica do CEP: 00000-000."""
        match = re.fullmatch(r"([0-9]{5})([0-9]{3})", stripped)
        return match.expand(r"\1-\2") if match else stripped
