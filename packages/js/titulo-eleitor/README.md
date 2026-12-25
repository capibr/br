<p align="center">
  <a href="https://capibr.github.io/bibliotecas/titulo-eleitor"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="96" alt="Capi, a capivara da Capibr"></a>
</p>

<h1 align="center">@capibr/titulo-eleitor</h1>

<p align="center">
  <strong>Validação e geração de título de eleitor para TypeScript e JavaScript.</strong><br>
  Offline, sem dependências de terceiros e com a mesma API em PHP, Python e Java.
</p>

<p align="center">
  <a href="https://www.npmjs.com/package/@capibr/titulo-eleitor"><img src="https://img.shields.io/npm/v/@capibr/titulo-eleitor?style=flat-square&color=1F9D55&label=npm" alt="Versão no npm"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/capibr/br/ci.yml?branch=main&style=flat-square&label=CI" alt="CI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/badge/cobertura-100%25-1F9D55?style=flat-square" alt="Cobertura 100%"></a>
  <a href="https://nodejs.org"><img src="https://img.shields.io/node/v/@capibr/titulo-eleitor?style=flat-square&color=15402A" alt="Node.js"></a>
  <a href="https://github.com/capibr/br/blob/main/packages/js/titulo-eleitor/LICENSE"><img src="https://img.shields.io/badge/licen%C3%A7a-MIT-0E2A1B?style=flat-square" alt="Licença MIT"></a>
</p>

<p align="center">
  <a href="https://capibr.github.io/bibliotecas/titulo-eleitor"><b>Documentação</b></a> ·
  <a href="https://capibr.github.io/ferramentas/#titulo-eleitor">Testar no navegador</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/php/titulo-eleitor">PHP</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/python/titulo-eleitor">Python</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/java/titulo-eleitor">Java</a>
</p>

<br>

Confere o tamanho, as sequências reservadas (`1111 1111 1111`), o código da UF (de 01 a 28) e os
dois dígitos verificadores (módulo 11), o primeiro sobre o número sequencial e o segundo sobre o
código da UF seguido do primeiro dígito.

## Instalação

```sh
npm install @capibr/titulo-eleitor
```

Node.js 22 ou mais recente. Pacote ESM com tipos incluídos; em CommonJS,
`require('@capibr/titulo-eleitor')` funciona a partir do Node.js 22.12. Sem dependências além de
[`@capibr/core`](https://github.com/capibr/br/tree/main/packages/js/core).

## Uso

```ts
import { format, generate, isValid, strip, validate } from '@capibr/titulo-eleitor';

isValid('1234 5678 1295'); // true
isValid('1234 5678 1294'); // false
strip('1234 5678 1295'); // '123456781295'
format('1234 5678 1295'); // '123456781295' (o título não tem máscara oficial)
generate(); // um título válido

validate('1234 5678 1294');
// { valid: false, reason: 'bad_check_digit', normalized: '123456781294', meta: null }
```

Com a classe você tem listas de permissão e de bloqueio e a versão que lança exceção:

```ts
import { TituloEleitor, ValidationException } from '@capibr/titulo-eleitor';

new TituloEleitor('1234 5678 1295').denyList(['123456781295']).validate().reason; // 'denied'
new TituloEleitor('1111 1111 1111').allowList(['111111111111']).isValid(); // true

try {
    new TituloEleitor('1111 1111 1111').validateOrFail();
} catch (e) {
    if (e instanceof ValidationException) {
        e.reason; // 'known_invalid'
    }
}
```

As listas comparam só os dígitos: `'1234 5678 1295'` e `'123456781295'` são o mesmo valor. A
lista de permissão vence tudo, inclusive os dígitos verificadores.

## API

| Função ou método           | Devolve            | O que faz                                                                                |
| -------------------------- | ------------------ | ---------------------------------------------------------------------------------------- |
| `isValid(value)`           | `boolean`          | `true` quando é um título válido, com ou sem separadores                                 |
| `validate(value)`          | `ValidationResult` | `{ valid, reason, normalized, meta }`; o título não tem `meta` (sempre `null`)           |
| `format(value)`            | `string`           | O título não tem máscara oficial: devolve só os dígitos, como `strip()`                  |
| `strip(value)`             | `string`           | Tira tudo o que não é dígito                                                             |
| `generate(formatted?)`     | `string`           | Um título válido e aleatório, para dados de teste (`formatted` é aceito e não muda nada) |
| `new TituloEleitor(value)` | `TituloEleitor`    | Mesmo comportamento, com `allowList()`, `denyList()`, `validateOrFail()` e `raw()`       |

### Motivos de rejeição

Na ordem em que são verificados (as listas vêm antes do cálculo):

| `reason`          | Quando                                              |
| ----------------- | --------------------------------------------------- |
| `invalid_format`  | A entrada não é string (`null`, número, objeto)     |
| `denied`          | O valor está na lista de bloqueio                   |
| `wrong_length`    | Não sobram 12 dígitos depois de tirar o resto       |
| `known_invalid`   | Os 12 dígitos são iguais (`0000 0000 0000` e afins) |
| `bad_check_digit` | Os dígitos verificadores não batem                  |
| `unknown_uf`      | O código da UF não vai de 01 a 28                   |

Os 12 dígitos são o número sequencial (8), o código da UF onde o título foi emitido (2, de 01
para São Paulo a 28 para o exterior) e os dois dígitos verificadores, como manda o art. 36 da
Resolução TSE nº 23.659/2021. O primeiro dígito é o resto por 11 da soma dos dígitos do
sequencial com pesos 2 a 9; o segundo é o resto por 11 da soma do código da UF e do primeiro
dígito com pesos 7, 8 e 9. Nos dois, resto 10 vira 0.

`generate()` serve para dados de teste: os números passam na validação, mas são aleatórios
(sem fonte criptográfica) e podem coincidir com o título de uma pessoa real.

## Licença

[MIT](https://github.com/capibr/br/blob/main/packages/js/titulo-eleitor/LICENSE) · Parte da
[Capibr](https://github.com/capibr), ferramentas abertas para o que só existe no Brasil.
