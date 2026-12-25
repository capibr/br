<p align="center">
  <a href="https://capibr.github.io/bibliotecas/payment-card"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="96" alt="Capi, a capivara da Capibr"></a>
</p>

<h1 align="center">@capibr/payment-card</h1>

<p align="center">
  <strong>Validação, formatação e geração de número de cartão de pagamento para TypeScript e JavaScript.</strong><br>
  Offline, sem dependências de terceiros e com a mesma API em PHP, Python e Java.
</p>

<p align="center">
  <a href="https://www.npmjs.com/package/@capibr/payment-card"><img src="https://img.shields.io/npm/v/@capibr/payment-card?style=flat-square&color=1F9D55&label=npm" alt="Versão no npm"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/capibr/br/ci.yml?branch=main&style=flat-square&label=CI" alt="CI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/badge/cobertura-100%25-1F9D55?style=flat-square" alt="Cobertura 100%"></a>
  <a href="https://nodejs.org"><img src="https://img.shields.io/node/v/@capibr/payment-card?style=flat-square&color=15402A" alt="Node.js"></a>
  <a href="https://github.com/capibr/br/blob/main/packages/js/payment-card/LICENSE"><img src="https://img.shields.io/badge/licen%C3%A7a-MIT-0E2A1B?style=flat-square" alt="Licença MIT"></a>
</p>

<p align="center">
  <a href="https://capibr.github.io/bibliotecas/payment-card"><b>Documentação</b></a> ·
  <a href="https://capibr.github.io/ferramentas/#payment-card">Testar no navegador</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/php/payment-card">PHP</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/python/payment-card">Python</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/java/payment-card">Java</a>
</p>

<br>

Confere o tamanho (8 a 19 dígitos, como na ISO/IEC 7812) e o dígito verificador pelo algoritmo de
Luhn, e tenta identificar a bandeira pelo BIN (Visa, Mastercard, American Express, Elo e Hipercard).
Não diz se o cartão existe, está ativo ou tem limite.

## Instalação

```sh
npm install @capibr/payment-card
```

