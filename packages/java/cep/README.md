<p align="center"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="72" alt="Capibr"></p>

# capibr-cep (Java)

Validação, formatação e geração de CEP (Código de Endereçamento Postal) para Java. Funciona offline
e confere só o formato: um CEP é válido quando sobram exatamente 8 dígitos depois de tirar o resto.
O CEP não tem dígito verificador, e a faixa (estado, cidade, logradouro) fica com a sua aplicação,
porque os Correios podem criar faixas novas a qualquer momento. A mesma API existe em TypeScript
([`@capibr/cep`](https://github.com/capibr/br/tree/main/packages/js/cep)), em PHP
([`capibr/cep`](https://github.com/capibr/br/tree/main/packages/php/cep)) e em Python
([`capibr-cep`](https://github.com/capibr/br/tree/main/packages/python/cep)).

**Documentação completa: [capibr.github.io/bibliotecas/cep](https://capibr.github.io/bibliotecas/cep)**

## Instalação

<!-- x-release-please-start-version -->

Maven:

```xml
<dependency>
    <groupId>io.github.capibr</groupId>
    <artifactId>capibr-cep</artifactId>
    <version>0.1.0</version>
</dependency>
```

Gradle:

```kotlin
implementation("io.github.capibr:capibr-cep:0.1.0")
```

<!-- x-release-please-end -->

Java 17 ou mais recente. Sem dependências além de [`capibr-core`](../core). O jar é o módulo
`io.github.capibr.cep`, que já traz o `io.github.capibr.core` (`requires transitive`).

## Uso

```java
import io.github.capibr.cep.Cep;
import io.github.capibr.core.ValidationResult;

Cep.isValid("78000-000"); // true
Cep.isValid("78000-00");  // false
Cep.format("78000000");   // "78000-000"
Cep.strip("78.000-000");  // "78000000"
Cep.generate();           // um CEP válido, sem máscara
Cep.generate(true);       // um CEP válido, com máscara

ValidationResult result = Cep.validate("78000-00");
result.valid();           // false
result.reason();          // ReasonCode.WRONG_LENGTH (code() é "wrong_length")
result.normalized();      // "7800000"
```

Com o objeto você tem listas de permissão e de bloqueio e a versão que lança exceção:

```java
import io.github.capibr.core.ValidationException;

new Cep("78000-000").denyList("78000000").validate().reason(); // ReasonCode.DENIED
new Cep("123").allowList("123").isValid();                     // true

try {
    new Cep("78000-00").validateOrFail();
} catch (ValidationException e) {
    e.reason(); // ReasonCode.WRONG_LENGTH
}
```

As listas aceitam vários valores (`allowList("a", "b")`) ou qualquer `Iterable<String>`, e comparam
sem máscara: `"78000-000"` e `"78000000"` são o mesmo valor. A lista de permissão vence tudo,
inclusive o tamanho.

## API

| Java                      | TypeScript    | O que faz                                                                             |
| ------------------------- | ------------- | ------------------------------------------------------------------------------------- |
| `Cep.isValid(v)`          | `isValid(v)`  | `true` quando é um CEP válido, com ou sem separadores                                 |
| `Cep.validate(v)`         | `validate(v)` | `ValidationResult` com `valid()`, `reason()`, `normalized()` e `meta()`               |
| `Cep.format(v)`           | `format(v)`   | Aplica a máscara `00000-000`; o que não cabe na máscara volta só sem os separadores   |
| `Cep.strip(v)`            | `strip(v)`    | Tira tudo o que não é dígito de 0 a 9                                                 |
| `Cep.generate(formatted)` | `generate(f)` | Um CEP aleatório de 8 dígitos, para dados de teste (`Cep.generate()` vem sem máscara) |
| `new Cep(v)`              | `new Cep(v)`  | Mesmo comportamento, com `allowList()`, `denyList()`, `validateOrFail()` e `raw()`    |

Motivos de rejeição (`ReasonCode`), na ordem em que são verificados (as listas vêm antes do
tamanho):

| `reason`         | Quando                                       |
| ---------------- | -------------------------------------------- |
| `invalid_format` | O valor é `null`                             |
| `denied`         | O valor está na lista de bloqueio            |
| `wrong_length`   | Não sobram 8 dígitos depois de tirar o resto |

O CEP não traz `meta`: o resultado sempre tem `meta` igual a `null`. Só os dígitos de `0` a `9`
contam; dígitos de outros alfabetos (como `７` ou `٧`) são descartados como qualquer outro caractere.

`generate()` serve para dados de teste: os números passam na validação, mas são aleatórios e podem
não existir nos Correios. Para uma sequência repetível, passe uma fonte com semente:
`RandomSource.useSource(RandomSource.fromUnitInterval(new java.util.Random(42)::nextDouble))` (veja
o [`capibr-core`](../core)).

## Licença

[MIT](LICENSE)
