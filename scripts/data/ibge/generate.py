"""Escreve as tabelas embutidas do pacote ibge nas quatro linguagens.

Lê o relatório oficial de municípios da Divisão Territorial Brasileira (DTB) do IBGE, que fica
ao lado deste script, e escreve:

    packages/js/ibge/src/data.ts
    packages/php/ibge/src/Data.php
    packages/python/ibge/src/capibr/ibge/_data.py
    packages/java/ibge/src/main/java/io/github/capibr/ibge/Data.java

O CSV é o RELATORIO_DTB_BRASIL_2025_MUNICIPIOS.xls do IBGE convertido pelo LibreOffice, sem
outra mudança: seis linhas de título, uma linha de cabeçalho e uma linha por município. As
siglas das UFs e as cinco grandes regiões não estão no relatório; vêm da tabela fixa abaixo
(o primeiro dígito do código IBGE da UF é o da grande região).

Rode da raiz do repositório, só com a biblioteca padrão do Python 3.10+:

    python3 scripts/data/ibge/generate.py [caminho/do/relatorio.csv]

Depois rode os formatadores de cada linguagem (que não devem mudar nada) e revise o diff. O
script confere o dígito verificador de todo código e lista os que fogem da regra, e imprime as
contagens e os resumos SHA-256 que spec/ibge.json guarda.
"""

from __future__ import annotations

import csv
import hashlib
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[2]
DEFAULT_SOURCE = HERE / "RELATORIO_DTB_BRASIL_2025_MUNICIPIOS.csv"

SOURCE_NAME = "IBGE, Divisão Territorial Brasileira (DTB) 2025, relatório de municípios"
SOURCE_FILE = "RELATORIO_DTB_BRASIL_2025_MUNICIPIOS.xls"
SOURCE_URL = (
    "https://www.ibge.gov.br/geociencias/organizacao-do-territorio/estrutura-territorial/"
    "23701-divisao-territorial-brasileira.html"
)
REFERENCE_DATE = "31/12/2025"

HEADER = [
    "UF",
    "Nome_UF",
    "Região Geográfica Intermediária",
    "Nome Região Geográfica Intermediária",
    "Região Geográfica Imediata",
    "Nome Região Geográfica Imediata",
    "Município",
    "Código Município Completo",
    "Nome_Município",
]

# A sigla de cada UF pelo código IBGE (o relatório traz só o código e o nome).
UF_BY_CODE = {
    11: "RO",
    12: "AC",
    13: "AM",
    14: "RR",
    15: "PA",
    16: "AP",
    17: "TO",
    21: "MA",
    22: "PI",
    23: "CE",
    24: "RN",
    25: "PB",
    26: "PE",
    27: "AL",
    28: "SE",
    29: "BA",
    31: "MG",
    32: "ES",
    33: "RJ",
    35: "SP",
    41: "PR",
    42: "SC",
    43: "RS",
    50: "MS",
    51: "MT",
    52: "GO",
    53: "DF",
}

# A grande região pelo primeiro dígito do código da UF.
REGION_BY_DIGIT = {1: "Norte", 2: "Nordeste", 3: "Sudeste", 4: "Sul", 5: "Centro-Oeste"}

# Linhas de cada bloco de texto do Java: um literal de string do Java cabe em 65.535 bytes.
JAVA_ROWS_PER_BLOCK = 1500


def check_digit(first_six: str) -> int:
    """O dígito verificador do código de município: pesos 1 e 2, somando os dígitos."""
    total = 0
    for index, char in enumerate(first_six):
        product = int(char) * (1 if index % 2 == 0 else 2)
        total += product // 10 + product % 10
    return (10 - total % 10) % 10


