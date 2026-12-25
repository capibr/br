<p align="center"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="72" alt="Capibr"></p>

# capibr-ncm (Java)

A Nomenclatura Comum do Mercosul (NCM) para Java: a tabela vigente embutida no pacote, com a
descrição, o início da vigência e os itens acima de cada código, a formatação, a busca por texto e
as vigências desde 2022-04-01. Funciona offline. A mesma API existe em TypeScript
([`@capibr/ncm`](https://github.com/capibr/br/tree/main/packages/js/ncm)), em PHP
([`capibr/ncm`](https://github.com/capibr/br/tree/main/packages/php/ncm)) e em Python
([`capibr-ncm`](https://github.com/capibr/br/tree/main/packages/python/ncm)).

**Documentação completa: [capibr.github.io/bibliotecas/ncm](https://capibr.github.io/bibliotecas/ncm)**

## Instalação

<!-- x-release-please-start-version -->

Maven:

```xml
<dependency>
    <groupId>io.github.capibr</groupId>
    <artifactId>capibr-ncm</artifactId>
    <version>0.1.0</version>
</dependency>
```

Gradle:

```kotlin
implementation("io.github.capibr:capibr-ncm:0.1.0")
```

<!-- x-release-please-end -->

Java 17 ou mais recente. Sem dependências. O jar é o módulo `io.github.capibr.ncm`.

## Uso

```java
import io.github.capibr.ncm.Ncm;
import io.github.capibr.ncm.NcmInfo;
import java.time.LocalDate;

Ncm.isValid("0101.21.00"); // true
Ncm.isValid("0101"); // false, só um código de oito dígitos vale

NcmInfo info = Ncm.find("0101.21.00").orElseThrow();
info.description(); // "Reprodutores de raça pura"
info.startDate(); // 2022-04-01
info.hierarchy().get(1).formatted(); // "0101"
info.toMap(); // as chaves do TypeScript, com a data como "yyyy-mm-dd"

Ncm.format("01012100"); // Optional[0101.21.00]
Ncm.chapter("2203.00.00").orElseThrow().description();
// "Bebidas, líquidos alcoólicos e vinagres."

Ncm.search("cavalos").stream().map(NcmInfo::code).toList();
// [01012100, 01012900, 01013000, 01019000]

Ncm.isValidOn("0207.12.00", "2023-03-31"); // true, saiu da tabela em 2023-04-01
Ncm.isValidOn("0207.12.10", LocalDate.of(2023, 4, 1)); // true
```

## API

| Java                        | TypeScript              | O que faz                                                         |
| --------------------------- | ----------------------- | ----------------------------------------------------------------- |
| `Ncm.isValid(code)`         | `isValid(code)`         | `true` quando é um código de oito dígitos da tabela vigente       |
| `Ncm.find(code)`            | `find(code)`            | `Optional<NcmInfo>` do item de qualquer nível                     |
| `Ncm.format(code)`          | `format(code)`          | `Optional<String>` com o código nos pontos da tabela              |
| `Ncm.chapter(code)`         | `chapter(code)`         | `Optional<NcmItem>` do capítulo                                   |
| `Ncm.search(text[, limit])` | `search(text, limit)`   | `List<NcmInfo>` com todas as palavras de `text`, até `limit` (20) |
| `Ncm.isValidOn(code, date)` | `isValidOn(code, date)` | `true` quando o código de oito dígitos estava em vigor na data    |

`NcmItem` e `NcmInfo` são records com `toMap()`; em `NcmInfo`, `startDate()` é um `LocalDate` e
`hierarchy()` uma lista imutável. `date` é um `LocalDate` ou uma string `yyyy-mm-dd`. Um código
`null` vale como um valor sem forma de código. `search()` lança `IllegalArgumentException` para um
limite menor que 1, e `isValidOn()` também, para uma data `null`, que não é do calendário, é
anterior a 2022-04-01 ou tem ano depois de 9999.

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

[MIT](LICENSE)
