<p align="center">
  <a href="https://capibr.github.io/bibliotecas/core"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="96" alt="Capi, a capivara da Capibr"></a>
</p>

<h1 align="center">@capibr/core</h1>

<p align="center">
  <strong>Base compartilhada dos pacotes Capibr para TypeScript e JavaScript.</strong><br>
  Offline, sem dependências de terceiros e com a mesma base em PHP, Python e Java.
</p>

<p align="center">
  <a href="https://www.npmjs.com/package/@capibr/core"><img src="https://img.shields.io/npm/v/@capibr/core?style=flat-square&color=1F9D55&label=npm" alt="Versão no npm"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/capibr/br/ci.yml?branch=main&style=flat-square&label=CI" alt="CI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/badge/cobertura-100%25-1F9D55?style=flat-square" alt="Cobertura 100%"></a>
  <a href="https://nodejs.org"><img src="https://img.shields.io/node/v/@capibr/core?style=flat-square&color=15402A" alt="Node.js"></a>
  <a href="https://github.com/capibr/br/blob/main/packages/js/core/LICENSE"><img src="https://img.shields.io/badge/licen%C3%A7a-MIT-0E2A1B?style=flat-square" alt="Licença MIT"></a>
</p>

<p align="center">
  <a href="https://capibr.github.io/bibliotecas/core"><b>Documentação</b></a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/php/core">PHP</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/python/core">Python</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/java/core">Java</a>
</p>

<br>

Você só precisa dela diretamente para escrever um validador novo; os pacotes de documento (como
[`@capibr/cpf`](https://github.com/capibr/br/tree/main/packages/js/cpf)) já a instalam como
dependência.

## Instalação

```sh
npm install @capibr/core
```

Node.js 22 ou mais recente. Pacote ESM com tipos incluídos e sem dependências; em CommonJS,
`require('@capibr/core')` funciona a partir do Node.js 22.12.

## Uso

Um validador estende `AbstractValidatableDocument` e implementa `doValidate()`, que devolve
`null` quando o valor é válido ou o `ReasonCode` que se aplica:

```ts
import { AbstractValidatableDocument, ReasonCode } from '@capibr/core';

class LicensePlate extends AbstractValidatableDocument {
    protected documentName(): string {
        return 'license-plate';
    }

    protected doValidate(): ReasonCode | null {
        return this.strip().length === 7 ? null : ReasonCode.WrongLength;
    }
}

new LicensePlate('ABC-1234').validate();
// { valid: false, reason: 'wrong_length', normalized: '1234', meta: null }
```

A classe base cuida das listas de permissão e de bloqueio, de `isValid()`, de
`validateOrFail()` e da montagem do resultado. Uma entrada que não é string (`null`, número,
objeto) nunca lança erro: o resultado é `invalid_format`.

## API

| Exportação                       | Tipo          | O que é                                                                                                                          |
| -------------------------------- | ------------- | -------------------------------------------------------------------------------------------------------------------------------- |
| `AbstractValidatableDocument`    | classe        | Base dos validadores: `validate()`, `isValid()`, `validateOrFail()`, `allowList()`, `denyList()`, `raw()`, `strip()`, `format()` |
| `ValidatableDocument`            | tipo          | O contrato que a classe base implementa                                                                                          |
| `ReasonCode`                     | objeto e tipo | Os códigos de motivo: `invalid_format`, `wrong_length`, `bad_check_digit`, `unknown_uf`, `known_invalid`, `denied`               |
| `ValidationResult`               | tipo          | `{ valid, reason, normalized, meta }`                                                                                            |
| `DocumentMeta`, `documentMeta()` | tipo e função | Os metadados (`uf`, `type`, `brand`, `keyType`, `isHeadOffice`, `isAlphanumeric`, `pattern`), sempre com todos os campos         |
| `ValidationException`            | classe        | Lançada por `validateOrFail()`, com `document`, `reason` e `normalized`                                                          |
| `randomInt()`, `randomDigits()`  | funções       | Aleatórios para os geradores de documentos de teste (sem fonte criptográfica)                                                    |
| `normalizeUf()`, `UFS`           | função, lista | A regra de UF de todos os pacotes (abaixo) e as 27 siglas em ordem alfabética                                                    |

O que uma subclasse pode sobrescrever: `doValidate()` e `documentName()` (obrigatórios),
`extractMeta()`, `sanitize()` (por padrão tira tudo o que não é dígito) e `mask()` (por padrão
não aplica máscara).

`normalizeUf(value)` lê a sigla de um estado como todo pacote que recebe uma UF (`ie`, `holidays`,
`business-days`, `ddd`, `rg`, `ibge`, `fake-data`): tira das pontas só espaço, tabulação, quebra de
linha, retorno de carro, NUL e tabulação vertical (o que o `trim()` do PHP tira), põe em maiúscula
só as letras ASCII e exige uma das 27 UFs; devolve a sigla, ou `null` quando o valor não indica
estado. Assim `' sp '` vale `'SP'`, mas `'S P'`, uma sigla com espaço sem quebra (U+00A0) e `'ＳＰ'`
(letras de largura total) não valem. `holidays` não depende do core e repete a mesma regra.

## Licença

[MIT](https://github.com/capibr/br/blob/main/packages/js/core/LICENSE) · Parte da
[Capibr](https://github.com/capibr), ferramentas abertas para o que só existe no Brasil.
