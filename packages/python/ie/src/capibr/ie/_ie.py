"""The IE validator."""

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
    """Validates Brazilian IE (Inscrição Estadual) numbers, with the rule of each of the 27 states.

    The state picks the rule: the number of digits, the fixed leading digits some
    states require, and the check digits. A number that fails any of them is
    ``bad_check_digit``; a state that is not a Brazilian UF raises
    :class:`InvalidStateRuleError` (reason ``unknown_uf``).
    """

    def __init__(self, value: str, state: StateInput) -> None:
        """Keeps ``value`` as typed and resolves ``state``.

        ``value`` is the IE, masked or not (São Paulo's rural producer IE keeps its
        leading ``P``). ``state`` is the IBGE code (``35``, ``StateEnum.SP``, ``'35'``)
        or the UF abbreviation in any case (``'SP'``, ``'sp'``). Raises
        :class:`InvalidStateRuleError` when the state is not a Brazilian UF.
        """
        super().__init__(value)
        uf = resolve_uf(state)
        if uf is None:
            raise InvalidStateRuleError("ie", self._sanitize(self._raw))
        self._uf = uf

    @staticmethod
    def generate(state: StateInput) -> str:
        """Generates a valid IE for the given state, unmasked.

        Draws numbers of one of the state's lengths, with its fixed leading digits,
        until one passes validation. Meant for test data, not a hot path. Raises
        :class:`InvalidStateRuleError` when the state is not a Brazilian UF.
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
        """The UF is known upfront (it picks the rule), so it is echoed back as metadata."""
        return DocumentMeta(uf=self._uf)
