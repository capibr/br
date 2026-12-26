<p align="center">
  <a href="https://capibr.github.io/bibliotecas/pis"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="96" alt="Capi, a capivara da Capibr"></a>
</p>

<h1 align="center">capibr-pis (Java)</h1>

<p align="center">
  <strong>Validação, formatação e geração de PIS/PASEP para Java.</strong><br>
  Offline, sem dependências de terceiros e com a mesma API em TypeScript, PHP e Python.
</p>

<p align="center">
  <a href="https://central.sonatype.com/artifact/io.github.capibr/capibr-pis"><img src="https://img.shields.io/maven-central/v/io.github.capibr/capibr-pis?style=flat-square&color=1F9D55&label=maven%20central" alt="Versão no Maven Central"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/capibr/br/ci.yml?branch=main&style=flat-square&label=CI" alt="CI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/badge/cobertura-100%25-1F9D55?style=flat-square" alt="Cobertura 100%"></a>
  <a href="https://openjdk.org"><img src="https://img.shields.io/badge/java-17%2B-15402A?style=flat-square" alt="Java 17 ou mais recente"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/licen%C3%A7a-MIT-0E2A1B?style=flat-square" alt="Licença MIT"></a>
</p>

<p align="center">
  <a href="https://capibr.github.io/bibliotecas/pis"><b>Documentação</b></a> ·
  <a href="https://capibr.github.io/ferramentas/#pis">Testar no navegador</a> ·
  <a href="../../js/pis">TypeScript</a> ·
  <a href="../../php/pis">PHP</a> ·
  <a href="../../python/pis">Python</a>
</p>

<br>

O mesmo número serve de NIT e NIS, então o pacote valida todos eles. Confere o tamanho, as
sequências reservadas (`111.11111.11-1`) e o dígito verificador (módulo 11 com pesos 3, 2, 9, 8, 7,
6, 5, 4, 3 e 2).

## Instalação

<!-- x-release-please-start-version -->

Maven:

```xml
<dependency>
    <groupId>io.github.capibr</groupId>
    <artifactId>capibr-pis</artifactId>
    <version>0.1.1</version>
</dependency>
```

Gradle:

```kotlin
implementation("io.github.capibr:capibr-pis:0.1.1")
```

<!-- x-release-please-end -->

Java 17 ou mais recente. Sem dependências além de [`capibr-core`](../core). O jar é o módulo
`io.github.capibr.pis`, que já traz o `io.github.capibr.core` (`requires transitive`).

## Uso

```java
import io.github.capibr.pis.Pis;
import io.github.capibr.core.ValidationResult;

Pis.isValid("329.95061.58-9"); // true
Pis.isValid("329.95061.58-0"); // false
Pis.format("32995061589");     // "329.95061.58-9"
Pis.strip("329.95061.58-9");   // "32995061589"
Pis.generate();                // um PIS válido, sem máscara
Pis.generate(true);            // um PIS válido, com máscara

ValidationResult result = Pis.validate("329.95061.58-0");
result.valid();                // false
result.reason();               // ReasonCode.BAD_CHECK_DIGIT (code() é "bad_check_digit")
result.normalized();           // "32995061580"
```

Com o objeto você tem listas de permissão e de bloqueio e a versão que lança exceção:

```java
import io.github.capibr.core.ValidationException;

new Pis("329.95061.58-9").denyList("32995061589").validate().reason(); // ReasonCode.DENIED
new Pis("11111111111").allowList("11111111111").isValid();             // true

try {
    new Pis("111.11111.11-1").validateOrFail();
} catch (ValidationException e) {
    e.reason(); // ReasonCode.KNOWN_INVALID
}
```

As listas aceitam vários valores (`allowList("a", "b")`) ou qualquer `Iterable<String>`, e comparam
sem máscara: `"329.95061.58-9"` e `"32995061589"` são o mesmo valor. A lista de permissão vence
tudo, inclusive o dígito verificador.

## API

| Java                      | TypeScript    | O que faz                                                                                |
| ------------------------- | ------------- | ---------------------------------------------------------------------------------------- |
| `Pis.isValid(v)`          | `isValid(v)`  | `true` quando é um PIS/PASEP/NIT válido, com ou sem separadores                          |
| `Pis.validate(v)`         | `validate(v)` | `ValidationResult` com `valid()`, `reason()`, `normalized()` e `meta()`                  |
| `Pis.format(v)`           | `format(v)`   | Aplica a máscara `000.00000.00-0`; o que não cabe na máscara volta só sem os separadores |
| `Pis.strip(v)`            | `strip(v)`    | Tira tudo o que não é dígito de 0 a 9                                                    |
| `Pis.generate(formatted)` | `generate(f)` | Um PIS válido e aleatório, para dados de teste (`Pis.generate()` vem sem máscara)        |
| `new Pis(v)`              | `new Pis(v)`  | Mesmo comportamento, com `allowList()`, `denyList()`, `validateOrFail()` e `raw()`       |

### Motivos de rejeição

Os valores de `ReasonCode`, na ordem em que são verificados (as listas vêm antes do cálculo):

| `reason`          | Quando                                                         |
| ----------------- | -------------------------------------------------------------- |
| `invalid_format`  | O valor é `null`                                               |
| `denied`          | O valor está na lista de bloqueio                              |
| `wrong_length`    | Não sobram 11 dígitos depois de tirar o resto                  |
| `known_invalid`   | Os 11 dígitos são iguais (`000.00000.00-0` a `999.99999.99-9`) |
| `bad_check_digit` | O dígito verificador não bate                                  |

O dígito verificador é 11 menos o resto da soma ponderada por 11; quando dá 10 ou 11, vira 0.

`generate()` serve para dados de teste: os números passam na validação, mas são aleatórios e podem
coincidir com o PIS de uma pessoa real. Para uma sequência repetível, passe uma fonte com semente:
`RandomSource.useSource(RandomSource.fromUnitInterval(new java.util.Random(42)::nextDouble))` (veja
o [`capibr-core`](../core)).

## Licença

[MIT](LICENSE) · Parte da [Capibr](https://github.com/capibr), ferramentas abertas para o que só
existe no Brasil.
