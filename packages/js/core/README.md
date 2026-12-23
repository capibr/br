# @capibr/core

Base compartilhada dos pacotes Capibr para JavaScript e TypeScript. Você só precisa dela
diretamente se for escrever um validador novo; os pacotes de documento (como
[`@capibr/cpf`](../cpf)) já a instalam como dependência.

O que tem aqui:

- `ReasonCode`: os códigos estáveis de motivo (`invalid_format`, `wrong_length`,
  `bad_check_digit`, `unknown_uf`, `known_invalid`, `denied`).
- `ValidationResult` e `DocumentMeta` (com o helper `documentMeta()`).
- `ValidatableDocument` (contrato) e `AbstractValidatableDocument` (classe base com
  `validate()`, `isValid()`, `validateOrFail()`, `allowList()`, `denyList()`, `raw()`,
  `strip()` e `format()`).
- `ValidationException`, lançada por `validateOrFail()`.
- `randomInt()` e `randomDigits()`, usados pelos geradores de documentos de teste.

## Instalação

```sh
npm install @capibr/core
```

Node.js 22 ou mais recente. Pacote só ESM, sem dependências.

## Uso

```ts
import { AbstractValidatableDocument, ReasonCode } from '@capibr/core';

class Placa extends AbstractValidatableDocument {
    protected documentName(): string {
        return 'placa';
    }

    protected doValidate(): ReasonCode | null {
        return this.strip().length === 7 ? null : ReasonCode.WrongLength;
    }
}

new Placa('ABC-1234').validate();
// { valid: false, reason: 'wrong_length', normalized: '1234', meta: null }
```

Uma entrada que não é string (`null`, número, objeto) nunca lança erro: o resultado é
`invalid_format`.

## Licença

MIT
