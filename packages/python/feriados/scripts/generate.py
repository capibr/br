"""Generates src/capibr/feriados/_rules.py from packages/js/feriados/scripts/regras.json.

The single list of holiday rules shared with the TypeScript and PHP packages. Run from
packages/python/feriados with ``python scripts/generate.py``, then ``ruff format .`` and
review the diff.
"""

from __future__ import annotations

import json
from pathlib import Path

HERE = Path(__file__).resolve().parent
SOURCE = HERE.parents[2] / "js" / "feriados" / "scripts" / "regras.json"
TARGET = HERE.parent / "src" / "capibr" / "feriados" / "_rules.py"


def main() -> None:
    """Writes the rules module."""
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
            "# Source: packages/js/feriados/scripts/regras.json, read from these official pages"
            f" on {data['retrieved']}:",
            *(f"# - {url}" for url in urls),
        ]
    )
    body = "\n".join(rows)
    TARGET.write_text(
        f'''# GENERATED FILE, do not edit: run `python scripts/generate.py` instead.
{header}
"""The holiday rules (internal)."""

from __future__ import annotations

from typing import Literal, NamedTuple


class Rule(NamedTuple):
    """One holiday rule: a fixed day of the year, or a day counted from Easter Sunday."""

    id: str
    name: str
    type: Literal["national", "state", "optional"]
    uf: str | None
    """The state of a state holiday; None for the national ones."""
    month: int
    """Month of a fixed holiday; 0 when ``easter`` is set."""
    day: int
    """Day of a fixed holiday; 0 when ``easter`` is set."""
    easter: int | None
    """Days after (or, negative, before) Easter Sunday; None for a fixed holiday."""
    since: int
    """First year the rule applies to; 0 when it applies to every year."""
    law: str
    """The legal basis, as the source names it."""


RULES: tuple[Rule, ...] = (
{body}
)
''',
        encoding="utf-8",
    )
    print(f"wrote {TARGET} ({len(data['rules'])} rules)")


if __name__ == "__main__":
    main()
