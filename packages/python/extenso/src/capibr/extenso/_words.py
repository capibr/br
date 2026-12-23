"""As palavras com que os números são escritos (interno)."""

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
"""Palavras dos números de 1 a 19 (grafia brasileira); o zero é escrito só pelo cardinal."""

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
"""Palavras das dezenas, pelo seu dígito."""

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
"""Palavras das centenas, pelo seu dígito."""

CLASSES: tuple[tuple[str, str], ...] = (
    ("milhão", "milhões"),
    ("bilhão", "bilhões"),
    ("trilhão", "trilhões"),
    ("quatrilhão", "quatrilhões"),
)
"""Singular e plural de cada classe acima do milhar: 10^6, 10^9, 10^12 e 10^15."""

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
"""Palavras ordinais das unidades."""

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
"""Palavras ordinais das dezenas."""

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
"""Palavras ordinais das centenas."""
