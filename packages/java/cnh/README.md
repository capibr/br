<p align="center">
  <a href="https://capibr.github.io/bibliotecas/cnh"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="96" alt="Capi, a capivara da Capibr"></a>
</p>

<h1 align="center">capibr-cnh (Java)</h1>

<p align="center">
  <strong>Validação e geração do número de registro da CNH para Java.</strong><br>
  Offline, sem dependências de terceiros e com a mesma API em TypeScript, PHP e Python.
</p>

<p align="center">
  <a href="https://central.sonatype.com/artifact/io.github.capibr/capibr-cnh"><img src="https://img.shields.io/maven-central/v/io.github.capibr/capibr-cnh?style=flat-square&color=1F9D55&label=maven%20central" alt="Versão no Maven Central"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/capibr/br/ci.yml?branch=main&style=flat-square&label=CI" alt="CI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/badge/cobertura-100%25-1F9D55?style=flat-square" alt="Cobertura 100%"></a>
  <a href="https://openjdk.org"><img src="https://img.shields.io/badge/java-17%2B-15402A?style=flat-square" alt="Java 17 ou mais recente"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/licen%C3%A7a-MIT-0E2A1B?style=flat-square" alt="Licença MIT"></a>
</p>

<p align="center">
  <a href="https://capibr.github.io/bibliotecas/cnh"><b>Documentação</b></a> ·
  <a href="https://capibr.github.io/ferramentas/#cnh">Testar no navegador</a> ·
  <a href="../../js/cnh">TypeScript</a> ·
  <a href="../../php/cnh">PHP</a> ·
  <a href="../../python/cnh">Python</a>
</p>

<br>

Confere o tamanho (11 dígitos), as sequências reservadas (`11111111111`) e os dois dígitos
verificadores (módulo 11).

## Instalação

<!-- x-release-please-start-version -->

Maven:

```xml
<dependency>
    <groupId>io.github.capibr</groupId>
    <artifactId>capibr-cnh</artifactId>
    <version>0.1.0</version>
</dependency>
```

Gradle:

```kotlin
implementation("io.github.capibr:capibr-cnh:0.1.0")
```

<!-- x-release-please-end -->

Java 17 ou mais recente. Sem dependências além de [`capibr-core`](../core). O jar é o módulo
`io.github.capibr.cnh`, que já traz o `io.github.capibr.core` (`requires transitive`).

## Uso

```java
import io.github.capibr.cnh.Cnh;
import io.github.capibr.core.ValidationResult;

Cnh.isValid("225.227.915-08"); // true
Cnh.isValid("225.227.915-09"); // false
Cnh.format("225.227.915-08");  // "22522791508" (a CNH não tem máscara)
Cnh.strip("225.227.915-08");   // "22522791508"
Cnh.generate();                // um número de CNH válido

ValidationResult result = Cnh.validate("225.227.915-09");
result.valid();                // false
result.reason();               // ReasonCode.BAD_CHECK_DIGIT (code() é "bad_check_digit")
result.normalized();           // "22522791509"
```

Com o objeto você tem listas de permissão e de bloqueio e a versão que lança exceção:

```java
import io.github.capibr.core.ValidationException;

new Cnh("225.227.915-08").denyList("22522791508").validate().reason(); // ReasonCode.DENIED
new Cnh("11111111111").allowList("11111111111").isValid();             // true

try {
    new Cnh("11111111111").validateOrFail();
} catch (ValidationException e) {
    e.reason(); // ReasonCode.KNOWN_INVALID
}
```

As listas aceitam vários valores (`allowList("a", "b")`) ou qualquer `Iterable<String>`, e comparam
sem máscara: `"225.227.915-08"` e `"22522791508"` são o mesmo valor. A lista de permissão vence
tudo, inclusive o dígito verificador.

## API

| Java              | TypeScript    | O que faz                                                                          |
| ----------------- | ------------- | ---------------------------------------------------------------------------------- |
| `Cnh.isValid(v)`  | `isValid(v)`  | `true` quando é um número de CNH válido, com ou sem separadores                    |
| `Cnh.validate(v)` | `validate(v)` | `ValidationResult` com `valid()`, `reason()`, `normalized()` e `meta()`            |
| `Cnh.format(v)`   | `format(v)`   | A CNH não tem máscara: devolve só os dígitos                                       |
| `Cnh.strip(v)`    | `strip(v)`    | Tira tudo o que não é dígito de 0 a 9                                              |
| `Cnh.generate()`  | `generate()`  | Um número de CNH válido e aleatório, para dados de teste                           |
| `new Cnh(v)`      | `new Cnh(v)`  | Mesmo comportamento, com `allowList()`, `denyList()`, `validateOrFail()` e `raw()` |

### Motivos de rejeição

Os valores de `ReasonCode`, na ordem em que são verificados (as listas vêm antes do cálculo):

| `reason`          | Quando                                                   |
| ----------------- | -------------------------------------------------------- |
| `invalid_format`  | O valor é `null`                                         |
| `denied`          | O valor está na lista de bloqueio                        |
| `wrong_length`    | Não sobram 11 dígitos depois de tirar o resto            |
| `known_invalid`   | Os 11 dígitos são iguais (`00000000000` a `99999999999`) |
| `bad_check_digit` | Os dígitos verificadores não batem                       |

Os dígitos verificadores saem dos 9 primeiros dígitos. O primeiro é a soma com pesos de 9 a 1,
módulo 11; o segundo, a soma com pesos de 1 a 9, módulo 11. Quando o primeiro dá 10, ele vira 0 e o
segundo perde 2 (somando 11 se ficar negativo); um segundo dígito 10 vira 0.

`generate()` serve para dados de teste: os números passam na validação, mas são aleatórios e podem
coincidir com a CNH de uma pessoa real. Para uma sequência repetível, passe uma fonte com semente:
`RandomSource.useSource(RandomSource.fromUnitInterval(new java.util.Random(42)::nextDouble))` (veja
o [`capibr-core`](../core)).

## Licença

[MIT](LICENSE) · Parte da [Capibr](https://github.com/capibr), ferramentas abertas para o que só
existe no Brasil.
