"""Numbers, amounts in reais and ordinals written out in Brazilian Portuguese."""

from __future__ import annotations

import re
from typing import NamedTuple

from capibr.extenso._words import (
    CLASSES,
    HUNDREDS,
    ORDINAL_HUNDREDS,
    ORDINAL_TENS,
    ORDINAL_UNITS,
    TENS,
    UNITS,
)

MAX_DIGITS = 18
"""Up to 999 quatrilhões (18 digits)."""

MAX_ORDINAL = 1999
"""Up to 1.999 (milésimo nonagésimo nono): above it the sources consulted give no rule."""

WHOLE = re.compile("(-?)([0-9]+)")
"""A whole number: an optional minus sign and ASCII digits."""

MONEY = re.compile("(-?)([0-9]+)(?:[.,]([0-9]{1,2}))?")
"""An amount of reais: a whole number and up to two decimal places after a dot or a comma."""


class _Whole(NamedTuple):
    """A whole number as its sign and its decimal digits, without leading zeros."""

    negative: bool
    digits: str


def numero(value: int | str, *, feminino: bool = False, quatorze: bool = False) -> str:
    """A whole number written out, from zero to 999 quatrilhões (10^18 - 1).

    Negative ones with "menos". Takes an ``int`` or a string of ASCII digits with an
    optional leading minus sign. ``feminino`` gives the feminine forms (uma, duas,
    duzentas) up to the thousands (millions stay masculine); ``quatorze`` writes 14 as
    "quatorze" instead of "catorze" (both are correct). Raises :class:`TypeError` for
    another type and :class:`ValueError` for a string that is not a whole number or a
    number of more than 18 digits.
    """
    whole = _read_whole(value)
    if len(whole.digits) > MAX_DIGITS:
        raise ValueError("Up to 999 quatrilhões (18 digits).")
    words = _cardinal(whole.digits, feminino=feminino, quatorze=quatorze)
    return f"menos {words}" if whole.negative else words


def moeda(value: int | str, *, quatorze: bool = False) -> str:
    """An amount of money in reais written out.

    An ``int`` is an amount of centavos (``moeda(150)`` is "um real e cinquenta
    centavos"); a string is an amount of reais with up to two decimal places after a dot
    or a comma (``moeda("1.50")``, ``moeda("1,5")``).
    """
    negative, reais, centavos = _read_money(value)
    parts: list[str] = []
    if reais != "0":
        # A round million, billion... is a noun: "um milhão de reais". reais has no leading
        # zeros, so ending in six zeros means a whole number of millions.
        unit = "real" if reais == "1" else "de reais" if reais.endswith("000000") else "reais"
        parts.append(f"{_cardinal(reais, quatorze=quatorze)} {unit}")
    if centavos != "0":
        name = "centavo" if centavos == "1" else "centavos"
        parts.append(f"{_cardinal(centavos, quatorze=quatorze)} {name}")
    words = " e ".join(parts) if parts else "zero reais"
    return f"menos {words}" if negative else words


