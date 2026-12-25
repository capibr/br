<p align="center">
  <a href="https://capibr.github.io/bibliotecas/cnpj"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="96" alt="Capi, a capivara da Capibr"></a>
</p>

<h1 align="center">capibr-cnpj (Java)</h1>

<p align="center">
  <strong>Validação, formatação e geração de CNPJ, numérico e alfanumérico, para Java.</strong><br>
  Offline, sem dependências de terceiros e com a mesma API em TypeScript, PHP e Python.
</p>

<p align="center">
  <a href="https://central.sonatype.com/artifact/io.github.capibr/capibr-cnpj"><img src="https://img.shields.io/maven-central/v/io.github.capibr/capibr-cnpj?style=flat-square&color=1F9D55&label=maven%20central" alt="Versão no Maven Central"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/capibr/br/ci.yml?branch=main&style=flat-square&label=CI" alt="CI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/badge/cobertura-100%25-1F9D55?style=flat-square" alt="Cobertura 100%"></a>
  <a href="https://openjdk.org"><img src="https://img.shields.io/badge/java-17%2B-15402A?style=flat-square" alt="Java 17 ou mais recente"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/licen%C3%A7a-MIT-0E2A1B?style=flat-square" alt="Licença MIT"></a>
</p>

<p align="center">
  <a href="https://capibr.github.io/bibliotecas/cnpj"><b>Documentação</b></a> ·
  <a href="https://capibr.github.io/ferramentas/#validador-de-cnpj">Testar no navegador</a> ·
  <a href="../../js/cnpj">TypeScript</a> ·
  <a href="../../php/cnpj">PHP</a> ·
  <a href="../../python/cnpj">Python</a>
</p>

<br>

Aceita o formato numérico e o **CNPJ alfanumérico**, que a Receita Federal emite a partir de julho
de 2026. Confere o tamanho, os caracteres, as sequências reservadas e os dois dígitos verificadores
(módulo 11), e informa se é matriz.

## Instalação

<!-- x-release-please-start-version -->

Maven:

```xml
<dependency>
    <groupId>io.github.capibr</groupId>
    <artifactId>capibr-cnpj</artifactId>
    <version>0.1.0</version>
</dependency>
```

Gradle:

```kotlin
implementation("io.github.capibr:capibr-cnpj:0.1.0")
```

<!-- x-release-please-end -->

Java 17 ou mais recente. Sem dependências além de [`capibr-core`](../core). O jar é o módulo
`io.github.capibr.cnpj`, que já traz o `io.github.capibr.core` (`requires transitive`).

## Uso

```java
import io.github.capibr.cnpj.Cnpj;
import io.github.capibr.core.DocumentMeta;
import io.github.capibr.core.ValidationResult;

Cnpj.isValid("84.773.274/0001-03");   // true
Cnpj.isValid("12.ABC.345/01DE-35");   // true (alfanumérico)
Cnpj.isValid("84.773.274/0001-04");   // false
Cnpj.format("12abc34501de35");        // "12.ABC.345/01DE-35"
Cnpj.strip("12.abc.345/01de-35");     // "12ABC34501DE35"
Cnpj.generate();                      // um CNPJ numérico válido, sem máscara
Cnpj.generate(true);                  // um CNPJ numérico válido, com máscara
Cnpj.generateAlphanumeric();          // um CNPJ alfanumérico válido, sem máscara
Cnpj.generateAlphanumeric(true);      // um CNPJ alfanumérico válido, com máscara

ValidationResult result = Cnpj.validate("84.773.274/0001-04");
result.valid();                       // false
result.reason();                      // ReasonCode.BAD_CHECK_DIGIT
result.normalized();                  // "84773274000104"

DocumentMeta meta = Cnpj.validate("12.ABC.345/01DE-35").meta();
meta.isHeadOffice();                  // false
meta.isAlphanumeric();                // true
```

Com o objeto você tem listas de permissão e de bloqueio e a versão que lança exceção:

```java
import io.github.capibr.core.ValidationException;

new Cnpj("84.773.274/0001-03").denyList("84773274000103").validate().reason(); // ReasonCode.DENIED
new Cnpj("11.111.111/1111-11").allowList("11111111111111").isValid();          // true

try {
    new Cnpj("11.111.111/1111-11").validateOrFail();
} catch (ValidationException e) {
    e.reason(); // ReasonCode.KNOWN_INVALID
}
```

