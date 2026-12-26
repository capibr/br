<p align="center">
  <a href="https://capibr.github.io/bibliotecas/cns"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="96" alt="Capi, a capivara da Capibr"></a>
</p>

<h1 align="center">@capibr/cns</h1>

<p align="center">
  <strong>Validação, formatação e geração do CNS, o cartão do SUS, para TypeScript e JavaScript.</strong><br>
  Offline, sem dependências de terceiros e com a mesma API em PHP, Python e Java.
</p>

<p align="center">
  <a href="https://www.npmjs.com/package/@capibr/cns"><img src="https://img.shields.io/npm/v/@capibr/cns?style=flat-square&color=1F9D55&label=npm" alt="Versão no npm"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/capibr/br/ci.yml?branch=main&style=flat-square&label=CI" alt="CI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/badge/cobertura-100%25-1F9D55?style=flat-square" alt="Cobertura 100%"></a>
  <a href="https://nodejs.org"><img src="https://img.shields.io/node/v/@capibr/cns?style=flat-square&color=15402A" alt="Node.js"></a>
  <a href="https://github.com/capibr/br/blob/main/packages/js/cns/LICENSE"><img src="https://img.shields.io/badge/licen%C3%A7a-MIT-0E2A1B?style=flat-square" alt="Licença MIT"></a>
</p>

<p align="center">
  <a href="https://capibr.github.io/bibliotecas/cns"><b>Documentação</b></a> ·
  <a href="https://capibr.github.io/ferramentas/#cns">Testar no navegador</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/php/cns">PHP</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/python/cns">Python</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/java/cns">Java</a>
</p>

<br>

Segue a rotina de validação do Ministério da Saúde: o cartão definitivo (começa com 1 ou 2) é
montado a partir de um PIS, e o provisório (começa com 7, 8 ou 9) precisa ter a soma ponderada
divisível por 11.

## Instalação

```sh
npm install @capibr/cns
```

Node.js 22 ou mais recente. Pacote ESM com tipos incluídos; em CommonJS, `require('@capibr/cns')`
funciona a partir do Node.js 22.12. Sem dependências além de
[`@capibr/core`](https://github.com/capibr/br/tree/main/packages/js/core).

## Uso

```ts
import { format, generate, isValid, strip, validate } from '@capibr/cns';

isValid('700 0000 0000 0005'); // true
isValid('700 0000 0000 0004'); // false
format('100000000060018'); // '100 0000 0006 0018'
strip('100 0000 0006 0018'); // '100000000060018'
generate(); // um CNS provisório válido, sem máscara
generate(true); // um CNS provisório válido, com máscara

validate('300 0000 0000 0000');
// { valid: false, reason: 'invalid_format', normalized: '300000000000000', meta: null }

validate('100 0000 0006 0018').meta?.type; // 'definitive'
validate('700 0000 0000 0005').meta?.type; // 'provisional'
```

Com a classe você tem listas de permissão e de bloqueio e a versão que lança exceção:

```ts
import { Cns, ValidationException } from '@capibr/cns';

new Cns('700 0000 0000 0005').denyList(['700000000000005']).validate().reason; // 'denied'
new Cns('300 0000 0000 0000').allowList(['300000000000000']).isValid(); // true

try {
    new Cns('700 0000 0000 0004').validateOrFail();
} catch (e) {
    if (e instanceof ValidationException) {
        e.reason; // 'bad_check_digit'
    }
}
```

As listas comparam sem máscara: `'700 0000 0000 0005'` e `'700000000000005'` são o mesmo valor. A
lista de permissão vence tudo, inclusive o dígito verificador, e um valor aceito por ela não traz
`meta`.

## API

| Função ou método              | Devolve            | O que faz                                                                                    |
| ----------------------------- | ------------------ | -------------------------------------------------------------------------------------------- |
| `isValid(value)`              | `boolean`          | `true` quando é um CNS válido, com ou sem máscara                                            |
| `validate(value)`             | `ValidationResult` | `{ valid, reason, normalized, meta }`                                                        |
| `format(value)`               | `string`           | Aplica a máscara `000 0000 0000 0000`; o que não cabe na máscara volta só sem os separadores |
| `strip(value)`                | `string`           | Tira tudo o que não é dígito                                                                 |
| `generate(formatted = false)` | `string`           | Um CNS provisório (7, 8 ou 9) válido e aleatório, para dados de teste                        |
| `new Cns(value)`              | `Cns`              | Mesmo comportamento, com `allowList()`, `denyList()`, `validateOrFail()` e `raw()`           |

### Motivos de rejeição

Na ordem em que são verificados (as listas vêm antes do cálculo):

| `reason`          | Quando                                                              |
| ----------------- | ------------------------------------------------------------------- |
| `invalid_format`  | A entrada não é string (antes de tudo)                              |
| `denied`          | O valor está na lista de bloqueio                                   |
| `wrong_length`    | Não sobram 15 dígitos depois de tirar o resto                       |
| `invalid_format`  | Com 15 dígitos, o primeiro não é 1, 2, 7, 8 nem 9                   |
| `bad_check_digit` | A soma ou os dígitos finais não batem com a regra do tipo de cartão |

`meta.type` traz o tipo do cartão pelo primeiro dígito:

| 1º dígito | `meta.type`   | Regra                                                                                     |
| --------- | ------------- | ----------------------------------------------------------------------------------------- |
| 1 ou 2    | `definitive`  | PIS nos 11 primeiros dígitos (pesos 15 a 5), depois `000` e o dígito, ou `001` e o dígito |
| 7, 8 ou 9 | `provisional` | A soma de cada dígito vezes o peso (15 a 1) é divisível por 11                            |

`generate()` gera só cartões provisórios e serve para dados de teste: os números passam na
validação, mas são aleatórios (sem fonte criptográfica) e podem coincidir com o cartão de uma
pessoa real.

## Licença

[MIT](https://github.com/capibr/br/blob/main/packages/js/cns/LICENSE) · Parte da
[Capibr](https://github.com/capibr), ferramentas abertas para o que só existe no Brasil.
