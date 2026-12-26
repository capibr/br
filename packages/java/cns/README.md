<p align="center">
  <a href="https://capibr.github.io/bibliotecas/cns"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="96" alt="Capi, a capivara da Capibr"></a>
</p>

<h1 align="center">capibr-cns (Java)</h1>

<p align="center">
  <strong>Validação, formatação e geração do CNS, o cartão do SUS, para Java.</strong><br>
  Offline, sem dependências de terceiros e com a mesma API em TypeScript, PHP e Python.
</p>

<p align="center">
  <a href="https://central.sonatype.com/artifact/io.github.capibr/capibr-cns"><img src="https://img.shields.io/maven-central/v/io.github.capibr/capibr-cns?style=flat-square&color=1F9D55&label=maven%20central" alt="Versão no Maven Central"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/capibr/br/ci.yml?branch=main&style=flat-square&label=CI" alt="CI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/badge/cobertura-100%25-1F9D55?style=flat-square" alt="Cobertura 100%"></a>
  <a href="https://openjdk.org"><img src="https://img.shields.io/badge/java-17%2B-15402A?style=flat-square" alt="Java 17 ou mais recente"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/licen%C3%A7a-MIT-0E2A1B?style=flat-square" alt="Licença MIT"></a>
</p>

<p align="center">
  <a href="https://capibr.github.io/bibliotecas/cns"><b>Documentação</b></a> ·
  <a href="https://capibr.github.io/ferramentas/#cns">Testar no navegador</a> ·
  <a href="../../js/cns">TypeScript</a> ·
  <a href="../../php/cns">PHP</a> ·
  <a href="../../python/cns">Python</a>
</p>

<br>

Segue a rotina de validação do Ministério da Saúde: o cartão definitivo (começa com 1 ou 2) é
montado a partir de um PIS, e o provisório (começa com 7, 8 ou 9) precisa ter a soma ponderada
divisível por 11.

## Instalação

<!-- x-release-please-start-version -->

Maven:

```xml
<dependency>
    <groupId>io.github.capibr</groupId>
    <artifactId>capibr-cns</artifactId>
    <version>0.1.0</version>
</dependency>
```

Gradle:

```kotlin
implementation("io.github.capibr:capibr-cns:0.1.0")
```

<!-- x-release-please-end -->

Java 17 ou mais recente. Sem dependências além de [`capibr-core`](../core). O jar é o módulo
`io.github.capibr.cns`, que já traz o `io.github.capibr.core` (`requires transitive`).

## Uso

```java
import io.github.capibr.cns.Cns;
import io.github.capibr.core.ValidationResult;

Cns.isValid("700 0000 0000 0005");                // true
Cns.isValid("700000000000004");                   // false
Cns.format("700000000000005");                    // "700 0000 0000 0005"
Cns.strip("700 0000 0000 0005");                  // "700000000000005"
Cns.generate();                                   // um CNS provisório válido, sem máscara
Cns.generate(true);                               // um CNS provisório válido, com máscara

ValidationResult result = Cns.validate("700000000000004");
result.valid();                                   // false
result.reason();                                  // ReasonCode.BAD_CHECK_DIGIT (code() é "bad_check_digit")
Cns.validate("100 0000 0006 0018").meta().type(); // "definitive"
```

Com o objeto você tem listas de permissão e de bloqueio e a versão que lança exceção:

```java
import io.github.capibr.core.ValidationException;

new Cns("700000000000005").denyList("700 0000 0000 0005").validate().reason(); // ReasonCode.DENIED
new Cns("300000000000000").allowList("300000000000000").isValid();             // true

try {
    new Cns("300000000000000").validateOrFail();
} catch (ValidationException e) {
    e.reason(); // ReasonCode.INVALID_FORMAT
}
```

As listas aceitam vários valores (`allowList("a", "b")`) ou qualquer `Iterable<String>`, e comparam
sem máscara: `"700 0000 0000 0005"` e `"700000000000005"` são o mesmo valor. A lista de permissão
vence tudo, inclusive o dígito verificador, e um valor aceito por ela não traz `meta`.

## API

| Java                      | TypeScript    | O que faz                                                                                           |
| ------------------------- | ------------- | --------------------------------------------------------------------------------------------------- |
| `Cns.isValid(v)`          | `isValid(v)`  | `true` quando é um CNS válido, com ou sem separadores                                               |
| `Cns.validate(v)`         | `validate(v)` | `ValidationResult` com `valid()`, `reason()`, `normalized()` e `meta()` (o tipo em `meta().type()`) |
| `Cns.format(v)`           | `format(v)`   | Aplica a máscara `000 0000 0000 0000`; o que não cabe na máscara volta só sem os separadores        |
| `Cns.strip(v)`            | `strip(v)`    | Tira tudo o que não é dígito de 0 a 9                                                               |
| `Cns.generate(formatted)` | `generate(f)` | Um CNS provisório válido e aleatório, para dados de teste (`Cns.generate()` vem sem máscara)        |
| `new Cns(v)`              | `new Cns(v)`  | Mesmo comportamento, com `allowList()`, `denyList()`, `validateOrFail()` e `raw()`                  |

### Motivos de rejeição

Os valores de `ReasonCode`, na ordem em que são verificados (as listas vêm antes do cálculo):

| `reason`          | Quando                                                              |
| ----------------- | ------------------------------------------------------------------- |
| `invalid_format`  | O valor é `null` (antes de tudo)                                    |
| `denied`          | O valor está na lista de bloqueio                                   |
| `wrong_length`    | Não sobram 15 dígitos depois de tirar o resto                       |
| `invalid_format`  | Com 15 dígitos, o primeiro não é 1, 2, 7, 8 nem 9                   |
| `bad_check_digit` | A soma ou os dígitos finais não batem com a regra do tipo de cartão |

`meta().type()` traz o tipo do cartão pelo primeiro dígito:

| 1º dígito | `meta().type()` | Regra                                                                                     |
| --------- | --------------- | ----------------------------------------------------------------------------------------- |
| 1 ou 2    | `definitive`    | PIS nos 11 primeiros dígitos (pesos 15 a 5), depois `000` e o dígito, ou `001` e o dígito |
| 7, 8 ou 9 | `provisional`   | A soma de cada dígito vezes o peso (15 a 1) é divisível por 11                            |

`generate()` gera só cartões provisórios e serve para dados de teste: os números passam na
validação, mas são aleatórios e podem coincidir com o cartão de uma pessoa real. Para uma sequência
repetível, passe uma fonte com semente:
`RandomSource.useSource(RandomSource.fromUnitInterval(new java.util.Random(42)::nextDouble))` (veja
o [`capibr-core`](../core)).

## Licença

[MIT](LICENSE) · Parte da [Capibr](https://github.com/capibr), ferramentas abertas para o que só
existe no Brasil.
