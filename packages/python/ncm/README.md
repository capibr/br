<p align="center">
  <a href="https://capibr.github.io/bibliotecas/ncm"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="96" alt="Capi, a capivara da Capibr"></a>
</p>

<h1 align="center">capibr-ncm</h1>

<p align="center">
  <strong>A tabela NCM vigente, com hierarquia, busca e vigências, para Python.</strong><br>
  Offline, sem dependências de terceiros e com a mesma API em TypeScript, PHP e Java.
</p>

<p align="center">
  <a href="https://pypi.org/project/capibr-ncm/"><img src="https://img.shields.io/pypi/v/capibr-ncm?style=flat-square&color=1F9D55&label=pypi" alt="Versão no PyPI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/capibr/br/ci.yml?branch=main&style=flat-square&label=CI" alt="CI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/badge/cobertura-100%25-1F9D55?style=flat-square" alt="Cobertura 100%"></a>
  <a href="https://www.python.org"><img src="https://img.shields.io/pypi/pyversions/capibr-ncm?style=flat-square&color=15402A" alt="Python"></a>
  <a href="https://github.com/capibr/br/blob/main/packages/python/ncm/LICENSE"><img src="https://img.shields.io/badge/licen%C3%A7a-MIT-0E2A1B?style=flat-square" alt="Licença MIT"></a>
</p>

<p align="center">
  <a href="https://capibr.github.io/bibliotecas/ncm"><b>Documentação</b></a> ·
  <a href="https://capibr.github.io/ferramentas/#ncm">Testar no navegador</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/js/ncm">TypeScript</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/php/ncm">PHP</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/java/ncm">Java</a>
</p>

<br>

A Nomenclatura Comum do Mercosul (NCM) vem embutida no pacote, com a descrição, o início da vigência
e os itens acima de cada código, a formatação, a busca por texto e as vigências desde 2022-04-01.

## Instalação

```sh
pip install capibr-ncm
```

Python 3.10 ou mais recente. Sem dependências. O pacote traz tipos (`py.typed`).

## Uso

```python
import datetime

from capibr import ncm

ncm.is_valid("0101.21.00")  # True
ncm.is_valid("0101")  # False, só um código de oito dígitos vale

info = ncm.find("0101.21.00")
info.description  # 'Reprodutores de raça pura'
info.start_date  # datetime.date(2022, 4, 1)
[item.code for item in info.hierarchy]  # ['01', '0101', '01012']
info.to_dict()  # as chaves do TypeScript, com a data como 'yyyy-mm-dd'

ncm.format("01012100")  # '0101.21.00'
ncm.chapter("2203.00.00").description  # 'Bebidas, líquidos alcoólicos e vinagres.'

[item.code for item in ncm.search("cavalos")]  # ['01012100', '01012900', '01013000', '01019000']

ncm.is_valid_on("0207.12.00", "2023-03-31")  # True, saiu da tabela em 2023-04-01
ncm.is_valid_on("0207.12.10", datetime.date(2023, 4, 1))  # True
```

## API

| Python                    | TypeScript              | O que faz                                                      |
| ------------------------- | ----------------------- | -------------------------------------------------------------- |
| `is_valid(code)`          | `isValid(code)`         | `True` quando é um código de oito dígitos da tabela vigente    |
| `find(code)`              | `find(code)`            | `NcmInfo` do item de qualquer nível, ou `None`                 |
| `format(code)`            | `format(code)`          | O código com os pontos da tabela, ou `None`                    |
| `chapter(code)`           | `chapter(code)`         | `NcmItem` do capítulo, ou `None`                               |
| `search(text, limit=20)`  | `search(text, limit)`   | `list[NcmInfo]` com todas as palavras de `text`, até `limit`   |
| `is_valid_on(code, date)` | `isValidOn(code, date)` | `True` quando o código de oito dígitos estava em vigor na data |

`NcmItem` e `NcmInfo` são dataclasses congeladas; em `NcmInfo`, `start_date` é um `datetime.date`
e `hierarchy` uma tupla, e `to_dict()` dá as chaves e a data `yyyy-mm-dd` das outras linguagens.
`date` é um `datetime.date` (um `datetime` vale pelo próprio ano, mês e dia) ou uma string
`yyyy-mm-dd`. `search()` lança `ValueError` para um limite que não é inteiro positivo, e
`is_valid_on()` também, para uma data que não é do calendário ou é anterior a 2022-04-01
(`TypeError` para um valor de outro tipo).

## Como um código é lido

Um código vai só em dígitos (`01012100`) ou com os pontos da tabela oficial (`0101.21.00`). Os
níveis são o capítulo (2 dígitos, `01`), a posição (4, `0101`), as subposições (5 e 6, `0101.2` e
`0101.21`), o item (7, `0101.21.1`) e o subitem (8, `0101.21.00`), o código que vai na nota fiscal.
Das pontas saem só espaço, tabulação, quebra de linha, retorno de carro, NUL e tabulação vertical
(o que o `trim()` do PHP tira); qualquer outro caractere, um ponto fora do lugar ou dígitos que não
são ASCII deixam o valor sem forma de código.

- A validação aceita só um código de oito dígitos que está na tabela vigente.
- A consulta devolve um item de qualquer nível que está na tabela, com a descrição, o início da
  vigência e a hierarquia: os itens acima dele, do capítulo ao item imediatamente acima, só os que
  existem na tabela (`0409.00.00`, Mel natural, fica direto sob o capítulo `04`, porque a posição
  `0409` não se divide).
- A formatação e o capítulo olham só a forma do código, não se ele existe na tabela.
- A busca devolve códigos de oito dígitos, em ordem de código, cuja descrição somada às dos itens
  acima dele (menos a do capítulo) contém todas as palavras do texto. Caixa e acentos não contam:
  as letras ASCII vão para minúsculas, as letras acentuadas do Latin-1 (e o `ẽ`) perdem o acento e
  os acentos combinantes (U+0300 a U+036F) saem. As palavras são separadas por espaços em branco
  ASCII. O limite padrão é 20 códigos, e um limite menor que 1 é um erro.
- A vigência numa data lê a tabela vigente, a partir do início da vigência de cada código, e os
  períodos encerrados desde 2022-04-01, a entrada em vigor da NCM 2022. Uma data anterior a
  2022-04-01 é um erro, porque o histórico embutido não a cobre.

## Fonte

A tabela é a Tabela NCM do Portal Único Siscomex
(`https://portalunico.siscomex.gov.br/classif/#/nomenclatura/tabela`), "Vigente em 24/12/2026",
com a Resolução Gecex nº 948/2026 como último ato, exportada em 24/12/2026: 15.157 itens, dos
quais 10.516 códigos de oito dígitos, em 96 capítulos, mais 72 períodos encerrados de códigos de
oito dígitos do histórico desde 01/04/2022. A exportação de tabelas futuras estava vazia nessa
data.

As descrições vêm como a tabela as escreve, sem os travessões que marcam o recuo e sem as marcas
de itálico, subscrito e sobrescrito. A tabela embutida é gerada por `scripts/data/ncm.mjs`, na
raiz do repositório, a partir dos arquivos JSON exportados do portal
(`node scripts/data/ncm.mjs <pasta> <aaaammdd>`), que escreve o mesmo texto para as quatro
linguagens. Quando a Gecex publicar uma nova resolução, os arquivos são exportados de novo e o
script roda outra vez.

## Licença

[MIT](https://github.com/capibr/br/blob/main/packages/python/ncm/LICENSE) · Parte da
[Capibr](https://github.com/capibr), ferramentas abertas para o que só existe no Brasil.
