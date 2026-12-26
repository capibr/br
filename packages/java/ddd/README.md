<p align="center">
  <a href="https://capibr.github.io/bibliotecas/ddd"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="96" alt="Capi, a capivara da Capibr"></a>
</p>

<h1 align="center">capibr-ddd (Java)</h1>

<p align="center">
  <strong>Os códigos DDD da Anatel, com a UF e as principais cidades de cada um, para Java.</strong><br>
  Offline, sem dependências de terceiros e com a mesma API em TypeScript, PHP e Python.
</p>

<p align="center">
  <a href="https://central.sonatype.com/artifact/io.github.capibr/capibr-ddd"><img src="https://img.shields.io/maven-central/v/io.github.capibr/capibr-ddd?style=flat-square&color=1F9D55&label=maven%20central" alt="Versão no Maven Central"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/capibr/br/ci.yml?branch=main&style=flat-square&label=CI" alt="CI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/badge/cobertura-100%25-1F9D55?style=flat-square" alt="Cobertura 100%"></a>
  <a href="https://openjdk.org"><img src="https://img.shields.io/badge/java-17%2B-15402A?style=flat-square" alt="Java 17 ou mais recente"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/licen%C3%A7a-MIT-0E2A1B?style=flat-square" alt="Licença MIT"></a>
</p>

<p align="center">
  <a href="https://capibr.github.io/bibliotecas/ddd"><b>Documentação</b></a> ·
  <a href="https://capibr.github.io/ferramentas/#ddd">Testar no navegador</a> ·
  <a href="../../js/ddd">TypeScript</a> ·
  <a href="../../php/ddd">PHP</a> ·
  <a href="../../python/ddd">Python</a>
</p>

<br>

A tabela segue o plano de numeração da Anatel: os 67 códigos em vigor (os Códigos Nacionais) e, para
cada um, a UF, as UFs que ele alcança e as principais cidades atendidas.

## Instalação

<!-- x-release-please-start-version -->

Maven:

```xml
<dependency>
    <groupId>io.github.capibr</groupId>
    <artifactId>capibr-ddd</artifactId>
    <version>0.1.1</version>
</dependency>
```

Gradle:

```kotlin
implementation("io.github.capibr:capibr-ddd:0.1.1")
```

<!-- x-release-please-end -->

Java 17 ou mais recente. Sem dependências além de [`capibr-core`](../core). O jar é o módulo
`io.github.capibr.ddd`, que já traz o `io.github.capibr.core` (`requires transitive`).

## Uso

```java
import io.github.capibr.ddd.Ddd;
import io.github.capibr.ddd.DddInfo;

Ddd.isValid("(011)"); // true
Ddd.isValid(20);      // false

DddInfo info = Ddd.info("61").orElseThrow();
info.uf();            // "DF"
info.ufs();           // [DF, GO]
info.cities().get(0); // "Brasília"

Ddd.byUf("go");       // [61, 62, 64]
Ddd.all().size();     // 67
```

## API

| Java               | TypeScript     | O que faz                                                                    |
| ------------------ | -------------- | ---------------------------------------------------------------------------- |
| `Ddd.info(ddd)`    | `info(ddd)`    | `Optional<DddInfo>` do código, vazio quando ele não está em vigor            |
| `Ddd.isValid(ddd)` | `isValid(ddd)` | `true` quando é um Código Nacional em vigor (`11`, `"(61)"`, `"011"`)        |
| `Ddd.byUf(uf)`     | `byUf(uf)`     | Os códigos usados no estado, em ordem (lista vazia para uma UF desconhecida) |
| `Ddd.all()`        | `all()`        | Todos os códigos em vigor, em ordem (`List<DddInfo>`)                        |

A UF segue a regra de todos os pacotes Capibr (`Uf.normalize()` do `capibr-core`): das pontas saem
só espaço, tabulação, quebra de linha, retorno de carro, NUL e tabulação vertical (o que o `trim()`
do PHP tira), só as letras ASCII mudam de caixa e o resultado precisa ser uma das 27 UFs. Assim
`" sp "` vale `"SP"`, mas `"S P"`, uma sigla com espaço sem quebra (U+00A0) e `"ＳＰ"` (letras de
largura total) não valem.

`info()` e `isValid()` aceitam o código como texto ou como `int`. `DddInfo` é um record com `ddd`,
`uf`, `ufs` e `cities` (as duas últimas como listas imutáveis); `toMap()` dá os nomes do
TypeScript. As listas devolvidas são imutáveis. A tabela (`Codes.java`) é gerada de
`packages/js/ddd/scripts/national-codes.json`, a mesma fonte do TypeScript, do PHP e do
Python, por `java scripts/GenerateTables.java` (rodado em `packages/java`), e um teste confere que
as duas estão iguais.

## Fontes

- Anatel, [Resolução nº 749, de 15 de março de 2022](https://informacoes.anatel.gov.br/legislacao/resolucoes/2022/1641-resolucao-749)
  (Regulamento de Numeração): arts. 10, III, e 15 (o Código Nacional tem dois dígitos, de 1 a 9
  cada) e a tabela do Plano Geral de Códigos Nacionais (PGCN), de município, UF e código,
  que a página da resolução ainda publica (o anexo foi revogado pela Resolução nº 755 e o
  PGCN passou a sair por despacho da Anatel). É dela que vêm os códigos, os estados e os
  municípios.
- Anatel, [Resolução nº 755, de 11 de outubro de 2022](https://informacoes.anatel.gov.br/legislacao/resolucoes/2022/1745-resolucao-755),
  Anexo II (Áreas Locais por região metropolitana, com o Código Nacional de cada município) e
  art. 8º do Anexo I (cada Área de Numeração tem um Código Nacional e não passa do limite do
  estado, salvo exceções).
- Agência Gov, [implementação das novas áreas locais da telefonia fixa](https://agenciagov.ebc.com.br/noticias/202601/implementacao-das-novas-areas-locais-da-telefonia-fixa-comeca-em-janeiro-com-reducao-de-4-118-para-67-areas)
  (janeiro de 2026): as áreas locais passam a ser as dos 67 códigos DDD, com o cronograma por
  código.

A tabela foi lida em 23/12/2026. A Anatel republica o PGCN por despacho (o vigente é o
Despacho Decisório nº 17/2025/PRRE/SPR); quando um código mudar, a tabela em
`packages/js/ddd/scripts/national-codes.json` é atualizada e
`java scripts/GenerateTables.java` gera de novo `Codes.java`.

## Licença

[MIT](LICENSE) · Parte da [Capibr](https://github.com/capibr), ferramentas abertas para o que só
existe no Brasil.
