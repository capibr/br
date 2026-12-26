<p align="center">
  <a href="https://capibr.github.io/bibliotecas/pis"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="96" alt="Capi, a capivara da Capibr"></a>
</p>

<h1 align="center">@capibr/pis</h1>

<p align="center">
  <strong>Validação, formatação e geração de PIS/PASEP para TypeScript e JavaScript.</strong><br>
  Offline, sem dependências de terceiros e com a mesma API em PHP, Python e Java.
</p>

<p align="center">
  <a href="https://www.npmjs.com/package/@capibr/pis"><img src="https://img.shields.io/npm/v/@capibr/pis?style=flat-square&color=1F9D55&label=npm" alt="Versão no npm"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/capibr/br/ci.yml?branch=main&style=flat-square&label=CI" alt="CI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/badge/cobertura-100%25-1F9D55?style=flat-square" alt="Cobertura 100%"></a>
  <a href="https://nodejs.org"><img src="https://img.shields.io/node/v/@capibr/pis?style=flat-square&color=15402A" alt="Node.js"></a>
  <a href="https://github.com/capibr/br/blob/main/packages/js/pis/LICENSE"><img src="https://img.shields.io/badge/licen%C3%A7a-MIT-0E2A1B?style=flat-square" alt="Licença MIT"></a>
</p>

<p align="center">
  <a href="https://capibr.github.io/bibliotecas/pis"><b>Documentação</b></a> ·
  <a href="https://capibr.github.io/ferramentas/#pis">Testar no navegador</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/php/pis">PHP</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/python/pis">Python</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/java/pis">Java</a>
</p>

<br>

O mesmo número serve de NIT e NIS, então o pacote valida todos eles. Confere o tamanho, as
sequências reservadas (`111.11111.11-1`) e o dígito verificador (módulo 11 com pesos 3, 2, 9, 8, 7,
6, 5, 4, 3 e 2).

## Instalação

```sh
npm install @capibr/pis
```

Node.js 22 ou mais recente. Pacote ESM com tipos incluídos; em CommonJS, `require('@capibr/pis')`
funciona a partir do Node.js 22.12. Sem dependências além de
[`@capibr/core`](https://github.com/capibr/br/tree/main/packages/js/core).

## Uso

```ts
import { format, generate, isValid, strip, validate } from '@capibr/pis';

isValid('329.95061.58-9'); // true
isValid('329.95061.58-0'); // false
format('32995061589'); // '329.95061.58-9'
strip('329.95061.58-9'); // '32995061589'
generate(); // um PIS válido, sem máscara
generate(true); // um PIS válido, com máscara

validate('329.95061.58-0');
// { valid: false, reason: 'bad_check_digit', normalized: '32995061580', meta: null }
```

Com a classe você tem listas de permissão e de bloqueio e a versão que lança exceção:

```ts
import { Pis, ValidationException } from '@capibr/pis';

new Pis('329.95061.58-9').denyList(['32995061589']).validate().reason; // 'denied'
new Pis('111.11111.11-1').allowList(['111.11111.11-1']).isValid(); // true

try {
    new Pis('111.11111.11-1').validateOrFail();
} catch (e) {
    if (e instanceof ValidationException) {
        e.reason; // 'known_invalid'
    }
}
```

As listas comparam sem máscara: `'329.95061.58-9'` e `'32995061589'` são o mesmo valor. A lista
de permissão vence tudo, inclusive o dígito verificador.

## API

| Função ou método              | Devolve            | O que faz                                                                                |
| ----------------------------- | ------------------ | ---------------------------------------------------------------------------------------- |
| `isValid(value)`              | `boolean`          | `true` quando é um PIS válido, com ou sem máscara                                        |
| `validate(value)`             | `ValidationResult` | `{ valid, reason, normalized, meta }`; o PIS não tem `meta` (sempre `null`)              |
| `format(value)`               | `string`           | Aplica a máscara `000.00000.00-0`; o que não cabe na máscara volta só sem os separadores |
| `strip(value)`                | `string`           | Tira tudo o que não é dígito                                                             |
| `generate(formatted = false)` | `string`           | Um PIS válido e aleatório, para dados de teste                                           |
| `new Pis(value)`              | `Pis`              | Mesmo comportamento, com `allowList()`, `denyList()`, `validateOrFail()` e `raw()`       |

### Motivos de rejeição

Na ordem em que são verificados (as listas vêm antes do cálculo):

| `reason`          | Quando                                                         |
| ----------------- | -------------------------------------------------------------- |
| `invalid_format`  | A entrada não é string (`null`, número, objeto)                |
| `denied`          | O valor está na lista de bloqueio                              |
| `wrong_length`    | Não sobram 11 dígitos depois de tirar o resto                  |
| `known_invalid`   | Os 11 dígitos são iguais (`000.00000.00-0` a `999.99999.99-9`) |
| `bad_check_digit` | O dígito verificador não bate                                  |

O dígito verificador é 11 menos o resto da soma ponderada por 11; quando dá 10 ou 11, vira 0.

`generate()` serve para dados de teste: os números passam na validação, mas são aleatórios
(sem fonte criptográfica) e podem coincidir com o PIS de uma pessoa real.

## Licença

[MIT](https://github.com/capibr/br/blob/main/packages/js/pis/LICENSE) · Parte da
[Capibr](https://github.com/capibr), ferramentas abertas para o que só existe no Brasil.
