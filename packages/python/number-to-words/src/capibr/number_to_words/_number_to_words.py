"""Números, valores em reais e ordinais por extenso, em português do Brasil."""

from __future__ import annotations

import re
from typing import NamedTuple

from capibr.number_to_words._words import (
    CLASSES,
    HUNDREDS,
    ORDINAL_HUNDREDS,
    ORDINAL_TENS,
    ORDINAL_UNITS,
    TENS,
    UNITS,
)

MAX_DIGITS = 18
"""Até 999 quatrilhões (18 dígitos)."""

MAX_ORDINAL = 1999
"""Até 1.999 (milésimo nonagésimo nono): acima disso, as fontes consultadas não dão regra."""

WHOLE = re.compile("(-?)([0-9]+)")
"""Um número inteiro: um sinal de menos opcional e dígitos ASCII."""

MONEY = re.compile("(-?)([0-9]+)(?:[.,]([0-9]{1,2}))?")
"""Um valor em reais: um inteiro e até duas casas decimais depois de ponto ou vírgula."""


class _Whole(NamedTuple):
    """Um número inteiro como o seu sinal e os seus dígitos decimais, sem zeros à esquerda."""

    negative: bool
    digits: str


def cardinal(value: int | str, *, feminine: bool = False, alternate_fourteen: bool = False) -> str:
    """Um número inteiro por extenso, de zero a 999 quatrilhões (10^18 - 1).

    Os negativos com "menos". Aceita um ``int`` ou um texto de dígitos ASCII com um
    sinal de menos opcional na frente. ``feminine`` dá as formas femininas (uma, duas,
    duzentas) até o milhar (os milhões ficam no masculino); ``alternate_fourteen`` escreve 14 como
    "quatorze" em vez de "catorze" (as duas formas estão certas). Lança
    :class:`TypeError` para outro tipo e :class:`ValueError` para um texto que não é
    número inteiro ou um número de mais de 18 dígitos.
    """
    whole = _read_whole(value)
    if len(whole.digits) > MAX_DIGITS:
        raise ValueError("Up to 999 quatrilhões (18 digits).")
    words = _spell_cardinal(whole.digits, feminine=feminine, alternate_fourteen=alternate_fourteen)
    return f"menos {words}" if whole.negative else words


def currency(value: int | str, *, alternate_fourteen: bool = False) -> str:
    """Um valor em reais por extenso.

    Um ``int`` é um valor em centavos (``currency(150)`` é "um real e cinquenta centavos");
    um texto é um valor em reais com até duas casas decimais depois de ponto ou vírgula
    (``currency("1.50")``, ``currency("1,5")``).
    """
    negative, reais, cents = _read_money(value)
    parts: list[str] = []
    if reais != "0":
        # Milhão, bilhão... redondos são substantivos: "um milhão de reais". reais não tem
        # zeros à esquerda, então terminar em seis zeros quer dizer milhões inteiros.
        unit = "real" if reais == "1" else "de reais" if reais.endswith("000000") else "reais"
        parts.append(f"{_spell_cardinal(reais, alternate_fourteen=alternate_fourteen)} {unit}")
    if cents != "0":
        name = "centavo" if cents == "1" else "centavos"
        parts.append(f"{_spell_cardinal(cents, alternate_fourteen=alternate_fourteen)} {name}")
    words = " e ".join(parts) if parts else "zero reais"
    return f"menos {words}" if negative else words


