"""O validador de IE."""

from __future__ import annotations

from capibr.core import (
    AbstractValidatableDocument,
    DocumentMeta,
    ReasonCode,
    random_digits,
    random_int,
)
from capibr.ie._errors import InvalidStateRuleError
from capibr.ie._rules import RULES
from capibr.ie._state import StateInput, resolve_uf


class Ie(AbstractValidatableDocument):
    """Valida números de IE (Inscrição Estadual) com a regra de cada um dos 27 estados.

    O estado escolhe a regra: a quantidade de dígitos, os dígitos iniciais fixos que
    alguns estados exigem e os dígitos verificadores. Um número que falha em qualquer
    um deles é ``bad_check_digit``; um estado que não é UF do Brasil lança
    :class:`InvalidStateRuleError` (motivo ``unknown_uf``).
    """

    def __init__(self, value: str, state: StateInput) -> None:
        """Guarda ``value`` como foi recebido e resolve ``state``.

        ``value`` é a IE, com máscara ou sem (a IE de produtor rural de São Paulo
        mantém o ``P`` inicial). ``state`` é o código do IBGE (``35``,
        ``StateEnum.SP``, ``'35'``) ou a sigla da UF em qualquer caixa (``'SP'``,
        ``'sp'``). Lança :class:`InvalidStateRuleError` quando o estado não é uma UF do
        Brasil.
        """
        super().__init__(value)
        uf = resolve_uf(state)
        if uf is None:
            raise InvalidStateRuleError("ie", self._sanitize(self._raw))
        self._uf = uf

    @staticmethod
    def generate(state: StateInput) -> str:
        """Gera uma IE válida do estado dado, sem máscara.

        Sorteia números de um dos tamanhos do estado, com os seus dígitos iniciais
        fixos, até um passar na validação. Feito para dados de teste, não para trechos
        de desempenho crítico. Lança :class:`InvalidStateRuleError` quando o estado não
        é uma UF do Brasil.
        """
        uf = resolve_uf(state)
        if uf is None:
            raise InvalidStateRuleError()
        rule = RULES[uf]
        while True:
            length = rule.lengths[random_int(0, len(rule.lengths) - 1)]
            candidate = random_digits(length, rule.prefix)
            if Ie(candidate, uf).is_valid():
                return candidate

    def _document_name(self) -> str:
        return "ie"

    def _do_validate(self) -> ReasonCode | None:
        digits = self._sanitize(self._raw)
        rule = RULES[self._uf]
        valid = (
            len(digits) in rule.lengths
            and digits.startswith(rule.prefix)
            and len(set(digits)) > 1
            and rule.check(digits, self._raw)
        )
        return None if valid else ReasonCode.BAD_CHECK_DIGIT

    def _extract_meta(self, normalized: str) -> DocumentMeta:
        """A UF já é conhecida de antemão (ela escolhe a regra), então volta como metadado."""
        return DocumentMeta(uf=self._uf)
