"""Escreve src/capibr/telefone/_short_codes.py a partir do JSON dos códigos curtos.

A fonte é packages/js/telefone/scripts/codigos-utilidade-publica.json, os códigos de
acesso a Serviços de Utilidade Pública transcritos da página da Anatel, com a URL e a
data da consulta (o mesmo arquivo que os pacotes TypeScript e PHP leem). Rode em
packages/python/telefone com ``python scripts/generate.py``, depois ``ruff format .``, e
revise o diff.
"""

from __future__ import annotations

import json
from pathlib import Path

HERE = Path(__file__).resolve().parent
SOURCE = HERE.parents[2] / "js" / "telefone" / "scripts" / "codigos-utilidade-publica.json"
TARGET = HERE.parent / "src" / "capibr" / "telefone" / "_short_codes.py"


def main() -> None:
    """Escreve o módulo dos códigos curtos."""
    source = json.loads(SOURCE.read_text(encoding="utf-8"))
    TARGET.write_text(
        "\n".join(
            [
                "# Gerado por scripts/generate.py a partir de",
                "# packages/js/telefone/scripts/codigos-utilidade-publica.json. Não edite.",
                "#",
                "# Fonte: Anatel, Serviços de Utilidade Pública e de Emergência, consultados em",
                f"# {source['retrieved']} em:",
                f"#   {source['source']}",
                '"""Os códigos curtos designados e o seu tipo, em ordem crescente (interno)."""',
                "",
                "from __future__ import annotations",
                "",
                "from typing import Literal",
                "",
                "SHORT_CODES: dict[str, Literal['emergency', 'public_utility']] = {",
                *(f'    "{c["code"]}": "{c["type"]}",' for c in source["codes"]),
                "}",
                "",
            ]
        ),
        encoding="utf-8",
    )
    print(f"wrote {TARGET} ({len(source['codes'])} codes)")


if __name__ == "__main__":
    main()
