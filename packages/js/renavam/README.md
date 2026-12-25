<p align="center"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="72" alt="Capibr"></p>

# @capibr/renavam

Validação e geração de RENAVAM (Registro Nacional de Veículos Automotores) para TypeScript e
JavaScript. Funciona offline: confere o tamanho (11 dígitos), as sequências reservadas
(`11111111111`) e os dígito verificador (módulo 11). A mesma API existe em PHP
([`capibr/renavam`](https://github.com/capibr/br/tree/main/packages/php/renavam)), em Python
([`capibr-renavam`](https://github.com/capibr/br/tree/main/packages/python/renavam)) e em Java
([`capibr-renavam`](https://github.com/capibr/br/tree/main/packages/java/renavam)).

**Documentação completa: [capibr.github.io/bibliotecas/renavam](https://capibr.github.io/bibliotecas/renavam)**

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

Motivos de rejeição, na ordem em que são verificados (as listas vêm antes do cálculo):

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

[MIT](https://github.com/capibr/br/blob/main/packages/js/renavam/LICENSE)
