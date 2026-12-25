<p align="center">
  <a href="https://capibr.github.io/bibliotecas/license-plate"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="96" alt="Capi, a capivara da Capibr"></a>
</p>

<h1 align="center">capibr-license-plate (Java)</h1>

<p align="center">
  <strong>Validação, formatação e geração de placas de veículos, no padrão Mercosul e no padrão antigo, para Java.</strong><br>
  Offline, sem dependências de terceiros e com a mesma API em TypeScript, PHP e Python.
</p>

<p align="center">
  <a href="https://central.sonatype.com/artifact/io.github.capibr/capibr-license-plate"><img src="https://img.shields.io/maven-central/v/io.github.capibr/capibr-license-plate?style=flat-square&color=1F9D55&label=maven%20central" alt="Versão no Maven Central"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/capibr/br/ci.yml?branch=main&style=flat-square&label=CI" alt="CI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/badge/cobertura-100%25-1F9D55?style=flat-square" alt="Cobertura 100%"></a>
  <a href="https://openjdk.org"><img src="https://img.shields.io/badge/java-17%2B-15402A?style=flat-square" alt="Java 17 ou mais recente"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/licen%C3%A7a-MIT-0E2A1B?style=flat-square" alt="Licença MIT"></a>
</p>

<p align="center">
  <a href="https://capibr.github.io/bibliotecas/license-plate"><b>Documentação</b></a> ·
  <a href="https://capibr.github.io/ferramentas/#license-plate">Testar no navegador</a> ·
  <a href="../../js/license-plate">TypeScript</a> ·
  <a href="../../php/license-plate">PHP</a> ·
  <a href="../../python/license-plate">Python</a>
</p>

<br>

São os dois modelos em uso: o Mercosul (`BRA1A23`, três letras, um número, uma letra e dois números)
e o antigo, cinza (`ABC-1234`, três letras e quatro números). Informa qual dos dois modelos a placa
usa.

## Instalação

<!-- x-release-please-start-version -->

Maven:

```xml
<dependency>
    <groupId>io.github.capibr</groupId>
    <artifactId>capibr-license-plate</artifactId>
    <version>0.1.0</version>
</dependency>
```

Gradle:

```kotlin
implementation("io.github.capibr:capibr-license-plate:0.1.0")
```

<!-- x-release-please-end -->

Java 17 ou mais recente. Sem dependências além de [`capibr-core`](../core). O jar é o módulo
`io.github.capibr.licenseplate`, que já traz o `io.github.capibr.core` (`requires transitive`).

## Uso

```java
import io.github.capibr.licenseplate.LicensePlate;

LicensePlate.isValid("BRA1A23");                    // true (Mercosul)
LicensePlate.isValid("abc-1234");                   // true (antiga)
LicensePlate.isValid("AB1CD23");                    // false
LicensePlate.format("abc1234");                     // "ABC-1234"
LicensePlate.strip("bra-1a23");                     // "BRA1A23"
LicensePlate.generate();                            // uma placa Mercosul válida
LicensePlate.generateOld();                         // uma placa antiga válida, sem hífen
LicensePlate.generateOld(true);                     // uma placa antiga válida, com hífen
LicensePlate.validate("abc-1234").meta().pattern(); // "old"
LicensePlate.validate("BRA1A23").meta().pattern();  // "mercosul"
```

Com o objeto você tem listas de permissão e de bloqueio e a versão que lança exceção:

```java
import io.github.capibr.core.ValidationException;

new LicensePlate("ABC-1234").denyList("abc1234").validate().reason(); // ReasonCode.DENIED
new LicensePlate("1234567").allowList("1234567").isValid();           // true

try {
    new LicensePlate("AB1CD23").validateOrFail();
} catch (ValidationException e) {
    e.reason(); // ReasonCode.INVALID_FORMAT
}
```

As listas comparam o valor normalizado (sem separadores e em maiúsculas): `"abc-1234"` e `"ABC1234"`
são o mesmo valor. A lista de permissão vence tudo, e um valor aceito por ela não traz `meta`.

## API

| Java                                  | TypeScript            | O que faz                                                                                                  |
| ------------------------------------- | --------------------- | ---------------------------------------------------------------------------------------------------------- |
| `LicensePlate.isValid(v)`             | `isValid(v)`          | `true` quando é uma placa válida, Mercosul ou antiga, com ou sem hífen                                     |
| `LicensePlate.validate(v)`            | `validate(v)`         | `ValidationResult` com `valid()`, `reason()`, `normalized()` e `meta()` (o padrão em `meta().pattern()`)   |
| `LicensePlate.format(v)`              | `format(v)`           | Põe o hífen na placa antiga (`ABC-1234`); o resto volta só normalizado                                     |
| `LicensePlate.strip(v)`               | `strip(v)`            | Passa `a-z` para maiúsculas e tira tudo o que não é `A-Z` ou `0-9`                                         |
| `LicensePlate.generate()`             | `generate()`          | Uma placa Mercosul válida e aleatória, para dados de teste (sem `formatted`: a Mercosul não tem separador) |
| `LicensePlate.generateOld(formatted)` | `generate(f, true)`   | Uma placa antiga válida e aleatória (`LicensePlate.generateOld()` vem sem hífen)                           |
| `new LicensePlate(v)`                 | `new LicensePlate(v)` | Mesmo comportamento, com `allowList()`, `denyList()`, `validateOrFail()` e `raw()`                         |

### Motivos de rejeição

Os valores de `ReasonCode`, na ordem em que são verificados (as listas vêm antes do padrão):

| `reason`         | Quando                                                |
| ---------------- | ----------------------------------------------------- |
| `invalid_format` | O valor é `null`                                      |
| `denied`         | O valor está na lista de bloqueio                     |
| `wrong_length`   | Não sobram 7 letras e números depois de tirar o resto |
| `invalid_format` | Os 7 caracteres não seguem nenhum dos dois padrões    |

`meta().pattern()` traz o padrão da placa válida: `"mercosul"` ou `"old"` (padrão antigo).

Só as letras sem acento (`a-z`) viram maiúsculas; qualquer outro caractere, inclusive letras com
acento e caracteres fora do ASCII, é descartado, do mesmo jeito em todas as linguagens.

`generate()` serve para dados de teste: as placas passam na validação, mas são aleatórias e podem
coincidir com a placa de um veículo real. Para uma sequência repetível, passe uma fonte com semente:
`RandomSource.useSource(RandomSource.fromUnitInterval(new java.util.Random(42)::nextDouble))` (veja
o [`capibr-core`](../core)).

O padrão antigo segue valendo: a Resolução CONTRAN nº 969/2022 descreve a placa anterior como três
letras e quatro números no formato `AAA-1111` e deixa os veículos circularem com ela até trocarem de
placa.

## Licença

[MIT](LICENSE) · Parte da [Capibr](https://github.com/capibr), ferramentas abertas para o que só
existe no Brasil.
