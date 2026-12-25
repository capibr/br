<p align="center"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="72" alt="Capibr"></p>

# @capibr/cnh

Validação e geração do número de registro da CNH (Carteira Nacional de Habilitação) para TypeScript
e JavaScript. Funciona offline: confere o tamanho (11 dígitos), as sequências reservadas
(`11111111111`) e os dois dígitos verificadores (módulo 11). A mesma API existe em PHP
([`capibr/cnh`](https://github.com/capibr/br/tree/main/packages/php/cnh)), em Python
([`capibr-cnh`](https://github.com/capibr/br/tree/main/packages/python/cnh)) e em Java
([`capibr-cnh`](https://github.com/capibr/br/tree/main/packages/java/cnh)).

**Documentação completa: [capibr.github.io/bibliotecas/cnh](https://capibr.github.io/bibliotecas/cnh)**

## Instalação

```sh
npm install @capibr/cnh
```

Node.js 22 ou mais recente. Pacote ESM com tipos incluídos; em CommonJS, `require('@capibr/cnh')`
funciona a partir do Node.js 22.12. Sem dependências além de
[`@capibr/core`](https://github.com/capibr/br/tree/main/packages/js/core).

## Uso

```ts
import { format, generate, isValid, strip, validate } from '@capibr/cnh';

isValid('22522791508'); // true
isValid('22522791509'); // false
strip('225.227.915-08'); // '22522791508'
format('225.227.915-08'); // '22522791508' (a CNH não tem máscara)
generate(); // um número de CNH válido

validate('22522791509');
// { valid: false, reason: 'bad_check_digit', normalized: '22522791509', meta: null }
```

Com a classe você tem listas de permissão e de bloqueio e a versão que lança exceção:

```ts
import { Cnh, ValidationException } from '@capibr/cnh';

new Cnh('22522791508').denyList(['225.227.915-08']).validate().reason; // 'denied'
new Cnh('11111111111').allowList(['11111111111']).isValid(); // true

try {
    new Cnh('11111111111').validateOrFail();
} catch (e) {
    if (e instanceof ValidationException) {
        e.reason; // 'known_invalid'
    }
}
```

As listas comparam só os dígitos: `'225.227.915-08'` e `'22522791508'` são o mesmo valor. A lista
de permissão vence tudo, inclusive o dígito verificador.

## API

| Função ou método  | Devolve            | O que faz                                                                          |
| ----------------- | ------------------ | ---------------------------------------------------------------------------------- |
| `isValid(value)`  | `boolean`          | `true` quando é um número de CNH válido, com ou sem separadores                    |
| `validate(value)` | `ValidationResult` | `{ valid, reason, normalized, meta }`; `meta` é sempre `null`                      |
| `format(value)`   | `string`           | A CNH não tem máscara: devolve só os dígitos                                       |
| `strip(value)`    | `string`           | Tira tudo o que não é dígito                                                       |
| `generate()`      | `string`           | Um número de CNH válido e aleatório, para dados de teste                           |
| `new Cnh(value)`  | `Cnh`              | Mesmo comportamento, com `allowList()`, `denyList()`, `validateOrFail()` e `raw()` |

Motivos de rejeição, na ordem em que são verificados (as listas vêm antes do cálculo):

| `reason`          | Quando                                                   |
| ----------------- | -------------------------------------------------------- |
| `invalid_format`  | A entrada não é string (`null`, número, objeto)          |
| `denied`          | O valor está na lista de bloqueio                        |
| `wrong_length`    | Não sobram 11 dígitos depois de tirar o resto            |
| `known_invalid`   | Os 11 dígitos são iguais (`00000000000` a `99999999999`) |
| `bad_check_digit` | Os dígitos verificadores não batem                       |

Os dígitos verificadores saem dos 9 primeiros dígitos. O primeiro é a soma com pesos de 9 a 1,
módulo 11; o segundo, a soma com pesos de 1 a 9, módulo 11. Quando o primeiro dá 10, ele vira 0 e
o segundo perde 2 (somando 11 se ficar negativo); um segundo dígito 10 vira 0.

`generate()` serve para dados de teste: os números passam na validação, mas são aleatórios
(sem fonte criptográfica) e podem coincidir com a CNH de uma pessoa real.

## Licença

[MIT](https://github.com/capibr/br/blob/main/packages/js/cnh/LICENSE)