def ordinal(value: int | str, *, feminine: bool = False) -> str:
    """Um número ordinal por extenso, de 1 (primeiro) a 1.999 (milésimo nonagésimo nono).

    ``feminine`` dá as formas femininas: primeira, vigésima primeira.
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
    # Toda palavra ordinal termina em "o"; a feminina termina em "a".
    return " ".join(f"{word[:-1]}a" if feminine else word for word in words)


def _spell_cardinal(digits: str, *, feminine: bool = False, alternate_fourteen: bool) -> str:
    """As palavras de ``digits``, um número inteiro sem zeros à esquerda."""
    if digits == "0":
        return "zero"
    # Seis classes de três dígitos, dos quatrilhões até as unidades.
    padded = digits.zfill(MAX_DIGITS)
    classes = [padded[i : i + 3] for i in range(0, MAX_DIGITS, 3)]
    words: list[str] = []
    for i, text in enumerate(classes):
        group = int(text)
        if group == 0:
            continue
        # 0 nas unidades, 1 nos milhares, 2 nos milhões...
        scale = len(classes) - 1 - i
        if scale == 0:
            part = _up_to_thousand(group, feminine=feminine, alternate_fourteen=alternate_fourteen)
        elif scale == 1:
            thousands = _up_to_thousand(
                group, feminine=feminine, alternate_fourteen=alternate_fourteen
            )
            part = "mil" if group == 1 else f"{thousands} mil"
        else:
            singular, plural = CLASSES[scale - 2]
            name = singular if group == 1 else plural
            part = f"{_up_to_thousand(group, alternate_fourteen=alternate_fourteen)} {name}"
        # "e" antes de uma classe abaixo de cem ou de uma centena redonda (o dígito das
        # centenas ou os dois últimos dígitos são zero): "mil e cem", "mil e cinquenta", "um
        # milhão e duzentos mil"; nos outros casos, nada: "mil duzentos e um".
        if words:
            words.append(" e " if text[0] == "0" or text[1:] == "00" else " ")
        words.append(part)
    return "".join(words)


def _up_to_thousand(n: int, *, feminine: bool = False, alternate_fourteen: bool) -> str:
    """De 1 a 999."""
    if n == 100:
        return "cem"
    hundreds = n // 100
    rest = n % 100
    words: list[str] = []
    if hundreds > 0:
        word = HUNDREDS[hundreds]
        # duzentos -> duzentas; cento não muda.
        words.append(f"{word[:-2]}as" if feminine and hundreds > 1 else word)
    if rest > 0:
        words.append(_below_hundred(rest, feminine=feminine, alternate_fourteen=alternate_fourteen))
    return " e ".join(words)


def _below_hundred(n: int, *, feminine: bool, alternate_fourteen: bool) -> str:
    """De 1 a 99."""
    if n < 20:
        return _unit(n, feminine=feminine, alternate_fourteen=alternate_fourteen)
    tens = TENS[n // 10]
    units = n % 10
    if units == 0:
        return tens
    return f"{tens} e {_digit(units, feminine=feminine)}"


def _unit(n: int, *, feminine: bool, alternate_fourteen: bool) -> str:
    """De 1 a 19."""
    return "quatorze" if alternate_fourteen and n == 14 else _digit(n, feminine=feminine)


def _digit(n: int, *, feminine: bool) -> str:
    """De 1 a 19, com o feminino de um e dois."""
    if feminine and n in (1, 2):
        return ("uma", "duas")[n - 1]
    return UNITS[n]


def _read_whole(value: int | str) -> _Whole:
    """Lê um número inteiro de um ``int`` ou de um texto de dígitos ASCII."""
    if isinstance(value, bool) or not isinstance(value, (int, str)):
        raise TypeError("Expected an int or a string of digits.")
    text = str(value)
    match = WHOLE.fullmatch(text)
    if match is None:
        raise ValueError(f"Expected an integer, got {text!r}.")
    return _whole(negative=match[1] == "-", raw=match[2])


def _read_money(value: int | str) -> tuple[bool, str, str]:
    """Lê um valor: o sinal, os reais e os centavos, sem zeros à esquerda."""
    if isinstance(value, str):
        match = MONEY.fullmatch(value)
        if match is None:
            raise ValueError(f"Expected an amount like 1234.56 or 1234,56, got {value!r}.")
        whole = _whole(negative=match[1] == "-", raw=match[2] + (match[3] or "").ljust(2, "0"))
    else:
        whole = _read_whole(value)
    padded = whole.digits.zfill(3)
    # digits não tem zeros à esquerda, então reais também não tem.
    reais = padded[:-2]
    if len(reais) > MAX_DIGITS:
        raise ValueError("Up to 999 quatrilhões de reais (18 digits).")
    return whole.negative, reais, str(int(padded[-2:]))


def _whole(*, negative: bool, raw: str) -> _Whole:
    """O número sem os zeros à esquerda; zero nunca é negativo."""
    digits = re.sub("^0+(?=[0-9])", "", raw)
    return _Whole(negative and digits != "0", digits)
