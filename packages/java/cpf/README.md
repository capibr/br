<p align="center">
  <a href="https://capibr.github.io/bibliotecas/cpf"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="96" alt="Capi, a capivara da Capibr"></a>
</p>

<h1 align="center">capibr-cpf (Java)</h1>

<p align="center">
  <strong>Validação, formatação e geração de CPF para Java.</strong><br>
  Offline, sem dependências de terceiros e com a mesma API em TypeScript, PHP e Python.
</p>

<p align="center">
  <a href="https://central.sonatype.com/artifact/io.github.capibr/capibr-cpf"><img src="https://img.shields.io/maven-central/v/io.github.capibr/capibr-cpf?style=flat-square&color=1F9D55&label=maven%20central" alt="Versão no Maven Central"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/capibr/br/ci.yml?branch=main&style=flat-square&label=CI" alt="CI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/badge/cobertura-100%25-1F9D55?style=flat-square" alt="Cobertura 100%"></a>
  <a href="https://openjdk.org"><img src="https://img.shields.io/badge/java-17%2B-15402A?style=flat-square" alt="Java 17 ou mais recente"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/licen%C3%A7a-MIT-0E2A1B?style=flat-square" alt="Licença MIT"></a>
</p>

<p align="center">
  <a href="https://capibr.github.io/bibliotecas/cpf"><b>Documentação</b></a> ·
  <a href="https://capibr.github.io/ferramentas/#validador-de-cpf">Testar no navegador</a> ·
  <a href="../../js/cpf">TypeScript</a> ·
  <a href="../../php/cpf">PHP</a> ·
  <a href="../../python/cpf">Python</a>
</p>

<br>

Confere o tamanho, as sequências reservadas (`111.111.111-11`) e os dois dígitos verificadores
(módulo 11), e informa a região fiscal pelo nono dígito.

## Instalação

<!-- x-release-please-start-version -->

Maven:

```xml
<dependency>
    <groupId>io.github.capibr</groupId>
    <artifactId>capibr-cpf</artifactId>
    <version>0.1.0</version>
</dependency>
```

Gradle:

```kotlin
implementation("io.github.capibr:capibr-cpf:0.1.0")
```

<!-- x-release-please-end -->

Java 17 ou mais recente. Sem dependências além de [`capibr-core`](../core). O jar é o módulo
`io.github.capibr.cpf`, que já traz o `io.github.capibr.core` (`requires transitive`).

## Uso

```java
import io.github.capibr.core.ValidationResult;
import io.github.capibr.cpf.Cpf;

Cpf.isValid("529.982.247-25");   // true
Cpf.isValid("529.982.247-24");   // false
Cpf.format("52998224725");       // "529.982.247-25"
Cpf.strip("529.982.247-25");     // "52998224725"
Cpf.generate();                  // um CPF válido, sem máscara
Cpf.generate(true);              // um CPF válido, com máscara

ValidationResult result = Cpf.validate("529.982.247-24");
result.valid();                  // false
result.reason();                 // ReasonCode.BAD_CHECK_DIGIT (code() é "bad_check_digit")
result.normalized();             // "52998224724"

Cpf.validate("529.982.247-25").meta().uf(); // "ES-RJ" (região fiscal)
```

Com o objeto você tem listas de permissão e de bloqueio e a versão que lança exceção:

```java
import io.github.capibr.core.ValidationException;

new Cpf("529.982.247-25").denyList("52998224725").validate().reason(); // ReasonCode.DENIED
new Cpf("111.111.111-11").allowList("111.111.111-11").isValid();       // true

try {
    new Cpf("111.111.111-11").validateOrFail();
} catch (ValidationException e) {
    e.reason(); // ReasonCode.KNOWN_INVALID
}
```

As listas aceitam vários valores (`allowList("a", "b")`) ou qualquer `Iterable<String>`, e
comparam sem máscara: `"529.982.247-25"` e `"52998224725"` são o mesmo valor. A lista de
permissão vence tudo, inclusive o dígito verificador, e um valor aceito por ela não traz `meta`.

## API

| Java                      | TypeScript    | O que faz                                                                                |
| ------------------------- | ------------- | ---------------------------------------------------------------------------------------- |
| `Cpf.isValid(v)`          | `isValid(v)`  | `true` quando é um CPF válido, com ou sem máscara                                        |
| `Cpf.validate(v)`         | `validate(v)` | `ValidationResult` com `valid()`, `reason()`, `normalized()` e `meta()`                  |
| `Cpf.format(v)`           | `format(v)`   | Aplica a máscara `000.000.000-00`; o que não cabe na máscara volta só sem os separadores |
| `Cpf.strip(v)`            | `strip(v)`    | Tira tudo o que não é dígito de 0 a 9                                                    |
| `Cpf.generate(formatted)` | `generate(f)` | Um CPF válido e aleatório, para dados de teste (`Cpf.generate()` vem sem máscara)        |
| `new Cpf(v)`              | `new Cpf(v)`  | Mesmo comportamento, com `allowList()`, `denyList()`, `validateOrFail()` e `raw()`       |

### Motivos de rejeição

Os valores de `ReasonCode`, na ordem em que são verificados (as listas vêm antes do cálculo):

| `reason`          | Quando                                                         |
| ----------------- | -------------------------------------------------------------- |
| `invalid_format`  | O valor é `null`                                               |
| `denied`          | O valor está na lista de bloqueio                              |
| `wrong_length`    | Não sobram 11 dígitos depois de tirar o resto                  |
| `known_invalid`   | Os 11 dígitos são iguais (`000.000.000-00` a `999.999.999-99`) |
| `bad_check_digit` | Os dígitos verificadores não batem                             |

Só os dígitos ASCII contam: um dígito de outra escrita (arábico-índico, de largura total) é
tirado como qualquer outro caractere, como no TypeScript e no PHP.

### Região fiscal

`meta().uf()` traz a região fiscal do nono dígito, que é um grupo de estados e não um estado só:

| 9º dígito | `uf`                | 9º dígito | `uf`    |
| --------- | ------------------- | --------- | ------- |
| 0         | `RS`                | 5         | `BA-SE` |
| 1         | `DF-GO-MS-MT-TO`    | 6         | `MG`    |
| 2         | `AC-AM-AP-PA-RO-RR` | 7         | `ES-RJ` |
| 3         | `CE-MA-PI`          | 8         | `SP`    |
| 4         | `AL-PB-PE-RN`       | 9         | `PR-SC` |

`generate()` serve para dados de teste: os números passam na validação, mas são aleatórios e
podem coincidir com o CPF de uma pessoa real. Os sorteios seguem a mesma ordem das outras
linguagens; para uma sequência repetível, passe uma fonte com semente:
`RandomSource.useSource(RandomSource.fromUnitInterval(new java.util.Random(42)::nextDouble))`
(veja o [`capibr-core`](../core)).

## Licença

[MIT](LICENSE) · Parte da [Capibr](https://github.com/capibr), ferramentas abertas para o que só
existe no Brasil.