As listas comparam o valor sem máscara e em maiúsculas: `"12.abc.345/01de-35"` e
`"12ABC34501DE35"` são o mesmo valor. A lista de permissão vence tudo, inclusive o dígito
verificador, e um valor aceito por ela não traz `meta`.

## API

| Java                                   | TypeScript          | O que faz                                                                                    |
| -------------------------------------- | ------------------- | -------------------------------------------------------------------------------------------- |
| `Cnpj.isValid(v)`                      | `isValid(v)`        | `true` quando é um CNPJ válido (numérico ou alfanumérico), com ou sem máscara                |
| `Cnpj.validate(v)`                     | `validate(v)`       | `ValidationResult` com `valid()`, `reason()`, `normalized()` e `meta()`                      |
| `Cnpj.format(v)`                       | `format(v)`         | Aplica a máscara `00.000.000/0000-00`; o que não cabe na máscara volta só sem os separadores |
| `Cnpj.strip(v)`                        | `strip(v)`          | Tira os separadores (espaços ASCII, `.`, `/` e `-`) e passa as letras para maiúsculas        |
| `Cnpj.generate(formatted)`             | `generate(f)`       | Um CNPJ numérico válido e aleatório, para dados de teste                                     |
| `Cnpj.generateAlphanumeric(formatted)` | `generate(f, true)` | Um CNPJ alfanumérico válido e aleatório, com pelo menos uma letra                            |
| `new Cnpj(v)`                          | `new Cnpj(v)`       | Mesmo comportamento, com `allowList()`, `denyList()`, `validateOrFail()` e `raw()`           |

Em vez de `generate(formatted, alphanumeric)` com dois booleanos seguidos, que é fácil de trocar
de ordem, o Java tem um método para cada formato; os sorteios são os mesmos das outras
linguagens.

### Motivos de rejeição

Os valores de `ReasonCode`, na ordem em que são verificados (as listas vêm antes do cálculo):

| `reason`          | Quando                                                                              |
| ----------------- | ----------------------------------------------------------------------------------- |
| `invalid_format`  | O valor é `null`                                                                    |
| `denied`          | O valor está na lista de bloqueio                                                   |
| `wrong_length`    | Não sobram 14 caracteres depois de tirar os separadores                             |
| `invalid_format`  | Sobra um caractere fora de `0-9A-Z` no corpo ou uma letra nos dígitos verificadores |
| `known_invalid`   | Os 14 dígitos são iguais (`00.000.000/0000-00` a `99.999.999/9999-99`)              |
| `bad_check_digit` | Os dígitos verificadores não batem                                                  |

O tamanho conta bytes em UTF-8, como o `strlen()` do PHP e os pacotes TypeScript e Python, para
que todas as linguagens deem o mesmo motivo quando a entrada tem acentos: `"é"` conta como 2, e
um surrogate solto conta como 3 (o U+FFFD que o `TextEncoder` escreve no lugar dele).

`meta()` traz dois campos:

| Campo              | O que diz                                                          |
| ------------------ | ------------------------------------------------------------------ |
| `isHeadOffice()`   | `true` quando a ordem (posições 9 a 12) é `0001`, isto é, a matriz |
| `isAlphanumeric()` | `true` quando o CNPJ tem alguma letra                              |

`generate()` serve para dados de teste: os números passam na validação, mas são aleatórios e podem
coincidir com o CNPJ de uma empresa real. Para uma sequência repetível, passe uma fonte com semente:
`RandomSource.useSource(RandomSource.fromUnitInterval(new java.util.Random(42)::nextDouble))` (veja
o [`capibr-core`](../core)).

## O CNPJ alfanumérico

A partir de julho de 2026 a Receita Federal passa a emitir CNPJs com letras: as 12 primeiras
posições (raiz e ordem) aceitam `0-9` e `A-Z`, e as 2 últimas (os dígitos verificadores)
continuam sendo números. Os CNPJs numéricos já emitidos continuam valendo. O cálculo do dígito
verificador é o mesmo módulo 11 de sempre, com cada caractere valendo o seu código ASCII menos
48: `0` a `9` valem 0 a 9 e `A` a `Z` valem 17 a 42.

Letras minúsculas de `a` a `z` são aceitas e convertidas para maiúsculas (`strip()` e
`normalized()` já vêm em maiúsculas); outras letras, como `é` ou `ı`, ficam como estão e dão
`invalid_format` (por isso não se usa `toUpperCase()`, que mudaria algumas delas).

## Licença

[MIT](LICENSE) · Parte da [Capibr](https://github.com/capibr), ferramentas abertas para o que só
existe no Brasil.
