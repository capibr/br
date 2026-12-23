"""The words the numbers are written with (internal)."""

from __future__ import annotations

UNITS: tuple[str, ...] = (
    "",
    "um",
    "dois",
    "três",
    "quatro",
    "cinco",
    "seis",
    "sete",
    "oito",
    "nove",
    "dez",
    "onze",
    "doze",
    "treze",
    "catorze",
    "quinze",
    "dezesseis",
    "dezessete",
    "dezoito",
    "dezenove",
)
"""Words of the numbers 1 to 19 (Brazilian spelling); zero is written by the cardinal alone."""

TENS: tuple[str, ...] = (
    "",
    "",
    "vinte",
    "trinta",
    "quarenta",
    "cinquenta",
    "sessenta",
    "setenta",
    "oitenta",
    "noventa",
)
"""Words of the tens, by their digit."""

HUNDREDS: tuple[str, ...] = (
    "",
    "cento",
    "duzentos",
    "trezentos",
    "quatrocentos",
    "quinhentos",
    "seiscentos",
    "setecentos",
    "oitocentos",
    "novecentos",
)
"""Words of the hundreds, by their digit."""

CLASSES: tuple[tuple[str, str], ...] = (
    ("milhão", "milhões"),
    ("bilhão", "bilhões"),
    ("trilhão", "trilhões"),
    ("quatrilhão", "quatrilhões"),
)
"""Singular and plural of each class above the thousands: 10^6, 10^9, 10^12 and 10^15."""

ORDINAL_UNITS: tuple[str, ...] = (
    "",
    "primeiro",
    "segundo",
    "terceiro",
    "quarto",
    "quinto",
    "sexto",
    "sétimo",
    "oitavo",
    "nono",
)
"""Ordinal words of the units."""

ORDINAL_TENS: tuple[str, ...] = (
    "",
    "décimo",
    "vigésimo",
    "trigésimo",
    "quadragésimo",
    "quinquagésimo",
    "sexagésimo",
    "septuagésimo",
    "octogésimo",
    "nonagésimo",
)
"""Ordinal words of the tens."""

ORDINAL_HUNDREDS: tuple[str, ...] = (
    "",
    "centésimo",
    "ducentésimo",
    "tricentésimo",
    "quadringentésimo",
    "quingentésimo",
    "sexcentésimo",
    "septingentésimo",
    "octingentésimo",
    "noningentésimo",
)
"""Ordinal words of the hundreds."""
