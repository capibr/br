"""Gera a tabela embutida do pacote cfop, nas quatro linguagens, a partir da planilha oficial.

A fonte é a Tabela de CFOP do Informe Técnico 2023.002 do Portal da NF-e (uma planilha .xlsx
com uma aba e uma linha de cabeçalho). O script lê a planilha só com a biblioteca padrão
(zipfile e xml.etree), sem dependência nova, e escreve:

    packages/js/cfop/src/table.ts
    packages/php/cfop/src/Table.php
    packages/python/cfop/src/capibr/cfop/_table.py
    packages/java/cfop/src/main/java/io/github/capibr/cfop/Table.java

e atualiza ``count`` e ``codes`` de ``spec/cfop.json``. Rode da raiz do repositório:

    python3 -I scripts/data/cfop.py <planilha.xlsx> --retrieved AAAA-MM-DD

e depois formate o que mudou: ``npx prettier --write packages/js/cfop/src/table.ts
spec/cfop.json``, ``ruff format`` em packages/python/cfop, ``mvn spotless:apply`` em
packages/java e ``composer format`` em packages/php/cfop. A versão do Informe Técnico vem do
nome do arquivo (``IT_2023_002_v2_10_...`` é a 2.10); ``--version`` a substitui.
"""

from __future__ import annotations

import argparse
import datetime
import json
import re
import sys
import zipfile
from pathlib import Path
from xml.etree import ElementTree

ROOT = Path(__file__).resolve().parents[2]

URL = "https://www.nfe.fazenda.gov.br/portal/listaConteudo.aspx?tipoConteudo=hXzemuyNHW4="

NS = {"m": "http://schemas.openxmlformats.org/spreadsheetml/2006/main"}

HEADER = [
    "CFOP",
    "Início de vigência",
    "Fim de vigência",
    "indNFe",
    "indComunica",
    "indTransp",
    "indDevol",
    "indRetor",
    "indAnula",
    "indRemes",
    "indComb",
    "indExcIBSCBS",
    "Título do CFOP",
    "Descrição (nota explicativa)",
]

# Os indicadores binários da planilha, na ordem das colunas, com o nome de cada campo nas
# quatro linguagens (camelCase; o Python usa a forma snake_case). O indComb tem três valores
# e vira dois campos: fuel (indComb diferente de 0) e fuelIndicator (o valor lido).
FLAGS = [
    ("indNFe", "allowedInNfe"),
    ("indComunica", "communication"),
    ("indTransp", "transport"),
    ("indDevol", "goodsReturn"),
    ("indRetor", "shipmentReturn"),
    ("indAnula", "annulment"),
    ("indRemes", "shipment"),
]
EXCLUSIVE_FLAG = ("indExcIBSCBS", "ibsCbsOnlyTaxpayer")

DIRECTIONS = {"1": "entry", "2": "entry", "3": "entry", "5": "exit", "6": "exit", "7": "exit"}
SCOPES = {"1": "state", "2": "interstate", "3": "foreign"}
SCOPES.update({"5": "state", "6": "interstate", "7": "foreign"})

EXCEL_EPOCH = datetime.date(1899, 12, 30)


def column_index(ref: str) -> int:
    """O índice (a partir de 0) da coluna de uma referência como ``AB12``."""
    letters = re.match(r"[A-Z]+", ref)
    assert letters is not None, ref
    index = 0
    for letter in letters[0]:
        index = index * 26 + ord(letter) - ord("A") + 1
    return index - 1


def read_rows(path: Path) -> list[list[object]]:
    """As linhas da primeira aba, cada uma com as 14 colunas do cabeçalho."""
    with zipfile.ZipFile(path) as book:
        strings: list[str] = []
        if "xl/sharedStrings.xml" in book.namelist():
            root = ElementTree.fromstring(book.read("xl/sharedStrings.xml"))
            for item in root.findall("m:si", NS):
                strings.append("".join(t.text or "" for t in item.iter(f"{{{NS['m']}}}t")))
        sheet = ElementTree.fromstring(book.read("xl/worksheets/sheet1.xml"))
    rows: list[list[object]] = []
    for row in sheet.findall("m:sheetData/m:row", NS):
        values: list[object] = [None] * len(HEADER)
        for cell in row.findall("m:c", NS):
            index = column_index(cell.get("r", ""))
            if index >= len(HEADER):
                continue
            kind = cell.get("t")
            raw = cell.find("m:v", NS)
            if kind == "inlineStr":
                values[index] = "".join(t.text or "" for t in cell.iter(f"{{{NS['m']}}}t"))
            elif raw is None or raw.text is None:
                values[index] = None
            elif kind == "s":
                values[index] = strings[int(raw.text)]
            elif kind == "str":
                values[index] = raw.text
            else:
                values[index] = float(raw.text)
        rows.append(values)
    return rows


