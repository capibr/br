"""Escreve src/capibr/ddd/_codes.py a partir de packages/js/ddd/scripts/codigos-nacionais.json.

O JSON traz os Códigos Nacionais (DDD) transcritos das tabelas da Anatel, com as URLs
das fontes e a data da consulta (o mesmo arquivo que os pacotes TypeScript e PHP leem).
Rode em packages/python/ddd com ``python scripts/generate.py``, depois ``ruff format .``,
e revise o diff.
"""

from __future__ import annotations

import json
from pathlib import Path

HERE = Path(__file__).resolve().parent
SOURCE = HERE.parents[2] / "js" / "ddd" / "scripts" / "codigos-nacionais.json"
TARGET = HERE.parent / "src" / "capibr" / "ddd" / "_codes.py"


def text(value: str) -> str:
    """Um literal de string do Python entre aspas duplas."""
    return json.dumps(value, ensure_ascii=False)


def strings(values: list[str]) -> str:
    """Uma tupla de literais de string (com a vírgula final que a tupla de um item exige)."""
    items = ", ".join(text(value) for value in values)
    return f"({items},)" if len(values) == 1 else f"({items})"


def main() -> None:
    """Escreve o módulo dos códigos."""
    source = json.loads(SOURCE.read_text(encoding="utf-8"))
    header = [
        "# Gerado por scripts/generate.py a partir de",
        "# packages/js/ddd/scripts/codigos-nacionais.json. Não edite.",
        "#",
        "# Fonte: Anatel, Plano Geral de Códigos Nacionais (PGCN) e Áreas Locais, consultados em",
        f"# {source['retrieved']} em:",
        *(f"#   {url}" for url in source["sources"]),
    ]
    entries = [
        f"    DddInfo({text(c['ddd'])}, {text(c['uf'])}, {strings(c['ufs'])},"
        f" {strings(c['cities'])}),"
        for c in source["codes"]
    ]
    TARGET.write_text(
        "\n".join(
            [
                *header,
                '"""Todos os Códigos Nacionais em vigor, em ordem crescente (interno)."""',
                "",
                "from __future__ import annotations",
                "",
                "from capibr.ddd._info import DddInfo",
                "",
                "CODES: tuple[DddInfo, ...] = (",
                *entries,
                ")",
                "",
            ]
        ),
        encoding="utf-8",
    )
    print(f"wrote {TARGET} ({len(source['codes'])} codes)")


if __name__ == "__main__":
    main()
