<p align="center">
  <a href="https://capibr.github.io/bibliotecas/cnpj"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="96" alt="Capi, a capivara da Capibr"></a>
</p>

<h1 align="center">@capibr/cnpj</h1>

<p align="center">
  <strong>Validação, formatação e geração de CNPJ, numérico e alfanumérico, para TypeScript e JavaScript.</strong><br>
  Offline, sem dependências de terceiros e com a mesma API em PHP, Python e Java.
</p>

<p align="center">
  <a href="https://www.npmjs.com/package/@capibr/cnpj"><img src="https://img.shields.io/npm/v/@capibr/cnpj?style=flat-square&color=1F9D55&label=npm" alt="Versão no npm"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/capibr/br/ci.yml?branch=main&style=flat-square&label=CI" alt="CI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/badge/cobertura-100%25-1F9D55?style=flat-square" alt="Cobertura 100%"></a>
  <a href="https://nodejs.org"><img src="https://img.shields.io/node/v/@capibr/cnpj?style=flat-square&color=15402A" alt="Node.js"></a>
  <a href="https://github.com/capibr/br/blob/main/packages/js/cnpj/LICENSE"><img src="https://img.shields.io/badge/licen%C3%A7a-MIT-0E2A1B?style=flat-square" alt="Licença MIT"></a>
</p>

<p align="center">
  <a href="https://capibr.github.io/bibliotecas/cnpj"><b>Documentação</b></a> ·
  <a href="https://capibr.github.io/ferramentas/#validador-de-cnpj">Testar no navegador</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/php/cnpj">PHP</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/python/cnpj">Python</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/java/cnpj">Java</a>
</p>

<br>

Aceita o formato numérico e o **CNPJ alfanumérico**, que a Receita Federal emite a partir de julho
de 2026. Confere o tamanho, os caracteres, as sequências reservadas (`00.000.000/0000-00`) e os dois
dígitos verificadores (módulo 11), e informa se é matriz e se é alfanumérico.

## Instalação

```sh
npm install @capibr/cnpj
```

Node.js 22 ou mais recente. Pacote ESM com tipos incluídos; em CommonJS, `require('@capibr/cnpj')`
funciona a partir do Node.js 22.12. Sem dependências além de
[`@capibr/core`](https://github.com/capibr/br/tree/main/packages/js/core).

## Uso

```ts
import { format, generate, isValid, strip, validate } from '@capibr/cnpj';

isValid('84.773.274/0001-03'); // true
isValid('12.ABC.345/01DE-35'); // true (alfanumérico)
isValid('84.773.274/0001-04'); // false
format('12abc34501de35'); // '12.ABC.345/01DE-35'
strip('12.abc.345/01de-35'); // '12ABC34501DE35'
generate(); // um CNPJ numérico válido, sem máscara
generate(true); // um CNPJ numérico válido, com máscara
generate(false, true); // um CNPJ alfanumérico válido, sem máscara

validate('84.773.274/0001-04');
// { valid: false, reason: 'bad_check_digit', normalized: '84773274000104', meta: null }

validate('12.ABC.345/01DE-35').meta;
// { ..., isHeadOffice: false, isAlphanumeric: true, ... }
```

Com a classe você tem listas de permissão e de bloqueio e a versão que lança exceção:

```ts
import { Cnpj, ValidationException } from '@capibr/cnpj';

new Cnpj('84.773.274/0001-03').denyList(['84773274000103']).validate().reason; // 'denied'
new Cnpj('11.111.111/1111-11').allowList(['11111111111111']).isValid(); // true

try {
    new Cnpj('11.111.111/1111-11').validateOrFail();
} catch (e) {
    if (e instanceof ValidationException) {
        e.reason; // 'known_invalid'
    }
}
```

As listas comparam o valor sem máscara e em maiúsculas: `'12.abc.345/01de-35'` e
`'12ABC34501DE35'` são o mesmo valor. A lista de permissão vence tudo, inclusive o dígito
verificador, e um valor aceito por ela não traz `meta`.

## API

| Função ou método                                    | Devolve            | O que faz                                                                                    |
| --------------------------------------------------- | ------------------ | -------------------------------------------------------------------------------------------- |
| `isValid(value)`                                    | `boolean`          | `true` quando é um CNPJ válido (numérico ou alfanumérico), com ou sem máscara                |
| `validate(value)`                                   | `ValidationResult` | `{ valid, reason, normalized, meta }`                                                        |
| `format(value)`                                     | `string`           | Aplica a máscara `00.000.000/0000-00`; o que não cabe na máscara volta só sem os separadores |
| `strip(value)`                                      | `string`           | Tira os separadores (espaços, `.`, `/` e `-`) e passa as letras para maiúsculas              |
| `generate(formatted = false, alphanumeric = false)` | `string`           | Um CNPJ válido e aleatório, para dados de teste                                              |
| `new Cnpj(value)`                                   | `Cnpj`             | Mesmo comportamento, com `allowList()`, `denyList()`, `validateOrFail()` e `raw()`           |

### Motivos de rejeição

Na ordem em que são verificados (as listas vêm antes do cálculo):

| `reason`          | Quando                                                                              |
| ----------------- | ----------------------------------------------------------------------------------- |
| `invalid_format`  | A entrada não é string (`null`, número, objeto)                                     |
| `denied`          | O valor está na lista de bloqueio                                                   |
| `wrong_length`    | Não sobram 14 caracteres depois de tirar os separadores                             |
| `invalid_format`  | Sobra um caractere fora de `0-9A-Z` no corpo ou uma letra nos dígitos verificadores |
| `known_invalid`   | Os 14 dígitos são iguais (`00.000.000/0000-00` a `99.999.999/9999-99`)              |
| `bad_check_digit` | Os dígitos verificadores não batem                                                  |

O tamanho é conferido antes dos caracteres: `'A@0000000000032'` (15 caracteres) é `wrong_length`, e
`'A@000000000032'` (14) é `invalid_format`. O tamanho conta bytes UTF-8, como o `strlen()` do PHP,
para que todas as linguagens deem o mesmo motivo quando a entrada tem acentos: `'é'` conta como 2.

`meta` traz dois campos:

| Campo            | O que diz                                                          |
| ---------------- | ------------------------------------------------------------------ |
| `isHeadOffice`   | `true` quando a ordem (posições 9 a 12) é `0001`, isto é, a matriz |
| `isAlphanumeric` | `true` quando o CNPJ tem alguma letra                              |

`generate()` serve para dados de teste: os números passam na validação, mas são aleatórios
(sem fonte criptográfica) e podem coincidir com o CNPJ de uma empresa real. Com
`alphanumeric = true`, o corpo tem pelo menos uma letra.

## O CNPJ alfanumérico

A partir de julho de 2026 a Receita Federal passa a emitir CNPJs com letras: as 12 primeiras
posições (raiz e ordem) aceitam `0-9` e `A-Z`, e as 2 últimas (os dígitos verificadores)
continuam sendo números. Os CNPJs numéricos já emitidos continuam valendo. O cálculo do dígito
verificador é o mesmo módulo 11 de sempre, com cada caractere valendo o seu código ASCII menos
48: `0` a `9` valem 0 a 9 e `A` a `Z` valem 17 a 42.

Letras minúsculas são aceitas e convertidas para maiúsculas (`strip()` e `normalized` já vêm
em maiúsculas).

## Licença

[MIT](https://github.com/capibr/br/blob/main/packages/js/cnpj/LICENSE) · Parte da
[Capibr](https://github.com/capibr), ferramentas abertas para o que só existe no Brasil.
