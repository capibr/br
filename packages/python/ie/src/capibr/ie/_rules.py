"""A regra de IE de cada estado (interno).

:class:`~capibr.ie.Ie` confere o tamanho, o prefixo e que os dígitos não são todos
iguais antes de chamar o ``check`` da regra, então ``check`` recebe só dígitos de um
tamanho aceito. Recebe também a entrada original, de que São Paulo precisa para
distinguir o produtor rural (``P`` na frente) da IE comercial.
"""

from __future__ import annotations

from collections.abc import Callable, Sequence
from dataclasses import dataclass

from capibr.ie._state import TRIMMED


@dataclass(frozen=True)
class StateRule:
    """Como um estado escreve a IE: os tamanhos aceitos, os dígitos iniciais fixos e o cálculo."""

    lengths: tuple[int, ...]
    prefix: str
    check: Callable[[str, str], bool]


def weighted_sum(digits: str, weights: Sequence[int]) -> int:
    """Soma de cada dígito inicial de ``digits`` vezes o seu peso (um peso por dígito)."""
    return sum(int(digits[i]) * weight for i, weight in enumerate(weights))


def weighted_digit_sum(digits: str, weights: Sequence[int]) -> int:
    """Como :func:`weighted_sum`, mas soma os algarismos de cada produto (12 conta 1 + 2): MG."""
    products = (int(digits[i]) * weight for i, weight in enumerate(weights))
    return sum(product // 10 + product % 10 for product in products)


def descending(count: int) -> list[int]:
    """Pesos de ``count + 1`` até 2, um por dígito (8 dígitos: 9, 8, 7, 6, 5, 4, 3, 2)."""
    return [count + 1 - i for i in range(count)]


def cyclic(count: int, maximum: int) -> list[int]:
    """Pesos de 2 até ``maximum`` lidos da direita, recomeçando em 2, um por dígito.

    11 dígitos até 9: 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2.
    """
    return [2 + (count - 1 - i) % (maximum - 1) for i in range(count)]


def mod11(total: int) -> int:
    """Módulo 11: resto 0 ou 1 dá 0; qualquer outro dá 11 menos o resto."""
    rest = total % 11
    return 0 if rest < 2 else 11 - rest


def mod11_drop_ten(total: int) -> int:
    """11 menos o resto por 11, descartando a dezena (10 dá 0, 11 dá 1)."""
    return (11 - total % 11) % 10


def mod10(total: int) -> int:
    """Módulo 10: 10 menos o resto, e 0 quando o resto é 0."""
    return (10 - total % 10) % 10


def ends_with(digits: str, *check_digits: int) -> bool:
    """Verdadeiro quando ``digits`` termina com os dígitos verificadores dados, em ordem."""
    return digits.endswith("".join(str(d) for d in check_digits))


def last_mod11(digits: str, weights: Sequence[int]) -> bool:
    """Um DV de módulo 11 no fim, sobre os dígitos anteriores com ``weights``."""
    return ends_with(digits, mod11(weighted_sum(digits, weights)))


def single_mod11(digits: str, *_: str) -> bool:
    """Um DV de módulo 11 no fim, com pesos decrescentes até 2."""
    return last_mod11(digits, descending(len(digits) - 1))


def ac_df(digits: str, *_: str) -> bool:
    """AC e DF: dois DVs de módulo 11, pesos de 2 a 9 a partir da direita."""
    return ends_with(
        digits,
        mod11(weighted_sum(digits, cyclic(11, 9))),
        mod11(weighted_sum(digits, cyclic(12, 9))),
    )


def al(digits: str, *_: str) -> bool:
    """AL: a soma ponderada vezes 10, módulo 11, em que 10 dá 0."""
    return ends_with(digits, weighted_sum(digits, descending(8)) * 10 % 11 % 10)


def ap(digits: str, *_: str) -> bool:
    """AP: módulo 11 com duas constantes que dependem da faixa dos 8 primeiros dígitos.

    De 03000001 a 03017000 soma 5; de 03017001 a 03019022 soma 9 e um resultado 11 vira
    1. Fora dessas faixas não soma nada e 11 dá 0.
    """
    base = digits[:8]
    first = "03000001" <= base <= "03017000"
    second = "03017001" <= base <= "03019022"
    extra = 5 if first else 9 if second else 0
    dv = 11 - (weighted_sum(digits, descending(8)) + extra) % 11
    return ends_with(digits, int(second) if dv == 11 else dv % 10)


def ba(digits: str, *_: str) -> bool:
    """BA: 8 ou 9 dígitos, dois DVs; o segundo é calculado primeiro.

    O primeiro DV é calculado sobre o corpo mais o segundo. O primeiro dígito (IE de 8
    dígitos) ou o segundo (IE de 9) escolhe o módulo: 6, 7 ou 9 é módulo 11, qualquer
    outro é módulo 10. Fonte: SINTEGRA, roteiro de crítica da IE da Bahia.
    """
    length = len(digits)
    module = mod11 if digits[length - 8] in ("6", "7", "9") else mod10
    dv2 = module(weighted_sum(digits, descending(length - 2)))
    dv1 = module(weighted_sum(f"{digits[: length - 2]}{dv2}", descending(length - 1)))
    return ends_with(digits, dv1, dv2)


def go(digits: str, *_: str) -> bool:
    """GO: módulo 11, só que resto 1 dá 1 entre 10103105 e 10119997."""
    total = weighted_sum(digits, descending(8))
    special = total % 11 == 1 and "10103105" <= digits[:8] <= "10119997"
    return ends_with(digits, 1 if special else mod11(total))


MG_WEIGHTS: tuple[int, ...] = (1, 2, 1, 1, 2, 1, 2, 1, 2, 1, 2)
"""MG, primeiro DV: pesos 1 e 2 alternados, depois de inserir um 0 após o terceiro dígito."""


def mg(digits: str, *_: str) -> bool:
    """MG: módulo 10 sobre os algarismos dos produtos, depois módulo 11.

    O primeiro DV é o módulo 10 sobre os algarismos dos produtos, com pesos 1 e 2
    alternados sobre os 11 primeiros dígitos depois de inserir um 0 após o terceiro
    (então os pesos caem 1, 2, 1, e depois 1, 2, 1, 2, ...). O segundo é o módulo 11
    sobre os 12 primeiros dígitos, pesos de 2 a 11 a partir da direita.
    """
    return ends_with(
        digits,
        mod10(weighted_digit_sum(digits, MG_WEIGHTS)),
        mod11(weighted_sum(digits, cyclic(12, 11))),
    )


PE_OLD_WEIGHTS: tuple[int, ...] = (5, 4, 3, 2, 1, 9, 8, 7, 6, 5, 4, 3, 2)
"""PE, formato de 14 dígitos (antigo CACEPE): pesos de 1 a 9 a partir da direita, começando em 2."""


def pe(digits: str, *_: str) -> bool:
    """PE: 9 dígitos (eFisco) com dois DVs de módulo 11, ou o antigo de 14 dígitos com um.

    No formato antigo, um resultado acima de 9 descarta a dezena. Fonte: SINTEGRA,
    roteiro de crítica da IE de Pernambuco.
    """
    if len(digits) == 14:
        return ends_with(digits, mod11_drop_ten(weighted_sum(digits, PE_OLD_WEIGHTS)))
    return ends_with(
        digits,
        mod11(weighted_sum(digits, descending(7))),
        mod11(weighted_sum(digits, descending(8))),
    )


def pr(digits: str, *_: str) -> bool:
    """PR: dois DVs de módulo 11, pesos de 2 a 7 a partir da direita."""
    return ends_with(
        digits,
        mod11(weighted_sum(digits, cyclic(8, 7))),
        mod11(weighted_sum(digits, cyclic(9, 7))),
    )


def ro(digits: str, *_: str) -> bool:
    """RO: 14 dígitos ou os antigos 9, com DV de 11 menos o resto por 11.

    Um resultado 10 ou 11 descarta a dezena (Sintegra). No formato antigo o DV cobre só
    os dígitos 4 a 8.
    """
    if len(digits) == 14:
        return ends_with(digits, mod11_drop_ten(weighted_sum(digits, cyclic(13, 9))))
    return ends_with(digits, mod11_drop_ten(weighted_sum(digits[3:], descending(5))))


RR_WEIGHTS: tuple[int, ...] = (1, 2, 3, 4, 5, 6, 7, 8)
"""RR: pesos de 1 a 8."""


def rr(digits: str, *_: str) -> bool:
    """RR: a soma ponderada (pesos de 1 a 8) módulo 9."""
    return ends_with(digits, weighted_sum(digits, RR_WEIGHTS) % 9)


SP_WEIGHTS: tuple[int, ...] = (1, 3, 4, 5, 6, 7, 8, 10)
"""SP, primeiro DV: pesos sobre os 8 primeiros dígitos."""


def sp_digit(total: int) -> int:
    """SP: o resto da soma por 11 é o DV, e 10 dá 0."""
    return total % 11 % 10


def sp(digits: str, raw: str) -> bool:
    """SP: 12 dígitos, com um ou dois DVs.

    O nono é um DV sobre os 8 primeiros; a IE comercial tem um segundo no fim, sobre os
    11 primeiros. A IE de produtor rural começa com ``P`` (em qualquer caixa, depois
    dos caracteres que o trim() do PHP remove) e tem só o primeiro.
    """
    first = digits[8] == str(sp_digit(weighted_sum(digits, SP_WEIGHTS)))
    if raw.strip(TRIMMED)[:1] in ("P", "p"):
        return first
    return first and ends_with(digits, sp_digit(weighted_sum(digits, cyclic(11, 10))))


def to(digits: str, *_: str) -> bool:
    """TO: 9 dígitos com um DV de módulo 11, ou 11 dígitos com um código de tipo.

    No formato de 11 dígitos, o terceiro e o quarto são um código de tipo (01, 02, 03
    ou 99) que fica fora do cálculo.
    """
    if len(digits) == 9:
        return single_mod11(digits)
    return digits[2:4] in ("01", "02", "03", "99") and last_mod11(
        digits[:2] + digits[4:], descending(8)
    )


def rj(digits: str, *_: str) -> bool:
    """RJ: um DV de módulo 11, pesos de 2 a 7 a partir da direita."""
    return last_mod11(digits, cyclic(7, 7))


def rs(digits: str, *_: str) -> bool:
    """RS: módulo 11 sobre os 9 primeiros dígitos, pesos 2, 9, 8, 7, 6, 5, 4, 3, 2."""
    return last_mod11(digits, cyclic(9, 9))


def mt(digits: str, *_: str) -> bool:
    """MT: um DV de módulo 11, pesos de 2 a 9 a partir da direita."""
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
"""A regra de cada estado, pela UF."""