def ordinal(value: int | str, *, feminino: bool = False) -> str:
    """An ordinal number written out, from 1 (primeiro) to 1.999 (milésimo nonagésimo nono).

    ``feminino`` gives the feminine forms: primeira, vigésima primeira.
    """
    whole = _read_whole(value)
    n = int(whole.digits)
    if whole.negative or n < 1 or n > MAX_ORDINAL:
        raise ValueError(f"An ordinal goes from 1 to {MAX_ORDINAL}.")
    words = [
        word
        for word in (
            "milésimo" if n >= 1000 else "",
            ORDINAL_HUNDREDS[n // 100 % 10],
            ORDINAL_TENS[n // 10 % 10],
            ORDINAL_UNITS[n % 10],
        )
        if word
    ]
    # Every ordinal word ends in "o"; the feminine ends in "a".
    return " ".join(f"{word[:-1]}a" if feminino else word for word in words)


def _cardinal(digits: str, *, feminino: bool = False, quatorze: bool) -> str:
    """The words of ``digits``, a whole number without leading zeros."""
    if digits == "0":
        return "zero"
    # Six classes of three digits, from the quatrilhões down to the units.
    padded = digits.zfill(MAX_DIGITS)
    classes = [padded[i : i + 3] for i in range(0, MAX_DIGITS, 3)]
    words: list[str] = []
    for i, text in enumerate(classes):
        group = int(text)
        if group == 0:
            continue
        # 0 for the units, 1 for the thousands, 2 for the millions...
        scale = len(classes) - 1 - i
        if scale == 0:
            part = _up_to_thousand(group, feminino=feminino, quatorze=quatorze)
        elif scale == 1:
            thousands = _up_to_thousand(group, feminino=feminino, quatorze=quatorze)
            part = "mil" if group == 1 else f"{thousands} mil"
        else:
            singular, plural = CLASSES[scale - 2]
            name = singular if group == 1 else plural
            part = f"{_up_to_thousand(group, quatorze=quatorze)} {name}"
        # "e" before a class that is below one hundred or a round hundred (its hundreds
        # digit or its last two digits are zero): "mil e cem", "mil e cinquenta", "um milhão
        # e duzentos mil"; none otherwise: "mil duzentos e um".
        if words:
            words.append(" e " if text[0] == "0" or text[1:] == "00" else " ")
        words.append(part)
    return "".join(words)


def _up_to_thousand(n: int, *, feminino: bool = False, quatorze: bool) -> str:
    """1 to 999."""
    if n == 100:
        return "cem"
    hundreds = n // 100
    rest = n % 100
    words: list[str] = []
    if hundreds > 0:
        word = HUNDREDS[hundreds]
        # duzentos -> duzentas; cento does not change.
        words.append(f"{word[:-2]}as" if feminino and hundreds > 1 else word)
    if rest > 0:
        words.append(_below_hundred(rest, feminino=feminino, quatorze=quatorze))
    return " e ".join(words)


def _below_hundred(n: int, *, feminino: bool, quatorze: bool) -> str:
    """1 to 99."""
    if n < 20:
        return _unit(n, feminino=feminino, quatorze=quatorze)
    tens = TENS[n // 10]
    units = n % 10
    if units == 0:
        return tens
    return f"{tens} e {_digit(units, feminino=feminino)}"


def _unit(n: int, *, feminino: bool, quatorze: bool) -> str:
    """1 to 19."""
    return "quatorze" if quatorze and n == 14 else _digit(n, feminino=feminino)


def _digit(n: int, *, feminino: bool) -> str:
    """1 to 19, with the feminine of one and two."""
    if feminino and n in (1, 2):
        return ("uma", "duas")[n - 1]
    return UNITS[n]


def _read_whole(value: int | str) -> _Whole:
    """Reads a whole number from an ``int`` or a string of ASCII digits."""
    if isinstance(value, bool) or not isinstance(value, (int, str)):
        raise TypeError("Expected an int or a string of digits.")
    text = str(value)
    match = WHOLE.fullmatch(text)
    if match is None:
        raise ValueError(f"Expected an integer, got {text!r}.")
    return _whole(negative=match[1] == "-", raw=match[2])


def _read_money(value: int | str) -> tuple[bool, str, str]:
    """Reads an amount: its sign, its reais and its centavos, without leading zeros."""
    if isinstance(value, str):
        match = MONEY.fullmatch(value)
        if match is None:
            raise ValueError(f"Expected an amount like 1234.56 or 1234,56, got {value!r}.")
        whole = _whole(negative=match[1] == "-", raw=match[2] + (match[3] or "").ljust(2, "0"))
    else:
        whole = _read_whole(value)
    padded = whole.digits.zfill(3)
    # digits has no leading zeros, so neither has reais.
    reais = padded[:-2]
    if len(reais) > MAX_DIGITS:
        raise ValueError("Up to 999 quatrilhões de reais (18 digits).")
    return whole.negative, reais, str(int(padded[-2:]))


def _whole(*, negative: bool, raw: str) -> _Whole:
    """The number without its leading zeros; zero is never negative."""
    digits = re.sub("^0+(?=[0-9])", "", raw)
    return _Whole(negative and digits != "0", digits)
