<p align="center">
  <a href="https://capibr.github.io/bibliotecas/phone"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="96" alt="Capi, a capivara da Capibr"></a>
</p>

<h1 align="center">@capibr/phone</h1>

<p align="center">
  <strong>Validação, formatação e geração de telefones, pelas regras da Anatel, para TypeScript e JavaScript.</strong><br>
  Offline, sem dependências de terceiros e com a mesma API em PHP, Python e Java.
</p>

<p align="center">
  <a href="https://www.npmjs.com/package/@capibr/phone"><img src="https://img.shields.io/npm/v/@capibr/phone?style=flat-square&color=1F9D55&label=npm" alt="Versão no npm"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/capibr/br/ci.yml?branch=main&style=flat-square&label=CI" alt="CI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/badge/cobertura-100%25-1F9D55?style=flat-square" alt="Cobertura 100%"></a>
  <a href="https://nodejs.org"><img src="https://img.shields.io/node/v/@capibr/phone?style=flat-square&color=15402A" alt="Node.js"></a>
  <a href="https://github.com/capibr/br/blob/main/packages/js/phone/LICENSE"><img src="https://img.shields.io/badge/licen%C3%A7a-MIT-0E2A1B?style=flat-square" alt="Licença MIT"></a>
</p>

<p align="center">
  <a href="https://capibr.github.io/bibliotecas/phone"><b>Documentação</b></a> ·
  <a href="https://capibr.github.io/ferramentas/#phone">Testar no navegador</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/php/phone">PHP</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/python/phone">Python</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/java/phone">Java</a>
</p>

<br>

Cobre fixo, celular, satélite, os números não geográficos (0300, 0303, 0500, 0800 e 0900) e os
códigos de serviços de utilidade pública e de emergência (190, 192, 193 e outros), pelo plano de
numeração da Anatel.

## Instalação

```sh
npm install @capibr/phone
```

