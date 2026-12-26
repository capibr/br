<p align="center">
  <a href="https://capibr.github.io/bibliotecas/license-plate"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="96" alt="Capi, a capivara da Capibr"></a>
</p>

<h1 align="center">@capibr/license-plate</h1>

<p align="center">
  <strong>Validação, formatação e geração de placas de veículos, no padrão Mercosul e no padrão antigo, para TypeScript e JavaScript.</strong><br>
  Offline, sem dependências de terceiros e com a mesma API em PHP, Python e Java.
</p>

<p align="center">
  <a href="https://www.npmjs.com/package/@capibr/license-plate"><img src="https://img.shields.io/npm/v/@capibr/license-plate?style=flat-square&color=1F9D55&label=npm" alt="Versão no npm"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/capibr/br/ci.yml?branch=main&style=flat-square&label=CI" alt="CI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/badge/cobertura-100%25-1F9D55?style=flat-square" alt="Cobertura 100%"></a>
  <a href="https://nodejs.org"><img src="https://img.shields.io/node/v/@capibr/license-plate?style=flat-square&color=15402A" alt="Node.js"></a>
  <a href="https://github.com/capibr/br/blob/main/packages/js/license-plate/LICENSE"><img src="https://img.shields.io/badge/licen%C3%A7a-MIT-0E2A1B?style=flat-square" alt="Licença MIT"></a>
</p>

<p align="center">
  <a href="https://capibr.github.io/bibliotecas/license-plate"><b>Documentação</b></a> ·
  <a href="https://capibr.github.io/ferramentas/#license-plate">Testar no navegador</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/php/license-plate">PHP</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/python/license-plate">Python</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/java/license-plate">Java</a>
</p>

<br>

Confere o tamanho (7 caracteres) e o padrão, Mercosul (três letras, um número, uma letra e dois
números, como `BRA1A23`) ou antigo (três letras e quatro números, como `ABC-1234`), e informa qual
dos dois a placa usa.

## Instalação

```sh
npm install @capibr/license-plate
```

Node.js 22 ou mais recente. Pacote ESM com tipos incluídos; em CommonJS,
`require('@capibr/license-plate')` funciona a partir do Node.js 22.12. Sem dependências além de
[`@capibr/core`](https://github.com/capibr/br/tree/main/packages/js/core).

## Uso

```ts
import { format, generate, isValid, strip, validate } from '@capibr/license-plate';

isValid('BRA1A23'); // true
isValid('bra-1a23'); // true
isValid('ABC-1234'); // true (padrão antigo)
isValid('BRA1AA3'); // false
strip('abc-1234'); // 'ABC1234'
format('abc1234'); // 'ABC-1234' (a placa antiga leva hífen)
format('bra-1a23'); // 'BRA1A23' (a placa Mercosul não tem separador)
generate(); // uma placa Mercosul válida
generate(true, true); // uma placa antiga válida, com hífen

validate('bra-1a23').meta?.pattern; // 'mercosul'
validate('ABC-1234').meta?.pattern; // 'old'
validate('BRA1AA3');
// { valid: false, reason: 'invalid_format', normalized: 'BRA1AA3', meta: null }
```

Com a classe você tem listas de permissão e de bloqueio e a versão que lança exceção:

```ts
import { LicensePlate, ValidationException } from '@capibr/license-plate';

new LicensePlate('BRA1A23').denyList(['bra-1a23']).validate().reason; // 'denied'
new LicensePlate('BRA1AA3').allowList(['BRA1AA3']).isValid(); // true

try {
    new LicensePlate('BRA1AA3').validateOrFail();
} catch (e) {
    if (e instanceof ValidationException) {
        e.reason; // 'invalid_format'
    }
}
```

As listas comparam o valor normalizado: `'bra-1a23'` e `'BRA1A23'` são o mesmo valor. A lista de
permissão vence tudo, e um valor aceito por ela não traz `meta`.

## API

| Função ou método           | Devolve            | O que faz                                                                                |
| -------------------------- | ------------------ | ---------------------------------------------------------------------------------------- |
| `isValid(value)`           | `boolean`          | `true` quando é uma placa válida, com ou sem separadores                                 |
| `validate(value)`          | `ValidationResult` | `{ valid, reason, normalized, meta }`                                                    |
| `format(value)`            | `string`           | Põe o hífen na placa antiga (`ABC-1234`); o resto, Mercosul inclusive, volta normalizado |
| `strip(value)`             | `string`           | Passa as letras para maiúsculas e tira tudo o que não é `A-Z` ou `0-9`                   |
| `generate(formatted, old)` | `string`           | Uma placa válida para teste: Mercosul, ou antiga com `old`; `formatted` põe o hífen      |
| `new LicensePlate(value)`  | `LicensePlate`     | Mesmo comportamento, com `allowList()`, `denyList()`, `validateOrFail()` e `raw()`       |

### Motivos de rejeição

Na ordem em que são verificados (as listas vêm antes do padrão):

| `reason`         | Quando                                                |
| ---------------- | ----------------------------------------------------- |
| `invalid_format` | A entrada não é string (`null`, número, objeto)       |
| `denied`         | O valor está na lista de bloqueio                     |
| `wrong_length`   | Não sobram 7 letras e números depois de tirar o resto |
| `invalid_format` | Os 7 caracteres não seguem nenhum dos dois padrões    |

`meta.pattern` traz o padrão da placa válida: `'mercosul'` ou `'old'` (padrão antigo).

Só as letras sem acento (`a-z`) viram maiúsculas; qualquer outro caractere, inclusive letras com
acento e caracteres fora do ASCII, é descartado, do mesmo jeito em todas as linguagens.

`generate()` serve para dados de teste: as placas passam na validação, mas são aleatórias e
podem coincidir com a placa de um veículo real.

O padrão antigo segue valendo: a Resolução CONTRAN nº 969/2022 descreve a placa anterior como três
letras e quatro números no formato `AAA-1111` e deixa os veículos circularem com ela até trocarem de
placa.

## Licença

[MIT](https://github.com/capibr/br/blob/main/packages/js/license-plate/LICENSE) · Parte da
[Capibr](https://github.com/capibr), ferramentas abertas para o que só existe no Brasil.
