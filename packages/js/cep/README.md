<p align="center">
  <a href="https://capibr.github.io/bibliotecas/cep"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="96" alt="Capi, a capivara da Capibr"></a>
</p>

<h1 align="center">@capibr/cep</h1>

<p align="center">
  <strong>Validação, formatação e geração de CEP para TypeScript e JavaScript.</strong><br>
  Offline, sem dependências de terceiros e com a mesma API em PHP, Python e Java.
</p>

<p align="center">
  <a href="https://www.npmjs.com/package/@capibr/cep"><img src="https://img.shields.io/npm/v/@capibr/cep?style=flat-square&color=1F9D55&label=npm" alt="Versão no npm"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/capibr/br/ci.yml?branch=main&style=flat-square&label=CI" alt="CI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/badge/cobertura-100%25-1F9D55?style=flat-square" alt="Cobertura 100%"></a>
  <a href="https://nodejs.org"><img src="https://img.shields.io/node/v/@capibr/cep?style=flat-square&color=15402A" alt="Node.js"></a>
  <a href="https://github.com/capibr/br/blob/main/packages/js/cep/LICENSE"><img src="https://img.shields.io/badge/licen%C3%A7a-MIT-0E2A1B?style=flat-square" alt="Licença MIT"></a>
</p>

<p align="center">
  <a href="https://capibr.github.io/bibliotecas/cep"><b>Documentação</b></a> ·
  <a href="https://capibr.github.io/ferramentas/#cep">Testar no navegador</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/php/cep">PHP</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/python/cep">Python</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/java/cep">Java</a>
</p>

<br>

Confere só o formato: um CEP é válido quando sobram exatamente 8 dígitos depois de tirar o resto. O
CEP não tem dígito verificador, e a faixa (estado, cidade, logradouro) fica com a sua aplicação,
porque os Correios podem criar faixas novas a qualquer momento.

## Instalação

```sh
npm install @capibr/cep
```

Node.js 22 ou mais recente. Pacote ESM com tipos incluídos; em CommonJS, `require('@capibr/cep')`
funciona a partir do Node.js 22.12. Sem dependências além de
[`@capibr/core`](https://github.com/capibr/br/tree/main/packages/js/core).

## Uso

```ts
import { format, generate, isValid, strip, validate } from '@capibr/cep';

isValid('78000-000'); // true
isValid('78000-00'); // false
format('78000000'); // '78000-000'
strip('78.000-000'); // '78000000'
generate(); // um CEP válido, sem máscara
generate(true); // um CEP válido, com máscara

validate('78000-00');
// { valid: false, reason: 'wrong_length', normalized: '7800000', meta: null }

validate('78000-000');
// { valid: true, reason: null, normalized: '78000000', meta: null }
```

Com a classe você tem listas de permissão e de bloqueio e a versão que lança exceção:

```ts
import { Cep, ValidationException } from '@capibr/cep';

new Cep('78000-000').denyList(['78000000']).validate().reason; // 'denied'
new Cep('123').allowList(['123']).isValid(); // true

try {
    new Cep('78000-00').validateOrFail();
} catch (e) {
    if (e instanceof ValidationException) {
        e.reason; // 'wrong_length'
    }
}
```

As listas comparam sem máscara: `'78000-000'` e `'78000000'` são o mesmo valor. A lista de
permissão vence tudo, inclusive o tamanho.

## API

| Função ou método              | Devolve            | O que faz                                                                           |
| ----------------------------- | ------------------ | ----------------------------------------------------------------------------------- |
| `isValid(value)`              | `boolean`          | `true` quando é um CEP válido, com ou sem máscara                                   |
| `validate(value)`             | `ValidationResult` | `{ valid, reason, normalized, meta }`                                               |
| `format(value)`               | `string`           | Aplica a máscara `00000-000`; o que não cabe na máscara volta só sem os separadores |
| `strip(value)`                | `string`           | Tira tudo o que não é dígito                                                        |
| `generate(formatted = false)` | `string`           | Um CEP aleatório de 8 dígitos, para dados de teste                                  |
| `new Cep(value)`              | `Cep`              | Mesmo comportamento, com `allowList()`, `denyList()`, `validateOrFail()` e `raw()`  |

### Motivos de rejeição

Na ordem em que são verificados (as listas vêm antes do tamanho):

| `reason`         | Quando                                          |
| ---------------- | ----------------------------------------------- |
| `invalid_format` | A entrada não é string (`null`, número, objeto) |
| `denied`         | O valor está na lista de bloqueio               |
| `wrong_length`   | Não sobram 8 dígitos depois de tirar o resto    |

O CEP não traz `meta`: o resultado sempre tem `meta: null`. Só os dígitos de `0` a `9` contam;
dígitos de outros alfabetos (como `７` ou `٧`) são descartados como qualquer outro caractere.

`generate()` serve para dados de teste: os números passam na validação, mas são aleatórios (sem
fonte criptográfica) e podem não existir nos Correios.

## Licença

[MIT](https://github.com/capibr/br/blob/main/packages/js/cep/LICENSE) · Parte da
[Capibr](https://github.com/capibr), ferramentas abertas para o que só existe no Brasil.
