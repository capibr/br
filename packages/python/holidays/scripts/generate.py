"""Gera src/capibr/feriados/_rules.py a partir de packages/js/feriados/scripts/regras.json.

A lista única de regras de feriado, compartilhada com os pacotes TypeScript e PHP. Rode
em packages/python/feriados com ``python scripts/generate.py``, depois ``ruff format .``,
e revise o diff.
"""

from __future__ import annotations

import json
from pathlib import Path

HERE = Path(__file__).resolve().parent
SOURCE = HERE.parents[2] / "js" / "feriados" / "scripts" / "regras.json"
TARGET = HERE.parent / "src" / "capibr" / "feriados" / "_rules.py"


def main() -> None:
    """Escreve o módulo das regras."""
    data = json.loads(SOURCE.read_text(encoding="utf-8"))
    urls = list(dict.fromkeys(rule["url"] for rule in data["rules"]))
    rows = []
    for rule in data["rules"]:
        fields = [
            f"id={json.dumps(rule['id'], ensure_ascii=False)}",
            f"name={json.dumps(rule['name'], ensure_ascii=False)}",
            f"type={json.dumps(rule['type'])}",
            f"uf={json.dumps(rule['uf']) if rule['uf'] is not None else 'None'}",
            f"month={rule.get('month', 0)}",
            f"day={rule.get('day', 0)}",
            f"easter={rule.get('easter', 'None')}",
            f"since={rule.get('since') or 0}",
            f"law={json.dumps(rule['law'], ensure_ascii=False)}",
        ]
        rows.append(f"    Rule({', '.join(fields)}),")
    header = "\n".join(
        [
            "# Fonte: packages/js/feriados/scripts/regras.json, lido destas páginas oficiais"
            f" em {data['retrieved']}:",
            *(f"# - {url}" for url in urls),
        ]
    )
    body = "\n".join(rows)
    TARGET.write_text(
        f'''# ARQUIVO GERADO, não edite: rode `python scripts/generate.py`.
{header}
"""As regras de feriado (interno)."""

from __future__ import annotations

from typing import Literal, NamedTuple


class Rule(NamedTuple):
    """Uma regra de feriado: um dia fixo do ano ou um dia contado a partir da Páscoa."""

    id: str
    name: str
    type: Literal["national", "state", "optional"]
    uf: str | None
    """O estado de um feriado estadual; None nos nacionais."""
    month: int
    """Mês de um feriado fixo; 0 quando ``easter`` está definido."""
    day: int
    """Dia de um feriado fixo; 0 quando ``easter`` está definido."""
    easter: int | None
    """Dias depois (ou, se negativo, antes) do domingo de Páscoa; None num feriado fixo."""
    since: int
    """Primeiro ano em que a regra vale; 0 quando vale em todos os anos."""
    law: str
    """A base legal, como a fonte a nomeia."""


RULES: tuple[Rule, ...] = (
{body}
)
''',
        encoding="utf-8",
    )
    print(f"wrote {TARGET} ({len(data['rules'])} rules)")


if __name__ == "__main__":
    main()
