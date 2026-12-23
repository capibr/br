<p align="center"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="72" alt="Capibr"></p>

# @capibr/placa

Validação, formatação e geração de placas de veículos, no padrão Mercosul e no padrão antigo, para
TypeScript e JavaScript. Funciona offline: confere o tamanho (7 caracteres) e o padrão, Mercosul
(três letras, um número, uma letra e dois números, como `BRA1A23`) ou antigo (três letras e quatro
números, como `ABC-1234`), e informa qual dos dois a placa usa. A mesma API existe em PHP
([`capibr/placa`](https://github.com/capibr/br/tree/main/packages/php/placa)), em Python
([`capibr-placa`](https://github.com/capibr/br/tree/main/packages/python/placa)) e em Java
([`capibr-placa`](https://github.com/capibr/br/tree/main/packages/java/placa)).

**Documentação completa: [capibr.github.io/bibliotecas/placa](https://capibr.github.io/bibliotecas/placa)**

## Instalação

```sh
npm install @capibr/placa
```

Node.js 22 ou mais recente. Pacote ESM com tipos incluídos; em CommonJS, `require('@capibr/placa')`
funciona a partir do Node.js 22.12. Sem dependências além de [`@capibr/core`](../core).

## Uso

```ts
import { format, generate, isValid, strip, validate } from '@capibr/placa';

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
import { Placa, ValidationException } from '@capibr/placa';

new Placa('BRA1A23').denyList(['bra-1a23']).validate().reason; // 'denied'
new Placa('BRA1AA3').allowList(['BRA1AA3']).isValid(); // true

try {
    new Placa('BRA1AA3').validateOrFail();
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
| `new Placa(value)`         | `Placa`            | Mesmo comportamento, com `allowList()`, `denyList()`, `validateOrFail()` e `raw()`       |

Motivos de rejeição, na ordem em que são verificados (as listas vêm antes do padrão):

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

[MIT](LICENSE)