def read(source: Path) -> dict[str, object]:
    """Lê o relatório e devolve as quatro tabelas, ordenadas por código."""
    with source.open(encoding="utf-8", newline="") as handle:
        lines = list(csv.reader(handle))
    header_at = next(i for i, line in enumerate(lines) if line[:1] == ["UF"])
    if lines[header_at] != HEADER:
        raise SystemExit(f"unexpected header: {lines[header_at]}")
    rows = [line for line in lines[header_at + 1 :] if any(line)]

    states: dict[int, tuple[int, str, str, str]] = {}
    intermediate: dict[int, tuple[int, str]] = {}
    immediate: dict[int, tuple[int, str, int]] = {}
    municipalities: dict[int, tuple[int, str, int]] = {}
    for row in rows:
        uf_code, uf_name, inter_code, inter_name, imm_code, imm_name, short, code, name = row
        state = int(uf_code)
        if not (code.startswith(uf_code) and code[2:7] == short and len(code) == 7):
            raise SystemExit(f"inconsistent code: {row}")
        if not (inter_code.startswith(uf_code) and imm_code.startswith(uf_code)):
            raise SystemExit(f"inconsistent region code: {row}")
        entry = (state, UF_BY_CODE[state], uf_name, REGION_BY_DIGIT[state // 10])
        if states.setdefault(state, entry) != entry:
            raise SystemExit(f"state {state} has two names")
        pair = (int(inter_code), inter_name)
        if intermediate.setdefault(int(inter_code), pair) != pair:
            raise SystemExit(f"intermediate region {inter_code} has two names")
        triple = (int(imm_code), imm_name, int(inter_code))
        if immediate.setdefault(int(imm_code), triple) != triple:
            raise SystemExit(f"immediate region {imm_code} is not unique")
        if int(code) in municipalities:
            raise SystemExit(f"municipality {code} appears twice")
        municipalities[int(code)] = (int(code), name, int(imm_code))

    for text in [
        *(s[2] for s in states.values()),
        *(r[1] for r in intermediate.values()),
        *(r[1] for r in immediate.values()),
        *(m[1] for m in municipalities.values()),
    ]:
        if text != text.strip() or "|" in text or "\\" in text or '"' in text or "\n" in text:
            raise SystemExit(f"name needs escaping: {text!r}")

    return {
        "states": [states[k] for k in sorted(states)],
        "intermediate": [intermediate[k] for k in sorted(intermediate)],
        "immediate": [immediate[k] for k in sorted(immediate)],
        "municipalities": [municipalities[k] for k in sorted(municipalities)],
    }


def header_lines(prefix: str, generator_note: str, tables: dict[str, list[tuple]]) -> list[str]:
    """O cabeçalho comum dos arquivos gerados, como comentários de linha."""
    counts = (
        f"{len(tables['states'])} UFs, {len(tables['intermediate'])} regiões geográficas"
        f" intermediárias, {len(tables['immediate'])} imediatas e"
        f" {len(tables['municipalities'])} municípios."
    )
    return [
        f"{prefix} {generator_note}",
        prefix,
        f"{prefix} Fonte: {SOURCE_NAME}",
        f"{prefix} ({SOURCE_FILE}), data base {REFERENCE_DATE}, em:",
        f"{prefix}   {SOURCE_URL}",
        f"{prefix} {counts}",
    ]


NOTE = "Gerado por scripts/data/ibge/generate.py a partir do relatório oficial. Não edite."


def js_string(value: str) -> str:
    """Um literal de string como o Prettier do repositório escreve (aspas simples)."""
    return f'"{value}"' if "'" in value else f"'{value}'"


def php_string(value: str) -> str:
    """Um literal de string do PHP entre aspas simples."""
    return "'" + value.replace("\\", "\\\\").replace("'", "\\'") + "'"


def py_string(value: str) -> str:
    """Um literal de string do Python entre aspas duplas."""
    return json.dumps(value, ensure_ascii=False)


def literal(value: object, quote) -> str:
    """Um inteiro como está, uma string pelo citador da linguagem."""
    return str(value) if isinstance(value, int) else quote(value)


def write_js(tables: dict[str, list[tuple]]) -> str:
    """O módulo TypeScript das tabelas."""
    def block(name: str, doc: str, kind: str, rows: list[tuple]) -> list[str]:
        out = [f"/** {doc} @internal */", f"export const {name}: readonly {kind}[] = ["]
        out += [f"    [{', '.join(literal(v, js_string) for v in row)}]," for row in rows]
        return [*out, "];", ""]

    lines = [*header_lines("//", NOTE, tables), ""]
    lines += block(
        "STATES",
        "As UFs, em ordem de código: código, sigla, nome e grande região.",
        "StateRow",
        tables["states"],
    )
    lines += block(
        "INTERMEDIATE_REGIONS",
        "As regiões geográficas intermediárias, em ordem de código: código e nome.",
        "IntermediateRegionRow",
        tables["intermediate"],
    )
    lines += block(
        "IMMEDIATE_REGIONS",
        "As regiões geográficas imediatas, em ordem de código: código, nome e a intermediária.",
        "ImmediateRegionRow",
        tables["immediate"],
    )
    lines += block(
        "MUNICIPALITIES",
        "Os municípios, em ordem de código: código, nome e a região imediata.",
        "MunicipalityRow",
        tables["municipalities"],
    )
    types = [
        "/** Código, sigla, nome e grande região de uma UF. @internal */",
        "export type StateRow = readonly [number, string, string, Region];",
        "",
        "/** Código e nome de uma região geográfica intermediária. @internal */",
        "export type IntermediateRegionRow = readonly [number, string];",
        "",
        "/** Código, nome e região intermediária de uma região geográfica imediata. @internal */",
        "export type ImmediateRegionRow = readonly [number, string, number];",
        "",
        "/** Código, nome e região imediata de um município. @internal */",
        "export type MunicipalityRow = readonly [number, string, number];",
        "",
    ]
    head = lines[:7]
    return "\n".join(
        [*head, "import type { Region } from './types.js';", "", *types, *lines[7:]]
    )


def write_php(tables: dict[str, list[tuple]]) -> str:
    """A classe PHP das tabelas, com o código como chave de cada linha."""

    def block(name: str, doc: str, shape: str, rows: list[tuple]) -> list[str]:
        out = [
            "    /**",
            f"     * {doc}",
            "     *",
            f"     * @var array<int, {shape}>",
            "     */",
            f"    public const {name} = [",
        ]
        for code, *rest in rows:
            value = (
                literal(rest[0], php_string)
                if len(rest) == 1
                else f"[{', '.join(literal(v, php_string) for v in rest)}]"
            )
            out.append(f"        {code} => {value},")
        return [*out, "    ];"]

    lines = [
        "<?php",
        "",
        "declare(strict_types=1);",
        "",
        *header_lines("//", NOTE, tables),
        "",
        "namespace Capibr\\Ibge;",
        "",
        "/**",
        " * As tabelas da Divisão Territorial Brasileira, em ordem de código, com o código como chave.",
        " *",
        " * @internal",
        " */",
        "final class Data",
        "{",
    ]
    lines += block(
        "STATES",
        "As UFs: sigla, nome e grande região.",
        "array{string, string, string}",
        tables["states"],
    )
    lines.append("")
    lines += block(
        "INTERMEDIATE_REGIONS",
        "As regiões geográficas intermediárias: o nome.",
        "string",
        tables["intermediate"],
    )
    lines.append("")
    lines += block(
        "IMMEDIATE_REGIONS",
        "As regiões geográficas imediatas: nome e a intermediária.",
        "array{string, int}",
        tables["immediate"],
    )
    lines.append("")
    lines += block(
        "MUNICIPALITIES",
        "Os municípios: nome e a região imediata.",
        "array{string, int}",
        tables["municipalities"],
    )
    return "\n".join([*lines, "}", ""])


def write_python(tables: dict[str, list[tuple]]) -> str:
    """O módulo Python das tabelas."""
    def block(name: str, kind: str, doc: str, rows: list[tuple]) -> list[str]:
        out = [f"{name}: tuple[{kind}, ...] = ("]
        out += [f"    ({', '.join(literal(v, py_string) for v in row)})," for row in rows]
        return [*out, ")", f'"""{doc}"""', ""]

    lines = [
        *header_lines("#", NOTE, tables),
        '"""As tabelas da Divisão Territorial Brasileira, em ordem de código (interno)."""',
        "",
        "from __future__ import annotations",
        "",
    ]
    lines += block(
        "STATES",
        "tuple[int, str, str, str]",
        "As UFs: código, sigla, nome e grande região.",
        tables["states"],
    )
    lines += [""] + block(
        "INTERMEDIATE_REGIONS",
        "tuple[int, str]",
        "As regiões geográficas intermediárias: código e nome.",
        tables["intermediate"],
    )
    lines += [""] + block(
        "IMMEDIATE_REGIONS",
        "tuple[int, str, int]",
        "As regiões geográficas imediatas: código, nome e a intermediária.",
        tables["immediate"],
    )
    lines += [""] + block(
        "MUNICIPALITIES",
        "tuple[int, str, int]",
        "Os municípios: código, nome e a região imediata.",
        tables["municipalities"],
    )
    return "\n".join(lines).rstrip("\n") + "\n"


def write_java(tables: dict[str, list[tuple]]) -> str:
    """A classe Java das tabelas, em blocos de texto (uma linha por entrada, campos com |)."""
    def text_block(name: str, doc: str, rows: list[tuple]) -> list[str]:
        out = [f"    /** {doc} */", f'    static final String {name} =', '            """']
        out += ["            " + "|".join(str(v) for v in row) for row in rows]
        return [*out, '            """;']

    municipalities = tables["municipalities"]
    blocks = [
        municipalities[i : i + JAVA_ROWS_PER_BLOCK]
        for i in range(0, len(municipalities), JAVA_ROWS_PER_BLOCK)
    ]
    # O google-java-format põe numa linha própria, depois de uma linha vazia de comentário, o
    # comentário que não cabe em 100 colunas: o URL da fonte.
    header = [
        f"//\n// {line[5:]}" if line.startswith("//   https://") else line
        for line in header_lines("//", NOTE, tables)
    ]
    lines = [
        *header,
        "",
        "package io.github.capibr.ibge;",
        "",
        "/**",
        " * As tabelas da Divisão Territorial Brasileira, em ordem de código, uma entrada por linha e os",
        " * campos separados por {@code |} (interno). Os municípios vêm em blocos, porque um literal de",
        " * string do Java cabe em 65.535 bytes.",
        " */",
        "final class Data {",
    ]
    lines += text_block(
        "STATES", "As UFs: código, sigla, nome e grande região.", tables["states"]
    )
    lines.append("")
    lines += text_block(
        "INTERMEDIATE_REGIONS",
        "As regiões geográficas intermediárias: código e nome.",
        tables["intermediate"],
    )
    lines.append("")
    lines += text_block(
        "IMMEDIATE_REGIONS",
        "As regiões geográficas imediatas: código, nome e a intermediária.",
        tables["immediate"],
    )
    for index, rows in enumerate(blocks):
        lines.append("")
        lines += text_block(
            f"MUNICIPALITIES_{index}",
            f"Os municípios, parte {index + 1} de {len(blocks)}: código, nome e a região imediata.",
            rows,
        )
    lines += [
        "",
        "    /** Todos os blocos de municípios, na ordem. */",
        "    static final String[] MUNICIPALITIES = {",
        "        " + ", ".join(f"MUNICIPALITIES_{i}" for i in range(len(blocks))),
        "    };",
        "",
        "    private Data() {}",
        "}",
        "",
    ]
    return "\n".join(lines)


def digest(lines: list[str]) -> str:
    """O SHA-256 das linhas, cada uma terminada por quebra de linha."""
    return hashlib.sha256("".join(f"{line}\n" for line in lines).encode("utf-8")).hexdigest()


def main() -> None:
    """Lê o relatório, escreve as quatro tabelas e imprime o que o spec guarda."""
    source = Path(sys.argv[1]) if len(sys.argv) > 1 else DEFAULT_SOURCE
    tables = read(source)
    targets = {
        ROOT / "packages/js/ibge/src/data.ts": write_js(tables),
        ROOT / "packages/php/ibge/src/Data.php": write_php(tables),
        ROOT / "packages/python/ibge/src/capibr/ibge/_data.py": write_python(tables),
        ROOT / "packages/java/ibge/src/main/java/io/github/capibr/ibge/Data.java": write_java(
            tables
        ),
    }
    for path, text in targets.items():
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(text, encoding="utf-8")
        print(f"wrote {path.relative_to(ROOT)}")

    inter = {code: name for code, name in tables["intermediate"]}
    imm = {code: (name, parent) for code, name, parent in tables["immediate"]}
    uf = {code: abbr for code, abbr, _, _ in tables["states"]}
    exceptions = [
        (code, name)
        for code, name, _ in tables["municipalities"]
        if check_digit(str(code)[:6]) != code % 10
    ]
    state_lines = ["|".join(str(v) for v in row) for row in tables["states"]]
    municipality_lines = [
        "|".join(
            str(v)
            for v in (
                code,
                name,
                uf[code // 100000],
                imm[region][1],
                inter[imm[region][1]],
                region,
                imm[region][0],
            )
        )
        for code, name, region in tables["municipalities"]
    ]
    print(
        json.dumps(
            {
                "stateCount": len(tables["states"]),
                "intermediateRegionCount": len(tables["intermediate"]),
                "immediateRegionCount": len(tables["immediate"]),
                "municipalityCount": len(tables["municipalities"]),
                "statesSha256": digest(state_lines),
                "municipalitiesSha256": digest(municipality_lines),
                "checkDigitExceptions": [code for code, _ in exceptions],
            },
            ensure_ascii=False,
            indent=4,
        )
    )
    for code, name in exceptions:
        print(f"check digit outside the rule: {code} {name}", file=sys.stderr)


if __name__ == "__main__":
    main()
