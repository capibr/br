"""A Tabela NCM embutida, lida uma vez do texto de ``_table`` (interno)."""

from __future__ import annotations

from capibr.ncm._table import HISTORY, TABLE

HISTORY_START = "2022-04-01"
"""O início do histórico embutido: a entrada em vigor da NCM 2022."""

_LEVELS = (2, 4, 5, 6, 7)
"""Os tamanhos de código dos níveis acima do subitem: capítulo, posição, subposições e item."""

_FOLD_FROM = "ABCDEFGHIJKLMNOPQRSTUVWXYZÀÁÂÃÄÅàáâãäåÇçÈÉÊËẼèéêëẽÌÍÎÏìíîïÑñÒÓÔÕÖòóôõöÙÚÛÜùúûüÝýÿ"
_FOLD_TO = "abcdefghijklmnopqrstuvwxyzaaaaaaaaaaaacceeeeeeeeeeiiiiiiiinnoooooooooouuuuuuuuyyy"
_FOLD: dict[int, int | None] = {
    **str.maketrans(_FOLD_FROM, _FOLD_TO),
    **dict.fromkeys(range(0x300, 0x370)),
}
"""As letras que a busca lê em minúsculas e sem o acento, e os acentos combinantes que ela tira."""


def fold(text: str) -> str:
    """O texto como a busca o compara.

    Letras ASCII em minúsculas, as letras acentuadas do português (e as do Latin-1) sem o
    acento e sem os acentos combinantes (U+0300 a U+036F); o resto fica como está.
    """
    return text.translate(_FOLD)


def ancestors(code: str) -> list[str]:
    """Os códigos da tabela acima de um código, do capítulo para baixo."""
    return [code[:size] for size in _LEVELS if size < len(code) and code[:size] in ROWS]


def in_periods(periods: list[tuple[str, str]], day: str) -> bool:
    """``True`` quando ``day`` cai num dos períodos, com as duas pontas incluídas."""
    return any(start <= day <= end for start, end in periods)


ROWS: dict[str, tuple[str, str]] = {}
"""As linhas da tabela pelo código, em ordem de código: descrição e início da vigência."""

for _line in TABLE.split("\n"):
    _fields = _line.split("\t")
    ROWS[_fields[0]] = (_fields[1], _fields[2] if len(_fields) == 3 else HISTORY_START)

PERIODS: dict[str, list[tuple[str, str]]] = {}
"""Os períodos encerrados de cada código de oito dígitos: início e fim, ``yyyy-mm-dd``."""

for _line in HISTORY.split("\n"):
    _code, _start, _end = _line.split("\t")
    PERIODS.setdefault(_code, []).append((_start, _end))

LEAVES: dict[str, str] = {}
"""Os códigos de oito dígitos, cada um com o texto em que a busca procura."""

for _code, (_description, _) in ROWS.items():
    if len(_code) == 8:
        # A busca lê a descrição do código e as dos itens acima dele, menos a do capítulo.
        _texts = [ROWS[_up][0] for _up in ancestors(_code) if len(_up) > 2]
        LEAVES[_code] = fold("\n".join([*_texts, _description]))
