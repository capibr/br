<p align="center"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="72" alt="Capibr"></p>

# capibr-titulo-eleitor (Java)

Validação e geração de título de eleitor (número de inscrição eleitoral) para Java. Funciona
offline: confere o tamanho, as sequências reservadas (`1111 1111 1111`), o código da UF (de 01 a 28)
e os dois dígitos verificadores (módulo 11), o primeiro sobre o número sequencial e o segundo sobre
o código da UF seguido do primeiro dígito. A mesma API existe em TypeScript
([`@capibr/titulo-eleitor`](https://github.com/capibr/br/tree/main/packages/js/titulo-eleitor)), em
PHP ([`capibr/titulo-eleitor`](https://github.com/capibr/br/tree/main/packages/php/titulo-eleitor))
e em Python
([`capibr-titulo-eleitor`](https://github.com/capibr/br/tree/main/packages/python/titulo-eleitor)).

**Documentação completa: [capibr.github.io/bibliotecas/titulo-eleitor](https://capibr.github.io/bibliotecas/titulo-eleitor)**

## Instalação

<!-- x-release-please-start-version -->

Maven:

```xml
<dependency>
    <groupId>io.github.capibr</groupId>
    <artifactId>capibr-titulo-eleitor</artifactId>
    <version>0.1.0</version>
</dependency>
```

Gradle:

```kotlin
implementation("io.github.capibr:capibr-titulo-eleitor:0.1.0")
```

<!-- x-release-please-end -->

Java 17 ou mais recente. Sem dependências além de [`capibr-core`](../core). O jar é o módulo
`io.github.capibr.tituloeleitor`, que já traz o `io.github.capibr.core` (`requires transitive`).

## Uso

```java
import io.github.capibr.core.ValidationResult;
import io.github.capibr.tituloeleitor.TituloEleitor;

TituloEleitor.isValid("1234 5678 1295"); // true
TituloEleitor.isValid("123456781294");   // false
TituloEleitor.format("1234 5678 1295");  // "123456781295" (o título não tem máscara)
TituloEleitor.strip("1234 5678 1295");   // "123456781295"
TituloEleitor.generate();                // um título de eleitor válido

ValidationResult result = TituloEleitor.validate("123456780094");
result.valid();                          // false
result.reason();                         // ReasonCode.UNKNOWN_UF (code() é "unknown_uf")
```

Com o objeto você tem listas de permissão e de bloqueio e a versão que lança exceção:

```java
import io.github.capibr.core.ValidationException;

new TituloEleitor("123456781295").denyList("1234 5678 1295").validate().reason(); // ReasonCode.DENIED
new TituloEleitor("111111111111").allowList("111111111111").isValid();            // true

try {
    new TituloEleitor("111111111111").validateOrFail();
} catch (ValidationException e) {
    e.reason(); // ReasonCode.KNOWN_INVALID
}
```

O artefato é `capibr-titulo-eleitor`, e o pacote Java é `io.github.capibr.tituloeleitor` (um nome de
pacote Java não leva hífen). As listas aceitam vários valores (`allowList("a", "b")`) ou qualquer
`Iterable<String>`, e comparam sem máscara: `"1234 5678 1295"` e `"123456781295"` são o mesmo valor.
A lista de permissão vence tudo, inclusive o dígito verificador.

## API

| Java                        | TypeScript             | O que faz                                                                           |
| --------------------------- | ---------------------- | ----------------------------------------------------------------------------------- |
| `TituloEleitor.isValid(v)`  | `isValid(v)`           | `true` quando é um título de eleitor válido, com ou sem separadores                 |
| `TituloEleitor.validate(v)` | `validate(v)`          | `ValidationResult` com `valid()`, `reason()`, `normalized()` e `meta()`             |
| `TituloEleitor.format(v)`   | `format(v)`            | O título não tem máscara: devolve só os dígitos                                     |
| `TituloEleitor.strip(v)`    | `strip(v)`             | Tira tudo o que não é dígito de 0 a 9                                               |
| `TituloEleitor.generate()`  | `generate(f)`          | Um título válido e aleatório, para dados de teste (sem `formatted`: não há máscara) |
| `new TituloEleitor(v)`      | `new TituloEleitor(v)` | Mesmo comportamento, com `allowList()`, `denyList()`, `validateOrFail()` e `raw()`  |

Motivos de rejeição (`ReasonCode`), na ordem em que são verificados (as listas vêm antes do
cálculo):

| `reason`          | Quando                                              |
| ----------------- | --------------------------------------------------- |
| `invalid_format`  | O valor é `null`                                    |
| `denied`          | O valor está na lista de bloqueio                   |
| `wrong_length`    | Não sobram 12 dígitos depois de tirar o resto       |
| `known_invalid`   | Os 12 dígitos são iguais (`0000 0000 0000` e afins) |
| `bad_check_digit` | Os dígitos verificadores não batem                  |
| `unknown_uf`      | O código da UF não vai de 01 a 28                   |

Os 12 dígitos são o número sequencial (8), o código da UF onde o título foi emitido (2, de 01 para
São Paulo a 28 para o exterior) e os dois dígitos verificadores, como manda o art. 36 da Resolução
TSE nº 23.659/2021. O primeiro dígito é o resto por 11 da soma dos dígitos do sequencial com pesos 2
a 9; o segundo é o resto por 11 da soma do código da UF e do primeiro dígito com pesos 7, 8 e 9. Nos
dois, resto 10 vira 0.

`generate()` serve para dados de teste: os números passam na validação, mas são aleatórios e podem
coincidir com o título de uma pessoa real. Para uma sequência repetível, passe uma fonte com
semente:
`RandomSource.useSource(RandomSource.fromUnitInterval(new java.util.Random(42)::nextDouble))` (veja
o [`capibr-core`](../core)).

## Licença

[MIT](LICENSE)