def to_date(value: object, code: str) -> datetime.date | None:
    """Uma data da planilha: número serial do Excel, ``dd/mm/aaaa`` ou ``aaaa-mm-dd``."""
    if value is None or (isinstance(value, str) and value.strip() == ""):
        return None
    if isinstance(value, float):
        return EXCEL_EPOCH + datetime.timedelta(days=int(value))
    text = str(value).strip()
    match = re.fullmatch(r"(\d{2})/(\d{2})/(\d{4})", text)
    if match is not None:
        return datetime.date(int(match[3]), int(match[2]), int(match[1]))
    match = re.fullmatch(r"(\d{4})-(\d{2})-(\d{2})", text)
    if match is not None:
        return datetime.date(int(match[1]), int(match[2]), int(match[3]))
    raise SystemExit(f"CFOP {code}: unreadable date {value!r}")


def to_flag(value: object, code: str, name: str, allowed: tuple[int, ...] = (0, 1)) -> int:
    """Um indicador da planilha como inteiro, conferido contra os valores aceitos."""
    number = int(float(str(value)))
    if number not in allowed:
        raise SystemExit(f"CFOP {code}: {name} = {value!r}, expected one of {allowed}")
    return number


def load(path: Path) -> list[dict[str, object]]:
    """As entradas da planilha, conferidas e em ordem crescente de código."""
    rows = read_rows(path)
    header = [str(value).strip() if value is not None else "" for value in rows[0]]
    if header != HEADER:
        raise SystemExit(f"Unexpected header: {header}")
    entries: list[dict[str, object]] = []
    for values in rows[1:]:
        if all(value is None for value in values):
            continue
        code = str(int(float(str(values[0]))))
        if re.fullmatch(r"[1235-7][0-9]{3}", code) is None:
            raise SystemExit(f"Unexpected CFOP {values[0]!r}")
        start = to_date(values[1], code)
        if start is None:
            raise SystemExit(f"CFOP {code}: no start date")
        end = to_date(values[2], code)
        if end is not None and end < start:
            raise SystemExit(f"CFOP {code}: ends before it starts")
        title = str(values[12] or "").strip()
        description = str(values[13] or "").strip()
        if title == "" or description == "":
            raise SystemExit(f"CFOP {code}: empty title or description")
        if re.search(r"[\x00-\x1f\x7f]", title + description) is not None:
            raise SystemExit(f"CFOP {code}: control character in the title or description")
        entry: dict[str, object] = {
            "code": code,
            "formatted": f"{code[0]}.{code[1:]}",
            "title": title,
            "description": description,
            "startDate": start,
            "endDate": end,
            "direction": DIRECTIONS[code[0]],
            "scope": SCOPES[code[0]],
        }
        for index, (source, name) in enumerate(FLAGS, start=3):
            entry[name] = to_flag(values[index], code, source) == 1
        fuel = to_flag(values[10], code, "indComb", (0, 1, 2))
        entry["fuel"] = fuel != 0
        entry["fuelIndicator"] = fuel
        entry[EXCLUSIVE_FLAG[1]] = to_flag(values[11], code, EXCLUSIVE_FLAG[0]) == 1
        entries.append(entry)
    entries.sort(key=lambda entry: str(entry["code"]))
    codes = [entry["code"] for entry in entries]
    if len(set(codes)) != len(codes):
        raise SystemExit("Duplicate CFOP codes")
    return entries


BOOLEAN_FIELDS = [name for _, name in FLAGS] + ["fuel"]


def snake(name: str) -> str:
    """O nome camelCase em snake_case."""
    return re.sub(r"(?<!^)([A-Z])", r"_\1", name).lower()


def header_lines(prefix: str, source: str, version: str, retrieved: str) -> list[str]:
    """O cabeçalho de arquivo gerado, com o prefixo de comentário da linguagem."""
    lines = [
        "Gerado por scripts/data/cfop.py a partir da Tabela de CFOP oficial. Não edite.",
        "",
        f"Fonte: Portal da NF-e, Informe Técnico 2023.002 v{version}, Tabela de CFOP",
        f"(arquivo {source}), obtida em {retrieved} em:",
        f"  {URL}",
    ]
    return [f"{prefix} {line}".rstrip() for line in lines]


