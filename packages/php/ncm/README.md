<p align="center">
  <a href="https://capibr.github.io/bibliotecas/ncm"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="96" alt="Capi, a capivara da Capibr"></a>
</p>

<h1 align="center">capibr/ncm</h1>

<p align="center">
  <strong>A tabela NCM vigente, com hierarquia, busca e vigências, para PHP.</strong><br>
  Offline, sem dependências de terceiros e com a mesma API em TypeScript, Python e Java.
</p>

<p align="center">
  <a href="https://packagist.org/packages/capibr/ncm"><img src="https://img.shields.io/packagist/v/capibr/ncm?style=flat-square&color=1F9D55&label=packagist" alt="Versão no Packagist"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/capibr/br/ci.yml?branch=main&style=flat-square&label=CI" alt="CI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/badge/cobertura-100%25-1F9D55?style=flat-square" alt="Cobertura 100%"></a>
  <a href="https://www.php.net"><img src="https://img.shields.io/packagist/dependency-v/capibr/ncm/php?style=flat-square&color=15402A&label=php" alt="PHP"></a>
  <a href="https://github.com/capibr/br/blob/main/packages/php/ncm/LICENSE"><img src="https://img.shields.io/badge/licen%C3%A7a-MIT-0E2A1B?style=flat-square" alt="Licença MIT"></a>
</p>

<p align="center">
  <a href="https://capibr.github.io/bibliotecas/ncm"><b>Documentação</b></a> ·
  <a href="https://capibr.github.io/ferramentas/#ncm">Testar no navegador</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/js/ncm">TypeScript</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/python/ncm">Python</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/java/ncm">Java</a>
</p>

<br>

A Nomenclatura Comum do Mercosul (NCM) vem embutida no pacote, com a descrição, o início da vigência
e os itens acima de cada código, a formatação, a busca por texto e as vigências desde 2022-04-01.

## Instalação

```sh
composer require capibr/ncm
```

PHP 8.3 ou mais recente. Sem dependências.

## Uso

```php
use Capibr\Ncm\Ncm;

Ncm::isValid('0101.21.00'); // true
Ncm::isValid('0101');       // false, só um código de oito dígitos vale

$info = Ncm::find('0101.21.00');
$info->description;            // 'Reprodutores de raça pura'
$info->startDate;              // '2022-04-01'
$info->hierarchy[1]->formatted; // '0101'
$info->toArray();              // as chaves do TypeScript, com a hierarquia em arrays

Ncm::format('01012100');         // '0101.21.00'
Ncm::chapter('2203.00.00')?->description; // 'Bebidas, líquidos alcoólicos e vinagres.'

array_map(fn ($item) => $item->code, Ncm::search('cavalos'));
// ['01012100', '01012900', '01013000', '01019000']

Ncm::isValidOn('0207.12.00', '2023-03-31'); // true, saiu da tabela em 2023-04-01
Ncm::isValidOn('0207.12.10', new DateTimeImmutable('2023-04-01')); // true
```

## API

| PHP                            | TypeScript              | O que faz                                                           |
| ------------------------------ | ----------------------- | ------------------------------------------------------------------- |
| `Ncm::isValid($code)`          | `isValid(code)`         | `true` quando é um código de oito dígitos da tabela vigente         |
| `Ncm::find($code)`             | `find(code)`            | `NcmInfo` do item de qualquer nível, ou `null`                      |
| `Ncm::format($code)`           | `format(code)`          | O código com os pontos da tabela, ou `null`                         |
| `Ncm::chapter($code)`          | `chapter(code)`         | `NcmItem` do capítulo, ou `null`                                    |
| `Ncm::search($text, $limit)`   | `search(text, limit)`   | `list<NcmInfo>` com todas as palavras de `$text`, até `$limit` (20) |
| `Ncm::isValidOn($code, $date)` | `isValidOn(code, date)` | `true` quando o código de oito dígitos estava em vigor na data      |

`NcmItem` e `NcmInfo` são classes `readonly` com as propriedades do TypeScript e `toArray()`.
`$date` é uma string `Y-m-d` ou um `DateTimeInterface`, lido com o próprio ano, mês e dia.
`search()` lança `InvalidArgumentException` para um limite menor que 1, e `isValidOn()` também,
para uma data que não é do calendário ou é anterior a 2022-04-01.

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

[MIT](https://github.com/capibr/br/blob/main/packages/php/ncm/LICENSE) · Parte da
[Capibr](https://github.com/capibr), ferramentas abertas para o que só existe no Brasil.
