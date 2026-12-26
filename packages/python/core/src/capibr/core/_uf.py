"""As unidades federativas e a regra única com que todos os pacotes leem a sigla de um estado."""

from __future__ import annotations

import string

UFS: tuple[str, ...] = (
    "AC",
    "AL",
    "AM",
    "AP",
    "BA",
    "CE",
    "DF",
    "ES",
    "GO",
    "MA",
    "MG",
    "MS",
    "MT",
    "PA",
    "PB",
    "PE",
    "PI",
    "PR",
    "RJ",
    "RN",
    "RO",
    "RR",
    "RS",
    "SC",
    "SE",
    "SP",
    "TO",
)
"""As 26 siglas de estado e a do Distrito Federal, em ordem alfabética."""

_TRIMMED = " \t\n\r\0\x0b"
"""O que o trim() do PHP remove das pontas: espaço, tabulação, quebra de linha, retorno de
carro, NUL e tabulação vertical."""

_UPPER = str.maketrans(string.ascii_lowercase, string.ascii_uppercase)
"""Põe em maiúscula só as letras ASCII, como o strtoupper() do PHP (``str.upper()`` também
mudaria o s longo, U+017F, para ``'S'``)."""


def normalize_uf(value: str) -> str | None:
    """Lê a sigla de um estado do jeito que todos os pacotes leem.

    Apara das pontas só os seis caracteres do trim() do PHP (não o espaço em branco Unicode que
    ``str.strip()`` também remove), põe em maiúscula só as letras ASCII e exige uma das 27
    siglas de :data:`UFS`. Nenhum outro caractere é removido, então ``'S P'`` não é estado.
    Devolve a sigla em maiúsculas, ou ``None`` quando o valor não indica um estado brasileiro.
    """
    code = value.strip(_TRIMMED).translate(_UPPER)
    return code if code in UFS else None