Node.js 22 ou mais recente. Pacote ESM com tipos incluídos; em CommonJS,
`require('@capibr/phone')` funciona a partir do Node.js 22.12. Depende de
[`@capibr/core`](https://github.com/capibr/br/tree/main/packages/js/core) e de
[`@capibr/ddd`](https://github.com/capibr/br/tree/main/packages/js/ddd), que traz a tabela de
códigos DDD.

## Uso

```ts
import { format, formatE164, generate, info, isValid, strip, validate } from '@capibr/phone';

isValid('(11) 98765-4321'); // true
isValid('+55 11 98765-4321'); // true
isValid('0 21 11 98765-4321'); // true, com o código da prestadora (CSP)
isValid('(11) 18765-4321'); // false

strip('+55 (11) 98765-4321'); // '11987654321'
format('11987654321'); // '(11) 98765-4321'
format('1123456789'); // '(11) 2345-6789'
format('08001234567'); // '0800 123 4567'
formatE164('(11) 98765-4321'); // '+5511987654321'

info('(61) 3333-4444'); // { type: 'landline', ddd: '61', uf: 'DF' }
info('0800 123 4567'); // { type: 'toll_free', ddd: null, uf: null }
info('190'); // { type: 'emergency', ddd: null, uf: null }

validate('(20) 98765-4321');
// { valid: false, reason: 'unknown_uf', normalized: '20987654321', meta: null }

generate(); // um celular válido, de DDD sorteado
generate('landline', '11'); // um fixo do DDD 11
generate('toll_free', null, true); // um 0800, com máscara
```

Com a classe você tem listas de permissão e de bloqueio e a versão que lança exceção:

```ts
import { Phone, ValidationException } from '@capibr/phone';

new Phone('+55 11 98765-4321').denyList(['11987654321']).validate().reason; // 'denied'

try {
    new Phone('(20) 98765-4321').validateOrFail();
} catch (e) {
    if (e instanceof ValidationException) {
        e.reason; // 'unknown_uf'
    }
}
```

As listas comparam na forma nacional, sem separadores, sem `+55` e sem o `0` do prefixo.

## API

| Função ou método                                           | Devolve             | O que faz                                                                                           |
| ---------------------------------------------------------- | ------------------- | --------------------------------------------------------------------------------------------------- |
| `isValid(value)`                                           | `boolean`           | `true` quando é um número válido                                                                    |
| `validate(value)`                                          | `ValidationResult`  | `{ valid, reason, normalized, meta }`; `meta` traz `type` e `uf`                                    |
| `info(value)`                                              | `PhoneInfo \| null` | `{ type, ddd, uf }` de um número válido                                                             |
| `format(value)`                                            | `string`            | Forma nacional; o que não cabe na máscara volta sem separadores                                     |
| `formatE164(value)`                                        | `string`            | `+55` e o número, para os que têm DDD; os outros voltam sem separadores                             |
| `strip(value)`                                             | `string`            | Forma nacional sem separadores                                                                      |
| `generate(type = 'mobile', ddd = null, formatted = false)` | `string`            | Um número válido do tipo pedido, para dados de teste                                                |
| `new Phone(value)`                                         | `Phone`             | Mesmo comportamento, com `allowList()`, `denyList()`, `validateOrFail()`, `info()` e `formatE164()` |

`generate()` lança `ValidationException` (motivo `unknown_uf`) para um DDD que não está em
vigor e `RangeError` para um tipo desconhecido. O DDD é ignorado nos tipos sem DDD. Os números
gerados são aleatórios e podem coincidir com o de uma pessoa real.

## O que é aceito

A entrada pode ter espaços, pontos, hífens e parênteses, o código do país (`+55`, ou `55` na
frente de 10 ou 11 dígitos), o prefixo nacional `0` e o código de seleção de prestadora (`0`
mais dois dígitos de 1 a 9 na frente de 10 ou 11 dígitos). Qualquer outro caractere torna o
número `invalid_format`.

| `type`           | Formato (depois de tirar o resto)                                             |
| ---------------- | ----------------------------------------------------------------------------- |
| `landline`       | DDD + 8 dígitos, o primeiro de 2 a 6                                          |
| `mobile`         | DDD + 9 dígitos, o primeiro 7, 8 ou 9                                         |
| `satellite`      | DDD + 9 dígitos começando com 700 (Serviço Móvel Global por Satélite)         |
| `shared_cost`    | 0300 ou 0303 + 7 dígitos                                                      |
| `donation`       | 0500 + 7 dígitos                                                              |
| `toll_free`      | 0800 + 7 dígitos                                                              |
| `premium_rate`   | 0900 + 7 dígitos                                                              |
| `emergency`      | um código da lista de emergência da Anatel (190, 192, 193, 112, 911 e outros) |
| `public_utility` | um código da lista de utilidade pública da Anatel (156, 102, 1331 e outros)   |

Os intervalos de fixo (2 a 6) e de celular (7 a 9) são os que o regulamento destina; hoje os
celulares começam com 9 e os fixos com 2 a 5, e é isso que `generate()` produz.

### Motivos de rejeição

Na ordem em que são verificados (as listas vêm antes):

| `reason`         | Quando                                                                                                                             |
| ---------------- | ---------------------------------------------------------------------------------------------------------------------------------- |
| `invalid_format` | Sobra um caractere que não é dígito, o primeiro dígito do número não cabe no tipo, ou um código de 3 a 5 dígitos não está na lista |
| `wrong_length`   | O número não tem tamanho de nenhum tipo                                                                                            |
| `unknown_uf`     | O DDD não é um Código Nacional em vigor (20, 52 e outros)                                                                          |

## Fontes

- Anatel, [Resolução nº 749, de 15 de março de 2022](https://informacoes.anatel.gov.br/legislacao/resolucoes/2022/1641-resolucao-749)
  (Regulamento de Numeração dos Serviços de Telecomunicações): art. 10 (prefixo nacional `0`,
  internacional `00`, CSP de dois dígitos), art. 11 (8 dígitos, de 2 a 6: fixo e SCM), art. 12
  (9 dígitos, 7, 8 ou 9: SMP; 700: SMGS), arts. 13 e 14 (códigos de utilidade pública `1XX`,
  designados pela Anatel, com dígitos de extensão), art. 16 (CSP com dígitos de 1 a 9) e
  art. 18 (códigos não geográficos 300, 303, 500, 800 e 900, com 10 dígitos).
- Anatel, [Serviços de Utilidade Pública e de Emergência](https://www.gov.br/anatel/pt-br/regulado/numeracao/codigos-nacionais/servicos-de-utilidade-publica-e-de-emergencia)
  (página atualizada em 22/06/2023): a lista de códigos de emergência e de utilidade pública,
  com as extensões dos códigos 103, 105 e 106. A lista está em
  `scripts/public-utility-codes.json` e `scripts/generate.mjs` gera `src/short-codes.ts`.
- Os DDDs vêm de [`@capibr/ddd`](https://github.com/capibr/br/tree/main/packages/js/ddd), que cita
  as próprias fontes.

## Licença

[MIT](https://github.com/capibr/br/blob/main/packages/js/phone/LICENSE) · Parte da
[Capibr](https://github.com/capibr), ferramentas abertas para o que só existe no Brasil.