def ts_string(value: str) -> str:
    """Um literal de string do TypeScript entre aspas simples."""
    return "'" + value.replace("\\", "\\\\").replace("'", "\\'") + "'"


def write_ts(entries: list[dict[str, object]], head: list[str]) -> str:
    """O módulo TypeScript da tabela."""
    out = [*head, "", "import type { CfopInfo } from './types.js';", ""]
    out.append(
        "/** Todas as entradas da Tabela de CFOP, em ordem crescente de código. @internal */"
    )
    out.append("export const TABLE: readonly CfopInfo[] = [")
    for entry in entries:
        out.append("    {")
        for key in ("code", "formatted", "title", "description"):
            out.append(f"        {key}: {ts_string(str(entry[key]))},")
        out.append(f"        startDate: '{entry['startDate']}',")
        end = entry["endDate"]
        out.append(f"        endDate: {'null' if end is None else repr(str(end))},")
        out.append(f"        direction: '{entry['direction']}',")
        out.append(f"        scope: '{entry['scope']}',")
        for key in BOOLEAN_FIELDS:
            out.append(f"        {key}: {'true' if entry[key] else 'false'},")
        out.append(f"        fuelIndicator: {entry['fuelIndicator']},")
        flag = "true" if entry["ibsCbsOnlyTaxpayer"] else "false"
        out.append(f"        ibsCbsOnlyTaxpayer: {flag},")
        out.append("    },")
    out.append("];")
    return "\n".join(out) + "\n"


def php_string(value: str) -> str:
    """Um literal de string do PHP entre aspas simples."""
    return "'" + value.replace("\\", "\\\\").replace("'", "\\'") + "'"


def write_php(entries: list[dict[str, object]], head: list[str]) -> str:
    """A classe PHP da tabela.

    Um objeto por entrada, montado uma vez e guardado: uma constante com centenas de arrays
    perderia o formato de cada linha na análise do PHPStan.
    """
    out = [
        "<?php",
        "",
        "declare(strict_types=1);",
        "",
        *head,
        "",
        "namespace Capibr\\Cfop;",
        "",
        "/**",
        " * Todas as entradas da Tabela de CFOP, em ordem crescente de código.",
        " *",
        " * @internal",
        " */",
        "final class Table",
        "{",
        "    /** @var list<CfopInfo>|null */",
        "    private static ?array $all = null;",
        "",
        "    /**",
        "     * As entradas, montadas na primeira chamada (os objetos são imutáveis).",
        "     *",
        "     * @return list<CfopInfo>",
        "     */",
        "    public static function all(): array",
        "    {",
        "        return self::$all ??= [",
    ]
    for entry in entries:
        args = [php_string(str(entry[key])) for key in ("code", "formatted", "title")]
        args.append(php_string(str(entry["description"])))
        args.append(php_string(str(entry["startDate"])))
        end = entry["endDate"]
        args.append("null" if end is None else php_string(str(end)))
        args.append("CfopDirection::" + str(entry["direction"]).capitalize())
        args.append("CfopScope::" + str(entry["scope"]).capitalize())
        args += ["true" if entry[key] else "false" for key in BOOLEAN_FIELDS]
        args.append(str(entry["fuelIndicator"]))
        args.append("true" if entry["ibsCbsOnlyTaxpayer"] else "false")
        out.append("            new CfopInfo(" + ", ".join(args) + "),")
    out += ["        ];", "    }", "}"]
    return "\n".join(out) + "\n"


def py_date(value: object) -> str:
    """Um ``datetime.date`` como expressão Python (``None`` quando não há data)."""
    if value is None:
        return "None"
    assert isinstance(value, datetime.date)
    return f"date({value.year}, {value.month}, {value.day})"


def write_py(entries: list[dict[str, object]], head: list[str]) -> str:
    """O módulo Python da tabela."""
    out = [
        *head,
        '"""Todas as entradas da Tabela de CFOP, em ordem crescente de código (interno)."""',
        "",
        "from __future__ import annotations",
        "",
        "from datetime import date",
        "",
        "from capibr.cfop._info import CfopInfo",
        "",
        "TABLE: tuple[CfopInfo, ...] = (",
    ]
    for entry in entries:
        out.append("    CfopInfo(")
        for key in ("code", "formatted", "title", "description"):
            out.append(f"        {snake(key)}={json.dumps(entry[key], ensure_ascii=False)},")
        out.append(f"        start_date={py_date(entry['startDate'])},")
        out.append(f"        end_date={py_date(entry['endDate'])},")
        out.append(f"        direction={json.dumps(entry['direction'])},")
        out.append(f"        scope={json.dumps(entry['scope'])},")
        for key in BOOLEAN_FIELDS:
            out.append(f"        {snake(key)}={entry[key]},")
        out.append(f"        fuel_indicator={entry['fuelIndicator']},")
        out.append(f"        ibs_cbs_only_taxpayer={entry['ibsCbsOnlyTaxpayer']},")
        out.append("    ),")
    out.append(")")
    return "\n".join(out) + "\n"


