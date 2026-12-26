<p align="center">
  <a href="https://capibr.github.io/bibliotecas/banks"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="96" alt="Capi, a capivara da Capibr"></a>
</p>

<h1 align="center">capibr-banks (Java)</h1>

<p align="center">
  <strong>Os participantes do STR, com busca pelo código COMPE e pelo ISPB, para Java.</strong><br>
  Offline, sem dependências de terceiros e com a mesma API em TypeScript, PHP e Python.
</p>

<p align="center">
  <a href="https://central.sonatype.com/artifact/io.github.capibr/capibr-banks"><img src="https://img.shields.io/maven-central/v/io.github.capibr/capibr-banks?style=flat-square&color=1F9D55&label=maven%20central" alt="Versão no Maven Central"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/capibr/br/ci.yml?branch=main&style=flat-square&label=CI" alt="CI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/badge/cobertura-100%25-1F9D55?style=flat-square" alt="Cobertura 100%"></a>
  <a href="https://openjdk.org"><img src="https://img.shields.io/badge/java-17%2B-15402A?style=flat-square" alt="Java 17 ou mais recente"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/licen%C3%A7a-MIT-0E2A1B?style=flat-square" alt="Licença MIT"></a>
</p>

<p align="center">
  <a href="https://capibr.github.io/bibliotecas/banks"><b>Documentação</b></a> ·
  <a href="https://capibr.github.io/ferramentas/#banks">Testar no navegador</a> ·
  <a href="../../js/banks">TypeScript</a> ·
  <a href="../../php/banks">PHP</a> ·
  <a href="../../python/banks">Python</a>
</p>

<br>

A lista é a dos bancos e demais instituições participantes do STR (Sistema de Transferência de
Reservas), publicada pelo Banco Central, e a busca é pelo código de três dígitos (o código COMPE dos
boletos e das transferências) ou pelo ISPB. A lista vem embutida no pacote.

## Instalação

<!-- x-release-please-start-version -->

Maven:

```xml
<dependency>
    <groupId>io.github.capibr</groupId>
    <artifactId>capibr-banks</artifactId>
    <version>0.1.0</version>
</dependency>
```

Gradle:

```kotlin
implementation("io.github.capibr:capibr-banks:0.1.0")
```

<!-- x-release-please-end -->

Java 17 ou mais recente. Sem dependências. O jar é o módulo `io.github.capibr.banks`.

## Uso

```java
import io.github.capibr.banks.Bank;
import io.github.capibr.banks.Banks;

Bank bank = Banks.findByCode("001").orElseThrow();
bank.ispb();       // "00000000"
bank.shortName();  // "BCO DO BRASIL S.A."
bank.fullName();   // "Banco do Brasil S.A."
bank.compe();      // true
bank.mainAccess(); // "RSFN"
bank.startDate();  // 2002-04-22 (LocalDate)

Banks.findByCode(341).orElseThrow().shortName(); // "ITAÚ UNIBANCO S.A."
Banks.findByCode(" 1 ").orElseThrow().ispb();    // "00000000", espaços saem e zeros completam à esquerda
Banks.findByCode("999");                         // Optional.empty, nenhum participante tem esse código

Banks.findByIspb("60701190").orElseThrow().code(); // "341"
Banks.findByIspb(208).orElseThrow().shortName();   // "BRB - BCO DE BRASILIA S.A."
Banks.findByIspb("00038121").orElseThrow().code(); // null, o Selic não tem código de três dígitos

Banks.all().size(); // 473
```

## API

| Método                   | Devolve          | O que faz                                                            |
| ------------------------ | ---------------- | -------------------------------------------------------------------- |
| `Banks.findByCode(code)` | `Optional<Bank>` | O participante com o código de três dígitos, ou vazio                |
| `Banks.findByIspb(ispb)` | `Optional<Bank>` | O participante com o ISPB, ou vazio                                  |
| `Banks.all()`            | `List<Bank>`     | Os 473 participantes da lista, em ordem crescente de ISPB (imutável) |

`code` pode ser `int` (`1`) ou `String` de 1 a 3 dígitos ASCII; `ispb`, `int` ou `String` de 1 a
8 dígitos ASCII. Nos dois, os espaços em branco ASCII (espaço, tabulação, quebra de linha,
retorno de carro, avanço de página e tabulação vertical) saem de qualquer posição e o valor é
completado com zeros à esquerda (`1` é `"001"`, `208` é `"00000208"`). Qualquer outro caractere
(ponto, hífen, sinal, espaço sem quebra, dígitos de largura total) e `null` fazem a busca devolver
`Optional.empty()`.

`Bank` é um record e `toMap()` dá as chaves e a data `AAAA-MM-DD` do TypeScript:

- `ispb()`: o ISPB de 8 dígitos, o identificador do participante no Sistema de Pagamentos
  Brasileiro.
- `shortName()` e `fullName()`: o nome reduzido e o nome extenso, como a lista os traz (caixa,
  acentos e espaços repetidos incluídos).
- `code()`: o código de três dígitos (`Número_Código`), ou `null` para os 10 participantes que
  não têm um: os sistemas do Banco Central (Selic e Bacen) e as câmaras e infraestruturas de
  mercado (CIP, CERC, CSD BR e as câmaras da B3), que a lista marca com `n/a` ou `0`. Esses só são
  achados por `findByIspb()`; `findByCode("0")` e `findByCode("000")` dão vazio.
- `compe()`: `true` quando o participante está na Compe (`Participa_da_Compe` é `Sim`).
- `mainAccess()`: o acesso principal ao STR, `"RSFN"` ou `"Internet"`.
- `startDate()`: o início da operação, um `LocalDate`.

## Fonte

Banco Central do Brasil, Lista de Participantes do STR (`ParticipantesSTR.csv`), em
[dadosabertos.bcb.gov.br/dataset/lista-de-participantes-do-str](https://dadosabertos.bcb.gov.br/dataset/lista-de-participantes-do-str).
A lista não traz número de versão nem ato; a data de referência é 24/12/2026, o dia em que o
arquivo foi baixado (a entrada mais recente começou a operar em 14/12/2026). São 473
participantes, 463 com código de três dígitos.

O Banco Central atualiza a lista quando entra ou sai um participante. Para atualizar, troque
`scripts/data/banks/ParticipantesSTR.csv` na raiz do repositório, rode
`node scripts/data/banks.mjs --date=AAAA-MM-DD`, que gera a tabela das quatro linguagens, e depois
`mvn spotless:apply -pl banks` em `packages/java`.

## Licença

[MIT](LICENSE) · Parte da [Capibr](https://github.com/capibr), ferramentas abertas para o que só
existe no Brasil.
