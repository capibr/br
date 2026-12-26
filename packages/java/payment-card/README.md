<p align="center">
  <a href="https://capibr.github.io/bibliotecas/payment-card"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="96" alt="Capi, a capivara da Capibr"></a>
</p>

<h1 align="center">capibr-payment-card (Java)</h1>

<p align="center">
  <strong>Validação, formatação e geração de número de cartão de pagamento para Java.</strong><br>
  Offline, sem dependências de terceiros e com a mesma API em TypeScript, PHP e Python.
</p>

<p align="center">
  <a href="https://central.sonatype.com/artifact/io.github.capibr/capibr-payment-card"><img src="https://img.shields.io/maven-central/v/io.github.capibr/capibr-payment-card?style=flat-square&color=1F9D55&label=maven%20central" alt="Versão no Maven Central"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/capibr/br/ci.yml?branch=main&style=flat-square&label=CI" alt="CI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/badge/cobertura-100%25-1F9D55?style=flat-square" alt="Cobertura 100%"></a>
  <a href="https://openjdk.org"><img src="https://img.shields.io/badge/java-17%2B-15402A?style=flat-square" alt="Java 17 ou mais recente"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/licen%C3%A7a-MIT-0E2A1B?style=flat-square" alt="Licença MIT"></a>
</p>

<p align="center">
  <a href="https://capibr.github.io/bibliotecas/payment-card"><b>Documentação</b></a> ·
  <a href="https://capibr.github.io/ferramentas/#payment-card">Testar no navegador</a> ·
  <a href="../../js/payment-card">TypeScript</a> ·
  <a href="../../php/payment-card">PHP</a> ·
  <a href="../../python/payment-card">Python</a>
</p>

<br>

Confere o tamanho (8 a 19 dígitos, como na ISO/IEC 7812) e o dígito verificador pelo algoritmo de
Luhn, e tenta identificar a bandeira pelo BIN (Visa, Mastercard, American Express, Elo e Hipercard).
Não diz se o cartão existe, está ativo ou tem limite.

## Instalação

<!-- x-release-please-start-version -->

Maven:

```xml
<dependency>
    <groupId>io.github.capibr</groupId>
    <artifactId>capibr-payment-card</artifactId>
    <version>0.1.1</version>
</dependency>
```

Gradle:

```kotlin
implementation("io.github.capibr:capibr-payment-card:0.1.1")
```

<!-- x-release-please-end -->

Java 17 ou mais recente. Sem dependências além de [`capibr-core`](../core). O jar é o módulo
`io.github.capibr.paymentcard`, que já traz o `io.github.capibr.core` (`requires transitive`).

## Uso

```java
import io.github.capibr.paymentcard.CardBrand;
import io.github.capibr.paymentcard.PaymentCard;

PaymentCard.isValid("4111 1111 1111 1111");              // true
PaymentCard.isValid("4111 1111 1111 1112");              // false
PaymentCard.format("4111111111111111");                  // "4111 1111 1111 1111"
PaymentCard.strip("4111-1111-1111-1111");                // "4111111111111111"
PaymentCard.generate();                                  // um número Visa de teste, sem espaços
PaymentCard.generate(CardBrand.ELO);                     // um número Elo de teste
PaymentCard.generate(CardBrand.AMEX, true);              // um Amex de teste, agrupado (4-6-5)
PaymentCard.validate("5555555555554444").meta().brand(); // "mastercard"
```

Com o objeto você tem listas de permissão e de bloqueio e a versão que lança exceção:

```java
import io.github.capibr.core.ValidationException;

new PaymentCard("4111111111111111").denyList("4111-1111-1111-1111").validate().reason(); // ReasonCode.DENIED
new PaymentCard("4111111111111112").allowList("4111111111111112").isValid();             // true

try {
    new PaymentCard("4111 1111 1111 1112").validateOrFail();
} catch (ValidationException e) {
    e.reason(); // ReasonCode.BAD_CHECK_DIGIT
}
```

As listas aceitam vários valores (`allowList("a", "b")`) ou qualquer `Iterable<String>`, e comparam
sem máscara: `"4111 1111 1111 1111"` e `"4111111111111111"` são o mesmo valor. A lista de permissão
vence tudo, inclusive o dígito verificador, e um valor aceito por ela não traz `meta`.

## API