def java_string(value: str) -> str:
    """Um literal de string do Java entre aspas duplas."""
    return '"' + value.replace("\\", "\\\\").replace('"', '\\"') + '"'


def java_date(value: object) -> str:
    """Um ``LocalDate`` como expressão Java (``null`` quando não há data)."""
    if value is None:
        return "null"
    assert isinstance(value, datetime.date)
    return f"LocalDate.of({value.year}, {value.month}, {value.day})"


def write_java(entries: list[dict[str, object]], head: list[str]) -> str:
    """A classe Java da tabela."""
    out = [
        *head,
        "package io.github.capibr.cfop;",
        "",
        "import java.time.LocalDate;",
        "import java.util.List;",
        "",
        "/** Todas as entradas da Tabela de CFOP, em ordem crescente de código. */",
        "final class Table {",
        "    /** As entradas, numa lista imutável. */",
        "    static final List<CfopInfo> ALL =",
        "            List.of(",
    ]
    items = []
    for entry in entries:
        args = [java_string(str(entry[key])) for key in ("code", "formatted", "title")]
        args.append(java_string(str(entry["description"])))
        args += [java_date(entry["startDate"]), java_date(entry["endDate"])]
        args.append(f"CfopDirection.{str(entry['direction']).upper()}")
        args.append(f"CfopScope.{str(entry['scope']).upper()}")
        args += ["true" if entry[key] else "false" for key in BOOLEAN_FIELDS]
        args.append(str(entry["fuelIndicator"]))
        args.append("true" if entry["ibsCbsOnlyTaxpayer"] else "false")
        items.append("                    new CfopInfo(" + ", ".join(args) + ")")
    out.append(",\n".join(items) + ");")
    out += ["", "    private Table() {}", "}"]
    return "\n".join(out) + "\n"


def update_spec(entries: list[dict[str, object]]) -> None:
    """Atualiza ``count`` e ``codes`` de spec/cfop.json, quando o arquivo existe."""
    path = ROOT / "spec" / "cfop.json"
    if not path.is_file():
        return
    spec = json.loads(path.read_text(encoding="utf-8"))
    spec["count"] = len(entries)
    spec["codes"] = [entry["code"] for entry in entries]
    path.write_text(json.dumps(spec, ensure_ascii=False, indent=4) + "\n", encoding="utf-8")


def main() -> None:
    """Lê a planilha e escreve os quatro arquivos."""
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("source", type=Path, help="a planilha .xlsx da Tabela de CFOP")
    parser.add_argument("--retrieved", required=True, help="a data em que ela foi obtida")
    parser.add_argument("--version", help="a versão do Informe Técnico, como 2.10")
    args = parser.parse_args()
    datetime.date.fromisoformat(args.retrieved)
    version = args.version
    if version is None:
        match = re.search(r"_v(\d+)_(\d+)", args.source.name)
        if match is None:
            raise SystemExit("Pass --version: the file name does not carry it")
        version = f"{match[1]}.{match[2]}"
    entries = load(args.source)
    name = args.source.name
    targets = {
        ROOT / "packages/js/cfop/src/table.ts": write_ts(
            entries, header_lines("//", name, version, args.retrieved)
        ),
        ROOT / "packages/php/cfop/src/Table.php": write_php(
            entries, header_lines("//", name, version, args.retrieved)
        ),
        ROOT / "packages/python/cfop/src/capibr/cfop/_table.py": write_py(
            entries, header_lines("#", name, version, args.retrieved)
        ),
        ROOT / "packages/java/cfop/src/main/java/io/github/capibr/cfop/Table.java": write_java(
            entries, header_lines("//", name, version, args.retrieved)
        ),
    }
    for target, text in targets.items():
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_text(text, encoding="utf-8")
        print(f"wrote {target.relative_to(ROOT)} ({len(entries)} entries)", file=sys.stderr)
    update_spec(entries)


if __name__ == "__main__":
    main()
