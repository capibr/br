<p align="center"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="72" alt="Capibr"></p>

# @capibr/cpf

Validação, formatação e geração de CPF (Cadastro de Pessoas Físicas) para TypeScript e JavaScript.
Funciona offline: confere o tamanho, as sequências reservadas (`111.111.111-11`) e os dois dígitos
verificadores (módulo 11), e informa a região fiscal pelo nono dígito. A mesma API existe em PHP
([`capibr/cpf`](https://github.com/capibr/br/tree/main/packages/php/cpf)), em Python
([`capibr-cpf`](https://github.com/capibr/br/tree/main/packages/python/cpf)) e em Java
([`capibr-cpf`](https://github.com/capibr/br/tree/main/packages/java/cpf)).

**Documentação completa: [capibr.github.io/bibliotecas/cpf](https://capibr.github.io/bibliotecas/cpf)**

## Instalação

```sh
npm install @capibr/cpf
```

Node.js 22 ou mais recente. Pacote ESM com tipos incluídos; em CommonJS, `require('@capibr/cpf')`
funciona a partir do Node.js 22.12. Sem dependências além de
[`@capibr/core`](https://github.com/capibr/br/tree/main/packages/js/core).

## Uso

```ts
import { format, generate, isValid, strip, validate } from '@capibr/cpf';

isValid('529.982.247-25'); // true
isValid('529.982.247-24'); // false
format('52998224725'); // '529.982.247-25'
strip('529.982.247-25'); // '52998224725'
generate(); // um CPF válido, sem máscara
generate(true); // um CPF válido, com máscara

validate('529.982.247-24');
// { valid: false, reason: 'bad_check_digit', normalized: '52998224724', meta: null }

validate('529.982.247-25').meta?.uf; // 'ES-RJ' (região fiscal)
```

Com a classe você tem listas de permissão e de bloqueio e a versão que lança exceção:

```ts
import { Cpf, ValidationException } from '@capibr/cpf';

new Cpf('529.982.247-25').denyList(['52998224725']).validate().reason; // 'denied'
new Cpf('111.111.111-11').allowList(['111.111.111-11']).isValid(); // true

try {
    new Cpf('111.111.111-11').validateOrFail();
} catch (e) {
    if (e instanceof ValidationException) {
        e.reason; // 'known_invalid'
    }
}
```

As listas comparam sem máscara: `'529.982.247-25'` e `'52998224725'` são o mesmo valor. A lista
de permissão vence tudo, inclusive o dígito verificador, e um valor aceito por ela não traz
`meta`.

## API

| Função ou método              | Devolve            | O que faz                                                                                |
| ----------------------------- | ------------------ | ---------------------------------------------------------------------------------------- |
| `isValid(value)`              | `boolean`          | `true` quando é um CPF válido, com ou sem máscara                                        |
| `validate(value)`             | `ValidationResult` | `{ valid, reason, normalized, meta }`                                                    |
| `format(value)`               | `string`           | Aplica a máscara `000.000.000-00`; o que não cabe na máscara volta só sem os separadores |
| `strip(value)`                | `string`           | Tira tudo o que não é dígito                                                             |
| `generate(formatted = false)` | `string`           | Um CPF válido e aleatório, para dados de teste                                           |
| `new Cpf(value)`              | `Cpf`              | Mesmo comportamento, com `allowList()`, `denyList()`, `validateOrFail()` e `raw()`       |

Motivos de rejeição, na ordem em que são verificados (as listas vêm antes do cálculo):

| `reason`          | Quando                                                         |
| ----------------- | -------------------------------------------------------------- |
| `invalid_format`  | A entrada não é string (`null`, número, objeto)                |
| `denied`          | O valor está na lista de bloqueio                              |
| `wrong_length`    | Não sobram 11 dígitos depois de tirar o resto                  |
| `known_invalid`   | Os 11 dígitos são iguais (`000.000.000-00` a `999.999.999-99`) |
| `bad_check_digit` | Os dígitos verificadores não batem                             |

`meta.uf` traz a região fiscal do nono dígito, que é um grupo de estados e não um estado só:

| 9º dígito | `meta.uf`           | 9º dígito | `meta.uf` |
| --------- | ------------------- | --------- | --------- |
| 0         | `RS`                | 5         | `BA-SE`   |
| 1         | `DF-GO-MS-MT-TO`    | 6         | `MG`      |
| 2         | `AC-AM-AP-PA-RO-RR` | 7         | `ES-RJ`   |
| 3         | `CE-MA-PI`          | 8         | `SP`      |
| 4         | `AL-PB-PE-RN`       | 9         | `PR-SC`   |

`generate()` serve para dados de teste: os números passam na validação, mas são aleatórios
(sem fonte criptográfica) e podem coincidir com o CPF de uma pessoa real.

## Licença

[MIT](https://github.com/capibr/br/blob/main/packages/js/cpf/LICENSE)