| Java                                     | TypeScript           | O que faz                                                                                                |
| ---------------------------------------- | -------------------- | -------------------------------------------------------------------------------------------------------- |
| `PaymentCard.isValid(v)`                 | `isValid(v)`         | `true` quando tem de 8 a 19 dígitos e passa no Luhn, com ou sem separadores                              |
| `PaymentCard.validate(v)`                | `validate(v)`        | `ValidationResult` com `valid()`, `reason()`, `normalized()` e `meta()` (a bandeira em `meta().brand()`) |
| `PaymentCard.format(v)`                  | `format(v)`          | Agrupa os dígitos como no cartão; o que não tem de 12 a 19 dígitos volta sem espaços                     |
| `PaymentCard.strip(v)`                   | `strip(v)`           | Tira tudo o que não é dígito de 0 a 9                                                                    |
| `PaymentCard.generate(brand, formatted)` | `generate(b, f)`     | Um número de teste da bandeira pedida (`PaymentCard.generate()` é Visa, sem espaços)                     |
| `CardBrand`                              | `CardBrand`          | As cinco bandeiras do gerador; `code()` dá o texto (`"visa"`)                                            |
| `new PaymentCard(v)`                     | `new PaymentCard(v)` | Mesmo comportamento, com `allowList()`, `denyList()`, `validateOrFail()` e `raw()`                       |

### Motivos de rejeição

Os valores de `ReasonCode`, na ordem em que são verificados (as listas vêm antes do cálculo):

| `reason`          | Quando                                                           |
| ----------------- | ---------------------------------------------------------------- |
| `invalid_format`  | O valor é `null`                                                 |
| `denied`          | O valor está na lista de bloqueio                                |
| `wrong_length`    | Sobram menos de 8 ou mais de 19 dígitos depois de tirar o resto  |
| `known_invalid`   | Todos os dígitos são iguais (`0000 0000 0000 0000`, por exemplo) |
| `bad_check_digit` | O número não passa no algoritmo de Luhn                          |

`PaymentCard.generate(brand, formatted)` gera números de teste da bandeira pedida (`visa`,
`mastercard`, `amex`, `elo` ou `hipercard`), que passam no Luhn e são reconhecidos como dessa
bandeira, mas não são cartões reais. Uma bandeira `null` lança `IllegalArgumentException`. Para uma
sequência repetível, passe uma fonte com semente:
`RandomSource.useSource(RandomSource.fromUnitInterval(new java.util.Random(42)::nextDouble))` (veja
o [`capibr-core`](../core)).

## Bandeira

`meta().brand()` vem do começo do número (o BIN), testado nesta ordem: Elo e Hipercard antes, porque
alguns dos seus BINs começam com 4, 5 ou 6 e seriam lidos como Visa ou Mastercard.

| `meta().brand()` | BINs                                                                                                        |
| ---------------- | ----------------------------------------------------------------------------------------------------------- |
| `elo`            | BINs e faixas da Elo, como `401178`, `504175`, `506699` a `506778`, `509xxx`, `636368`, `6500xx` a `6550xx` |
| `hipercard`      | `384100`, `384140`, `384160`, `606282`, `637095`, `637568`, `637599`, `637609`, `637612`                    |
| `amex`           | Começa com `34` ou `37`                                                                                     |
| `visa`           | Começa com `4`                                                                                              |
| `mastercard`     | De `51` a `55` e de `2221` a `2720`                                                                         |
| `null`           | Nenhuma das anteriores (Diners, Discover, JCB e outras)                                                     |

A bandeira é uma estimativa: as faixas mudam quando os emissores mudam, então não use
`meta().brand()` para autorizar um pagamento.

`meta().brand()` sai só do prefixo (o BIN): o tamanho do número não é conferido contra a bandeira.
Um número de 8 a 19 dígitos que passa no Luhn é válido seja qual for a bandeira, então
`3400000000000000` (16 dígitos) vem como `amex`, embora os cartões American Express tenham 15, e
`4111111111119` (13 dígitos) vem como `visa`.

## Formato

`format()` agrupa os dígitos como no cartão impresso: `4-6-5` para American Express (15 dígitos,
`34` ou `37`), `4-6-4` para Diners Club (14 dígitos, `30`, `36` ou `38`) e grupos de quatro para os
demais de 12 a 19 dígitos. Com menos de 12 ou mais de 19 dígitos, devolve só os dígitos.

## Licença

[MIT](LICENSE) · Parte da [Capibr](https://github.com/capibr), ferramentas abertas para o que só
existe no Brasil.
