# @capibr/cpf

Validação, formatação e geração de CPF (Cadastro de Pessoas Físicas) para JavaScript e
TypeScript. Funciona offline: confere o tamanho, as sequências reservadas (`111.111.111-11`) e
os dois dígitos verificadores (módulo 11), e informa a região fiscal pelo nono dígito.

## Instalação

```sh
npm install @capibr/cpf
```

Node.js 22 ou mais recente. Pacote só ESM.

## Uso

```ts
import { format, generate, isValid, strip, validate } from '@capibr/cpf';

isValid('529.982.247-25'); // true
format('52998224725'); // '529.982.247-25'
strip('529.982.247-25'); // '52998224725'
generate(); // um CPF válido, sem máscara
generate(true); // um CPF válido, com máscara

validate('529.982.247-24');
// { valid: false, reason: 'bad_check_digit', normalized: '52998224724', meta: null }

validate('529.982.247-25').meta?.uf; // 'ES-RJ' (região fiscal)
```

Com a classe você tem listas de permissão e bloqueio e a versão que lança exceção:

```ts
import { Cpf, ValidationException } from '@capibr/cpf';

new Cpf('529.982.247-25').denyList(['52998224725']).validate().reason; // 'denied'

try {
    new Cpf('111.111.111-11').validateOrFail();
} catch (e) {
    if (e instanceof ValidationException) {
        e.reason; // 'known_invalid'
    }
}
```

Os motivos possíveis são `wrong_length`, `known_invalid`, `bad_check_digit`, `denied` e, para
entradas que não são string, `invalid_format`.

`generate()` serve para dados de teste: os números passam na validação, mas são aleatórios e
podem coincidir com o CPF de uma pessoa real.

## Licença

MIT
