<p align="center">
  <a href="https://capibr.github.io/bibliotecas/renavam"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="96" alt="Capi, a capivara da Capibr"></a>
</p>

<h1 align="center">@capibr/renavam</h1>

<p align="center">
  <strong>Validação e geração de RENAVAM para TypeScript e JavaScript.</strong><br>
  Offline, sem dependências de terceiros e com a mesma API em PHP, Python e Java.
</p>

<p align="center">
  <a href="https://www.npmjs.com/package/@capibr/renavam"><img src="https://img.shields.io/npm/v/@capibr/renavam?style=flat-square&color=1F9D55&label=npm" alt="Versão no npm"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/capibr/br/ci.yml?branch=main&style=flat-square&label=CI" alt="CI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/badge/cobertura-100%25-1F9D55?style=flat-square" alt="Cobertura 100%"></a>
  <a href="https://nodejs.org"><img src="https://img.shields.io/node/v/@capibr/renavam?style=flat-square&color=15402A" alt="Node.js"></a>
  <a href="https://github.com/capibr/br/blob/main/packages/js/renavam/LICENSE"><img src="https://img.shields.io/badge/licen%C3%A7a-MIT-0E2A1B?style=flat-square" alt="Licença MIT"></a>
</p>

<p align="center">
  <a href="https://capibr.github.io/bibliotecas/renavam"><b>Documentação</b></a> ·
  <a href="https://capibr.github.io/ferramentas/#renavam">Testar no navegador</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/php/renavam">PHP</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/python/renavam">Python</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/java/renavam">Java</a>
</p>

<br>

Confere o tamanho (11 dígitos), as sequências reservadas (`11111111111`) e o dígito verificador
(módulo 11).

## Instalação

```sh
npm install @capibr/renavam
```

Node.js 22 ou mais recente. Pacote ESM com tipos incluídos; em CommonJS,
`require('@capibr/renavam')` funciona a partir do Node.js 22.12. Sem dependências além de
[`@capibr/core`](https://github.com/capibr/br/tree/main/packages/js/core).

## Uso

```ts
import { format, generate, isValid, strip, validate } from '@capibr/renavam';

isValid('60390908553'); // true
isValid('60390908550'); // false
strip('6039090855-3'); // '60390908553'
format('6039090855-3'); // '60390908553' (o RENAVAM não tem máscara)
generate(); // um RENAVAM válido (sem máscara, generate(true) devolve o mesmo)

validate('60390908550');
// { valid: false, reason: 'bad_check_digit', normalized: '60390908550', meta: null }
```

Com a classe você tem listas de permissão e de bloqueio e a versão que lança exceção:

```ts
import { Renavam, ValidationException } from '@capibr/renavam';

new Renavam('60390908553').denyList(['6039090855-3']).validate().reason; // 'denied'
new Renavam('11111111111').allowList(['11111111111']).isValid(); // true

try {
    new Renavam('11111111111').validateOrFail();
} catch (e) {
    if (e instanceof ValidationException) {
        e.reason; // 'known_invalid'
    }
}
```

As listas comparam só os dígitos: `'6039090855-3'` e `'60390908553'` são o mesmo valor. A lista
de permissão vence tudo, inclusive o dígito verificador.

## API

| Função ou método       | Devolve            | O que faz                                                                          |
| ---------------------- | ------------------ | ---------------------------------------------------------------------------------- |
| `isValid(value)`       | `boolean`          | `true` quando é um RENAVAM válido, com ou sem separadores                          |
| `validate(value)`      | `ValidationResult` | `{ valid, reason, normalized, meta }`; `meta` é sempre `null`                      |
| `format(value)`        | `string`           | O RENAVAM não tem máscara: devolve só os dígitos                                   |
| `strip(value)`         | `string`           | Tira tudo o que não é dígito                                                       |
| `generate(formatted?)` | `string`           | Um RENAVAM válido e aleatório, para dados de teste                                 |
| `new Renavam(value)`   | `Renavam`          | Mesmo comportamento, com `allowList()`, `denyList()`, `validateOrFail()` e `raw()` |

### Motivos de rejeição

Na ordem em que são verificados (as listas vêm antes do cálculo):

| `reason`          | Quando                                                   |
| ----------------- | -------------------------------------------------------- |
| `invalid_format`  | A entrada não é string (`null`, número, objeto)          |
| `denied`          | O valor está na lista de bloqueio                        |
| `wrong_length`    | Não sobram 11 dígitos depois de tirar o resto            |
| `known_invalid`   | Os 11 dígitos são iguais (`00000000000` a `99999999999`) |
| `bad_check_digit` | O dígito verificador não bate                            |

O dígito verificador sai dos 10 primeiros dígitos: a soma com pesos 2, 3, 4, 5, 6, 7, 8, 9, 2 e 3,
do décimo dígito para o primeiro; o dígito é 11 menos o resto da divisão por 11, e um resultado
de 10 ou 11 vira 0. Um RENAVAM do formato antigo, de 9 dígitos, entra com dois zeros à esquerda
(`00` + os 9 dígitos); sem eles, o motivo é `wrong_length`.

`generate()` serve para dados de teste: os números passam na validação, mas são aleatórios
(sem fonte criptográfica) e podem coincidir com o RENAVAM de um veículo real.

## Licença

[MIT](https://github.com/capibr/br/blob/main/packages/js/renavam/LICENSE) · Parte da
[Capibr](https://github.com/capibr), ferramentas abertas para o que só existe no Brasil.
