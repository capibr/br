<p align="center">
  <a href="https://capibr.github.io/bibliotecas/ncm"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="96" alt="Capi, a capivara da Capibr"></a>
</p>

<h1 align="center">@capibr/ncm</h1>

<p align="center">
  <strong>A tabela NCM vigente, com hierarquia, busca e vigências, para TypeScript e JavaScript.</strong><br>
  Offline, sem dependências de terceiros e com a mesma API em PHP, Python e Java.
</p>

<p align="center">
  <a href="https://www.npmjs.com/package/@capibr/ncm"><img src="https://img.shields.io/npm/v/@capibr/ncm?style=flat-square&color=1F9D55&label=npm" alt="Versão no npm"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/capibr/br/ci.yml?branch=main&style=flat-square&label=CI" alt="CI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/badge/cobertura-100%25-1F9D55?style=flat-square" alt="Cobertura 100%"></a>
  <a href="https://nodejs.org"><img src="https://img.shields.io/node/v/@capibr/ncm?style=flat-square&color=15402A" alt="Node.js"></a>
  <a href="https://github.com/capibr/br/blob/main/packages/js/ncm/LICENSE"><img src="https://img.shields.io/badge/licen%C3%A7a-MIT-0E2A1B?style=flat-square" alt="Licença MIT"></a>
</p>

<p align="center">
  <a href="https://capibr.github.io/bibliotecas/ncm"><b>Documentação</b></a> ·
  <a href="https://capibr.github.io/ferramentas/#ncm">Testar no navegador</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/php/ncm">PHP</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/python/ncm">Python</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/java/ncm">Java</a>
</p>

<br>

A Nomenclatura Comum do Mercosul (NCM) vem embutida no pacote, com a descrição, o início da vigência
e os itens acima de cada código, a formatação, a busca por texto e as vigências desde 2022-04-01.

## Instalação

```sh
npm install @capibr/ncm
```

Node.js 22 ou mais recente. Pacote ESM com tipos incluídos; em CommonJS, `require('@capibr/ncm')`
funciona a partir do Node.js 22.12. Sem dependências.

## Uso

```ts
import { chapter, find, format, isValid, isValidOn, search } from '@capibr/ncm';

isValid('0101.21.00'); // true
isValid('01012100'); // true
isValid('0101'); // false, só um código de oito dígitos vale
isValid('0101.21.01'); // false, não está na tabela

find('0101.21.00');
// {
//     code: '01012100',
//     formatted: '0101.21.00',
//     description: 'Reprodutores de raça pura',
//     startDate: '2022-04-01',
//     hierarchy: [
//         { code: '01', formatted: '01', description: 'Animais vivos.' },
//         { code: '0101', formatted: '0101', description: 'Cavalos, asininos e muares, vivos.' },
//         { code: '01012', formatted: '0101.2', description: 'Cavalos:' },
//     ],
// }

format('01012100'); // '0101.21.00'
format('010121'); // '0101.21'
chapter('2203.00.00')?.description; // 'Bebidas, líquidos alcoólicos e vinagres.'

search('cavalos').map((item) => item.code); // ['01012100', '01012900', '01013000', '01019000']
search('CAFÉ torrado', 3).map((item) => item.formatted);
// ['0901.11.10', '0901.11.90', '0901.12.00']

isValidOn('0207.12.00', '2023-03-31'); // true, saiu da tabela em 2023-04-01
isValidOn('0207.12.00', '2023-04-01'); // false
isValidOn('0207.12.10', new Date(2023, 3, 1)); // true
```

## API

| Função                  | Devolve           | O que faz                                                                    |
| ----------------------- | ----------------- | ---------------------------------------------------------------------------- |
| `isValid(code)`         | `boolean`         | `true` quando é um código de oito dígitos da tabela vigente                  |
| `find(code)`            | `NcmInfo \| null` | O item de qualquer nível, com `startDate` e `hierarchy`, ou `null`           |
| `format(code)`          | `string \| null`  | O código com os pontos da tabela, ou `null` quando não tem forma de código   |
| `chapter(code)`         | `NcmItem \| null` | O capítulo (dois primeiros dígitos) de um código, ou `null`                  |
| `search(text, limit?)`  | `NcmInfo[]`       | Os códigos de oito dígitos com todas as palavras de `text`, até `limit` (20) |
| `isValidOn(code, date)` | `boolean`         | `true` quando o código de oito dígitos estava em vigor na data               |

`NcmItem` tem `code` (só dígitos), `formatted` e `description`; `NcmInfo` soma `startDate`
(`yyyy-mm-dd`) e `hierarchy` (`NcmItem[]`). `date` é uma string `yyyy-mm-dd` ou um `Date`, lido com
o ano, o mês e o dia locais. `search()` lança `RangeError` para um limite que não é inteiro
positivo, e `isValidOn()` lança `RangeError` para uma data que não é do calendário ou é anterior a
2022-04-01 (`TypeError` para um valor que não é string nem `Date`).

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

[MIT](https://github.com/capibr/br/blob/main/packages/js/ncm/LICENSE) · Parte da
[Capibr](https://github.com/capibr), ferramentas abertas para o que só existe no Brasil.
