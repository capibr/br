<p align="center"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="72" alt="Capibr"></p>

# capibr-renavam (Java)

Validação e geração de RENAVAM (Registro Nacional de Veículos Automotores) para Java. Funciona
offline: confere o tamanho (11 dígitos), as sequências reservadas (`11111111111`) e o dígito
verificador (módulo 11). A mesma API existe em TypeScript
([`@capibr/renavam`](https://github.com/capibr/br/tree/main/packages/js/renavam)), em PHP
([`capibr/renavam`](https://github.com/capibr/br/tree/main/packages/php/renavam)) e em Python
([`capibr-renavam`](https://github.com/capibr/br/tree/main/packages/python/renavam)).

**Documentação completa: [capibr.github.io/bibliotecas/renavam](https://capibr.github.io/bibliotecas/renavam)**

## Instalação

<!-- x-release-please-start-version -->

Maven:

```xml
<dependency>
    <groupId>io.github.capibr</groupId>
    <artifactId>capibr-renavam</artifactId>
    <version>0.1.0</version>
</dependency>
```

Gradle:

```kotlin
implementation("io.github.capibr:capibr-renavam:0.1.0")
```

<!-- x-release-please-end -->

Java 17 ou mais recente. Sem dependências além de [`capibr-core`](../core). O jar é o módulo
`io.github.capibr.renavam`, que já traz o `io.github.capibr.core` (`requires transitive`).

## Uso

```java
import io.github.capibr.renavam.Renavam;
import io.github.capibr.core.ValidationResult;

Renavam.isValid("6039 0908-553"); // true
Renavam.isValid("60390908554");   // false
Renavam.format("6039 0908-553");  // "60390908553" (o RENAVAM não tem máscara)
Renavam.strip("6039 0908-553");   // "60390908553"
Renavam.generate();               // um RENAVAM válido

ValidationResult result = Renavam.validate("60390908554");
result.valid();                   // false
result.reason();                  // ReasonCode.BAD_CHECK_DIGIT (code() é "bad_check_digit")
result.normalized();              // "60390908554"
```

Com o objeto você tem listas de permissão e de bloqueio e a versão que lança exceção:

```java
import io.github.capibr.core.ValidationException;

new Renavam("60390908553").denyList("6039 0908-553").validate().reason(); // ReasonCode.DENIED
new Renavam("11111111111").allowList("11111111111").isValid();            // true

try {
    new Renavam("11111111111").validateOrFail();
} catch (ValidationException e) {
    e.reason(); // ReasonCode.KNOWN_INVALID
}
```

As listas aceitam vários valores (`allowList("a", "b")`) ou qualquer `Iterable<String>`, e comparam
sem máscara: `"6039 0908-553"` e `"60390908553"` são o mesmo valor. A lista de permissão vence tudo,
inclusive o dígito verificador.

## API

| Java                  | TypeScript       | O que faz                                                                            |
| --------------------- | ---------------- | ------------------------------------------------------------------------------------ |
| `Renavam.isValid(v)`  | `isValid(v)`     | `true` quando é um RENAVAM válido, com ou sem separadores                            |
| `Renavam.validate(v)` | `validate(v)`    | `ValidationResult` com `valid()`, `reason()`, `normalized()` e `meta()`              |
| `Renavam.format(v)`   | `format(v)`      | O RENAVAM não tem máscara: devolve só os dígitos                                     |
| `Renavam.strip(v)`    | `strip(v)`       | Tira tudo o que não é dígito de 0 a 9                                                |
| `Renavam.generate()`  | `generate(f)`    | Um RENAVAM válido e aleatório, para dados de teste (sem `formatted`: não há máscara) |
| `new Renavam(v)`      | `new Renavam(v)` | Mesmo comportamento, com `allowList()`, `denyList()`, `validateOrFail()` e `raw()`   |

Motivos de rejeição (`ReasonCode`), na ordem em que são verificados (as listas vêm antes do
cálculo):

| `reason`          | Quando                                                   |
| ----------------- | -------------------------------------------------------- |
| `invalid_format`  | O valor é `null`                                         |
| `denied`          | O valor está na lista de bloqueio                        |
| `wrong_length`    | Não sobram 11 dígitos depois de tirar o resto            |
| `known_invalid`   | Os 11 dígitos são iguais (`00000000000` a `99999999999`) |
| `bad_check_digit` | O dígito verificador não bate                            |

O dígito verificador sai dos 10 primeiros dígitos: a soma com pesos 2, 3, 4, 5, 6, 7, 8, 9, 2 e 3,
do décimo dígito para o primeiro; o dígito é 11 menos o resto da divisão por 11, e um resultado de
10 ou 11 vira 0. Um RENAVAM do formato antigo, de 9 dígitos, entra com dois zeros à esquerda (`00` +
os 9 dígitos); sem eles, o motivo é `wrong_length`.

`generate()` serve para dados de teste: os números passam na validação, mas são aleatórios e podem
coincidir com o RENAVAM de um veículo real. Para uma sequência repetível, passe uma fonte com
semente:
`RandomSource.useSource(RandomSource.fromUnitInterval(new java.util.Random(42)::nextDouble))` (veja
o [`capibr-core`](../core)).

## Licença

[MIT](LICENSE)
