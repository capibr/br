"""The IE rule of each state (internal).

:class:`~capibr.ie.Ie` checks the length, the prefix and that the digits are not all
the same before it calls a rule's ``check``, so ``check`` receives only digits of an
accepted length. It also receives the raw input, which São Paulo needs to tell a
rural producer (``P`` in front) from a commercial IE.
"""

from __future__ import annotations

from collections.abc import Callable, Sequence
from dataclasses import dataclass

from capibr.ie._state import TRIMMED


@dataclass(frozen=True)
class StateRule:
    """How one state writes its IE: the accepted lengths, the fixed leading digits and the check."""

    lengths: tuple[int, ...]
    prefix: str
    check: Callable[[str, str], bool]


def weighted_sum(digits: str, weights: Sequence[int]) -> int:
    """Sum of each leading digit of ``digits`` times its weight (one weight per digit)."""
    return sum(int(digits[i]) * weight for i, weight in enumerate(weights))


def weighted_digit_sum(digits: str, weights: Sequence[int]) -> int:
    """Like :func:`weighted_sum`, but adds the digits of each product (12 counts 1 + 2): MG."""
    products = (int(digits[i]) * weight for i, weight in enumerate(weights))
    return sum(product // 10 + product % 10 for product in products)


def descending(count: int) -> list[int]:
    """Weights ``count + 1`` down to 2, one per digit (8 digits: 9, 8, 7, 6, 5, 4, 3, 2)."""
    return [count + 1 - i for i in range(count)]


def cyclic(count: int, maximum: int) -> list[int]:
    """Weights 2 up to ``maximum`` read from the right, starting over at 2, one per digit.

    11 digits up to 9: 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2.
    """
    return [2 + (count - 1 - i) % (maximum - 1) for i in range(count)]


def mod11(total: int) -> int:
    """Module 11: a remainder of 0 or 1 gives 0, any other gives 11 minus the remainder."""
    rest = total % 11
    return 0 if rest < 2 else 11 - rest


def mod11_drop_ten(total: int) -> int:
    """11 minus the remainder by 11, dropping the ten (10 gives 0, 11 gives 1)."""
    return (11 - total % 11) % 10


def mod10(total: int) -> int:
    """Module 10: 10 minus the remainder, and 0 when the remainder is 0."""
    return (10 - total % 10) % 10


def ends_with(digits: str, *check_digits: int) -> bool:
    """True when ``digits`` ends with the given check digits, in order."""
    return digits.endswith("".join(str(d) for d in check_digits))


def last_mod11(digits: str, weights: Sequence[int]) -> bool:
    """One module 11 check digit at the end, over the digits before it with ``weights``."""
    return ends_with(digits, mod11(weighted_sum(digits, weights)))


def single_mod11(digits: str, *_: str) -> bool:
    """One module 11 check digit at the end, weights descending to 2."""
    return last_mod11(digits, descending(len(digits) - 1))


def ac_df(digits: str, *_: str) -> bool:
    """AC and DF: two module 11 check digits, weights 2 to 9 from the right."""
    return ends_with(
        digits,
        mod11(weighted_sum(digits, cyclic(11, 9))),
        mod11(weighted_sum(digits, cyclic(12, 9))),
    )


def al(digits: str, *_: str) -> bool:
    """AL: the weighted sum times 10, module 11, where 10 gives 0."""
    return ends_with(digits, weighted_sum(digits, descending(8)) * 10 % 11 % 10)


def ap(digits: str, *_: str) -> bool:
    """AP: module 11 with two constants that depend on the range of the first 8 digits.

    03000001 to 03017000 adds 5 to the sum; 03017001 to 03019022 adds 9 and turns a
    result of 11 into 1. Elsewhere nothing is added and 11 gives 0.
    """
    base = digits[:8]
    first = "03000001" <= base <= "03017000"
    second = "03017001" <= base <= "03019022"
    extra = 5 if first else 9 if second else 0
    dv = 11 - (weighted_sum(digits, descending(8)) + extra) % 11
    return ends_with(digits, int(second) if dv == 11 else dv % 10)


def ba(digits: str, *_: str) -> bool:
    """BA: 8 or 9 digits, two check digits; the second one is computed first.

    The first check digit is computed over the body plus the second. The first digit
    (8-digit IE) or the second (9-digit IE) picks the module: 6, 7 or 9 is module 11,
    anything else module 10. Source: SINTEGRA, roteiro de crítica da IE da Bahia.
    """
    length = len(digits)
    module = mod11 if digits[length - 8] in ("6", "7", "9") else mod10
    dv2 = module(weighted_sum(digits, descending(length - 2)))
    dv1 = module(weighted_sum(f"{digits[: length - 2]}{dv2}", descending(length - 1)))
    return ends_with(digits, dv1, dv2)


def go(digits: str, *_: str) -> bool:
    """GO: module 11, except that a remainder of 1 gives 1 for 10103105 to 10119997."""
    total = weighted_sum(digits, descending(8))
    special = total % 11 == 1 and "10103105" <= digits[:8] <= "10119997"
    return ends_with(digits, 1 if special else mod11(total))


MG_WEIGHTS: tuple[int, ...] = (1, 2, 1, 1, 2, 1, 2, 1, 2, 1, 2)
"""MG, first check digit: weights 1 and 2 alternating after a 0 is inserted after the third."""


def mg(digits: str, *_: str) -> bool:
    """MG: module 10 over the digits of the products, then module 11.

    The first check digit is module 10 over the digits of the products, with weights
    1 and 2 alternating over the first 11 digits after a 0 is inserted after the
    third (so the weights fall 1, 2, 1, then 1, 2, 1, 2, ...). The second is module
    11 over the first 12 digits, weights 2 to 11 from the right.
    """
    return ends_with(
        digits,
        mod10(weighted_digit_sum(digits, MG_WEIGHTS)),
        mod11(weighted_sum(digits, cyclic(12, 11))),
    )


PE_OLD_WEIGHTS: tuple[int, ...] = (5, 4, 3, 2, 1, 9, 8, 7, 6, 5, 4, 3, 2)
"""PE, 14-digit format (old CACEPE): weights 1 to 9 from the right, starting at 2."""


def pe(digits: str, *_: str) -> bool:
    """PE: 9 digits (eFisco) with two module 11 check digits, or the old 14 digits with one.

    In the old format a result above 9 drops the ten. Source: SINTEGRA, roteiro de
    crítica da IE de Pernambuco.
    """
    if len(digits) == 14:
        return ends_with(digits, mod11_drop_ten(weighted_sum(digits, PE_OLD_WEIGHTS)))
    return ends_with(
        digits,
        mod11(weighted_sum(digits, descending(7))),
        mod11(weighted_sum(digits, descending(8))),
    )


def pr(digits: str, *_: str) -> bool:
    """PR: two module 11 check digits, weights 2 to 7 from the right."""
    return ends_with(
        digits,
        mod11(weighted_sum(digits, cyclic(8, 7))),
        mod11(weighted_sum(digits, cyclic(9, 7))),
    )


def ro(digits: str, *_: str) -> bool:
    """RO: 14 digits with one module 11 check digit, or the old 9 digits.

    In the old format the check digit covers only digits 4 to 8 and a result of 10
    or 11 drops the ten.
    """
    if len(digits) == 14:
        return last_mod11(digits, cyclic(13, 9))
    return ends_with(digits, mod11_drop_ten(weighted_sum(digits[3:], descending(5))))


RR_WEIGHTS: tuple[int, ...] = (1, 2, 3, 4, 5, 6, 7, 8)
"""RR: weights 1 to 8."""


def rr(digits: str, *_: str) -> bool:
    """RR: the weighted sum (weights 1 to 8) module 9."""
    return ends_with(digits, weighted_sum(digits, RR_WEIGHTS) % 9)


SP_WEIGHTS: tuple[int, ...] = (1, 3, 4, 5, 6, 7, 8, 10)
"""SP, first check digit: weights over the first 8 digits."""


def sp_digit(total: int) -> int:
    """SP: the remainder of the sum by 11 is the check digit, and 10 gives 0."""
    return total % 11 % 10


def sp(digits: str, raw: str) -> bool:
    """SP: 12 digits, with one or two check digits.

    The ninth is a check digit over the first 8; a commercial IE has a second one at
    the end, over the first 11. A rural producer's IE starts with ``P`` (any case,
    after the characters PHP's trim() removes) and has only the first.
    """
    first = digits[8] == str(sp_digit(weighted_sum(digits, SP_WEIGHTS)))
    if raw.strip(TRIMMED)[:1] in ("P", "p"):
        return first
    return first and ends_with(digits, sp_digit(weighted_sum(digits, cyclic(11, 10))))


def to(digits: str, *_: str) -> bool:
    """TO: 9 digits with one module 11 check digit, or 11 digits with a type code.

    In the 11-digit format the third and fourth digits are a type code (01, 02, 03 or
    99) left out of the calculation.
    """
    if len(digits) == 9:
        return single_mod11(digits)
    return digits[2:4] in ("01", "02", "03", "99") and last_mod11(
        digits[:2] + digits[4:], descending(8)
    )


def rj(digits: str, *_: str) -> bool:
    """RJ: one module 11 check digit, weights 2 to 7 from the right."""
    return last_mod11(digits, cyclic(7, 7))


def rs(digits: str, *_: str) -> bool:
    """RS: module 11 over the first 9 digits, weights 2, 9, 8, 7, 6, 5, 4, 3, 2."""
    return last_mod11(digits, cyclic(9, 9))


def mt(digits: str, *_: str) -> bool:
    """MT: one module 11 check digit, weights 2 to 9 from the right."""
    return last_mod11(digits, cyclic(10, 9))


RULES: dict[str, StateRule] = {
    "RO": StateRule((9, 14), "", ro),
    "AC": StateRule((13,), "01", ac_df),
    "AM": StateRule((9,), "04", single_mod11),
    "RR": StateRule((9,), "", rr),
    "PA": StateRule((9,), "15", single_mod11),
    "AP": StateRule((9,), "03", ap),
    "TO": StateRule((9, 11), "", to),
    "MA": StateRule((9,), "12", single_mod11),
    "PI": StateRule((9,), "", single_mod11),
    "CE": StateRule((9,), "", single_mod11),
    "RN": StateRule((9, 10), "20", single_mod11),
    "PB": StateRule((9,), "", single_mod11),
    "PE": StateRule((9, 14), "", pe),
    "AL": StateRule((9,), "24", al),
    "SE": StateRule((9,), "", single_mod11),
    "BA": StateRule((8, 9), "", ba),
    "MG": StateRule((13,), "", mg),
    "ES": StateRule((9,), "", single_mod11),
    "RJ": StateRule((8,), "", rj),
    "SP": StateRule((12,), "", sp),
    "PR": StateRule((10,), "", pr),
    "SC": StateRule((9,), "", single_mod11),
    "RS": StateRule((10,), "", rs),
    "MS": StateRule((9,), "28", single_mod11),
    "MT": StateRule((11,), "", mt),
    "GO": StateRule((9,), "", go),
    "DF": StateRule((13,), "07", ac_df),
}
"""The rule of every state, by UF."""