Node.js 22 ou mais recente. Pacote ESM com tipos incluídos; em CommonJS,
`require('@capibr/payment-card')` funciona a partir do Node.js 22.12. Sem dependências além de
[`@capibr/core`](https://github.com/capibr/br/tree/main/packages/js/core).

## Uso

```ts
import { format, generate, isValid, strip, validate } from '@capibr/payment-card';

isValid('4111 1111 1111 1111'); // true
isValid('4111 1111 1111 1112'); // false
format('4111111111111111'); // '4111 1111 1111 1111'
format('378282246310005'); // '3782 822463 10005' (Amex)
strip('4111-1111-1111-1111'); // '4111111111111111'
generate(); // um número Visa de teste, sem espaços
generate('elo'); // um número Elo de teste
generate('amex', true); // um número Amex de teste, agrupado

validate('4111111111111112');
// { valid: false, reason: 'bad_check_digit', normalized: '4111111111111112', meta: null }

validate('6362970000457013').meta?.brand; // 'elo'
```

Com a classe você tem listas de permissão e de bloqueio e a versão que lança exceção:

```ts
import { PaymentCard, ValidationException } from '@capibr/payment-card';

new PaymentCard('4111111111111111').denyList(['4111 1111 1111 1111']).validate().reason; // 'denied'

try {
    new PaymentCard('0000 0000 0000 0000').validateOrFail();
} catch (e) {
    if (e instanceof ValidationException) {
        e.reason; // 'known_invalid'
    }
}
```

As listas comparam só os dígitos. A lista de permissão vence tudo, inclusive o dígito
verificador, e um valor aceito por ela não traz `meta`.

## API

| Função ou método                              | Devolve            | O que faz                                                                            |
| --------------------------------------------- | ------------------ | ------------------------------------------------------------------------------------ |
| `isValid(value)`                              | `boolean`          | `true` quando tem de 8 a 19 dígitos e passa no Luhn, com ou sem separadores          |
| `validate(value)`                             | `ValidationResult` | `{ valid, reason, normalized, meta }`, com a bandeira em `meta.brand`                |
| `format(value)`                               | `string`           | Agrupa os dígitos como no cartão; o que não tem de 12 a 19 dígitos volta sem espaços |
| `strip(value)`                                | `string`           | Tira tudo o que não é dígito                                                         |
| `generate(brand = 'visa', formatted = false)` | `string`           | Um número de teste da bandeira pedida                                                |
| `new PaymentCard(value)`                      | `PaymentCard`      | Mesmo comportamento, com `allowList()`, `denyList()`, `validateOrFail()` e `raw()`   |

O tipo `CardBrand` (`'visa' | 'mastercard' | 'amex' | 'elo' | 'hipercard'`) também é exportado.

## Bandeira

`meta.brand` vem do começo do número (o BIN), testado nesta ordem: Elo e Hipercard antes, porque
alguns dos seus BINs começam com 4, 5 ou 6 e seriam lidos como Visa ou Mastercard.

| `meta.brand` | BINs                                                                                                        |
| ------------ | ----------------------------------------------------------------------------------------------------------- |
| `elo`        | BINs e faixas da Elo, como `401178`, `504175`, `506699` a `506778`, `509xxx`, `636368`, `6500xx` a `6550xx` |
| `hipercard`  | `384100`, `384140`, `384160`, `606282`, `637095`, `637568`, `637599`, `637609`, `637612`                    |
| `amex`       | Começa com `34` ou `37`                                                                                     |
| `visa`       | Começa com `4`                                                                                              |
| `mastercard` | De `51` a `55` e de `2221` a `2720`                                                                         |
| `null`       | Nenhuma das anteriores (Diners, Discover, JCB e outras)                                                     |

A bandeira é uma estimativa: as faixas mudam quando os emissores mudam, então não use
`meta.brand` para autorizar um pagamento.

`meta.brand` sai só do prefixo (o BIN): o tamanho do número não é conferido contra a bandeira. Um
número de 8 a 19 dígitos que passa no Luhn é válido seja qual for a bandeira, então
`3400000000000000` (16 dígitos) vem como `amex`, embora os cartões American Express tenham 15, e
`4111111111119` (13 dígitos) vem como `visa`.

## Formato

`format()` agrupa os dígitos como no cartão impresso: `4-6-5` para American Express (15 dígitos,
`34` ou `37`), `4-6-4` para Diners Club (14 dígitos, `30`, `36` ou `38`) e grupos de quatro para
os demais de 12 a 19 dígitos. Com menos de 12 ou mais de 19 dígitos, devolve só os dígitos.

### Motivos de rejeição

Na ordem em que são verificados (as listas vêm antes do cálculo):

| `reason`          | Quando                                                           |
| ----------------- | ---------------------------------------------------------------- |
| `invalid_format`  | A entrada não é string (`null`, número, objeto)                  |
| `denied`          | O valor está na lista de bloqueio                                |
| `wrong_length`    | Sobram menos de 8 ou mais de 19 dígitos depois de tirar o resto  |
| `known_invalid`   | Todos os dígitos são iguais (`0000 0000 0000 0000`, por exemplo) |
| `bad_check_digit` | O número não passa no algoritmo de Luhn                          |

`generate(brand = 'visa', formatted = false)` gera números de teste da bandeira pedida (`visa`,
`mastercard`, `amex`, `elo` ou `hipercard`), que passam no Luhn e são reconhecidos como dessa
bandeira, mas não são cartões reais. Uma bandeira desconhecida lança `RangeError`.

## Licença

[MIT](https://github.com/capibr/br/blob/main/packages/js/payment-card/LICENSE) · Parte da
[Capibr](https://github.com/capibr), ferramentas abertas para o que só existe no Brasil.
