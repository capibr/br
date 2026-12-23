<p align="center"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="72" alt="Capibr"></p>

# capibr-placa (Java)

Validação, formatação e geração de placas de veículos para Java, nos dois modelos em uso: o Mercosul
(`BRA1A23`, três letras, um número, uma letra e dois números) e o antigo, cinza (`ABC-1234`, três
letras e quatro números). Funciona offline e informa qual dos dois modelos a placa usa. A mesma API
existe em TypeScript ([`@capibr/placa`](https://github.com/capibr/br/tree/main/packages/js/placa)),
em PHP ([`capibr/placa`](https://github.com/capibr/br/tree/main/packages/php/placa)) e em Python
([`capibr-placa`](https://github.com/capibr/br/tree/main/packages/python/placa)).

**Documentação completa: [capibr.github.io/bibliotecas/placa](https://capibr.github.io/bibliotecas/placa)**

## Instalação

Maven:

```xml
<dependency>
    <groupId>io.github.capibr</groupId>
    <artifactId>capibr-placa</artifactId>
    <version>0.1.0</version>
</dependency>
```

Gradle:

```kotlin
implementation("io.github.capibr:capibr-placa:0.1.0")
```

Java 17 ou mais recente. Sem dependências além de [`capibr-core`](../core). O jar é o módulo
`io.github.capibr.placa`, que já traz o `io.github.capibr.core` (`requires transitive`).

## Uso

```java
import io.github.capibr.placa.Placa;

Placa.isValid("BRA1A23");                    // true (Mercosul)
Placa.isValid("abc-1234");                   // true (antiga)
Placa.isValid("AB1CD23");                    // false
Placa.format("abc1234");                     // "ABC-1234"
Placa.strip("bra-1a23");                     // "BRA1A23"
Placa.generate();                            // uma placa Mercosul válida
Placa.generateOld();                         // uma placa antiga válida, sem hífen
Placa.generateOld(true);                     // uma placa antiga válida, com hífen
Placa.validate("abc-1234").meta().pattern(); // "old"
Placa.validate("BRA1A23").meta().pattern();  // "mercosul"
```

Com o objeto você tem listas de permissão e de bloqueio e a versão que lança exceção:

```java
import io.github.capibr.core.ValidationException;

new Placa("ABC-1234").denyList("abc1234").validate().reason(); // ReasonCode.DENIED
new Placa("1234567").allowList("1234567").isValid();           // true

try {
    new Placa("AB1CD23").validateOrFail();
} catch (ValidationException e) {
    e.reason(); // ReasonCode.INVALID_FORMAT
}
```

As listas comparam o valor normalizado (sem separadores e em maiúsculas): `"abc-1234"` e `"ABC1234"`
são o mesmo valor. A lista de permissão vence tudo, e um valor aceito por ela não traz `meta`.

## API

| Java                           | TypeScript          | O que faz                                                                                                  |
| ------------------------------ | ------------------- | ---------------------------------------------------------------------------------------------------------- |
| `Placa.isValid(v)`             | `isValid(v)`        | `true` quando é uma placa válida, Mercosul ou antiga, com ou sem hífen                                     |
| `Placa.validate(v)`            | `validate(v)`       | `ValidationResult` com `valid()`, `reason()`, `normalized()` e `meta()` (o padrão em `meta().pattern()`)   |
| `Placa.format(v)`              | `format(v)`         | Põe o hífen na placa antiga (`ABC-1234`); o resto volta só normalizado                                     |
| `Placa.strip(v)`               | `strip(v)`          | Passa `a-z` para maiúsculas e tira tudo o que não é `A-Z` ou `0-9`                                         |
| `Placa.generate()`             | `generate()`        | Uma placa Mercosul válida e aleatória, para dados de teste (sem `formatted`: a Mercosul não tem separador) |
| `Placa.generateOld(formatted)` | `generate(f, true)` | Uma placa antiga válida e aleatória (`Placa.generateOld()` vem sem hífen)                                  |
| `new Placa(v)`                 | `new Placa(v)`      | Mesmo comportamento, com `allowList()`, `denyList()`, `validateOrFail()` e `raw()`                         |

Motivos de rejeição (`ReasonCode`), na ordem em que são verificados (as listas vêm antes do padrão):

| `reason`         | Quando                                                |
| ---------------- | ----------------------------------------------------- |
| `invalid_format` | O valor é `null`                                      |
| `denied`         | O valor está na lista de bloqueio                     |
| `wrong_length`   | Não sobram 7 letras e números depois de tirar o resto |
| `invalid_format` | Os 7 caracteres não seguem nenhum dos dois padrões    |

`meta().pattern()` traz o padrão da placa válida: `"mercosul"` ou `"old"` (padrão antigo).

Só as letras sem acento (`a-z`) viram maiúsculas; qualquer outro caractere, inclusive letras com
acento e caracteres fora do ASCII, é descartado, do mesmo jeito em TypeScript, em PHP, em Python e
em Java.

`generate()` serve para dados de teste: as placas passam na validação, mas são aleatórias e podem
coincidir com a placa de um veículo real. Para uma sequência repetível, passe uma fonte com semente:
`RandomSource.useSource(RandomSource.fromUnitInterval(new java.util.Random(42)::nextDouble))` (veja
o [`capibr-core`](../core)).

O padrão antigo segue valendo: a Resolução CONTRAN nº 969/2022 descreve a placa anterior como três
letras e quatro números no formato `AAA-1111` e deixa os veículos circularem com ela até trocarem de
placa.

## Licença

[MIT](LICENSE)
