<p align="center">
  <a href="https://capibr.github.io/bibliotecas/boleto"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="96" alt="Capi, a capivara da Capibr"></a>
</p>

<h1 align="center">@capibr/boleto</h1>

<p align="center">
  <strong>Validação, conversão, leitura e geração de boletos para TypeScript e JavaScript.</strong><br>
  Offline, sem dependências de terceiros e com a mesma API em PHP, Python e Java.
</p>

<p align="center">
  <a href="https://www.npmjs.com/package/@capibr/boleto"><img src="https://img.shields.io/npm/v/@capibr/boleto?style=flat-square&color=1F9D55&label=npm" alt="Versão no npm"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/capibr/br/ci.yml?branch=main&style=flat-square&label=CI" alt="CI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/badge/cobertura-100%25-1F9D55?style=flat-square" alt="Cobertura 100%"></a>
  <a href="https://nodejs.org"><img src="https://img.shields.io/node/v/@capibr/boleto?style=flat-square&color=15402A" alt="Node.js"></a>
  <a href="https://github.com/capibr/br/blob/main/packages/js/boleto/LICENSE"><img src="https://img.shields.io/badge/licen%C3%A7a-MIT-0E2A1B?style=flat-square" alt="Licença MIT"></a>
</p>

<p align="center">
  <a href="https://capibr.github.io/bibliotecas/boleto"><b>Documentação</b></a> ·
  <a href="https://capibr.github.io/ferramentas/#boleto">Testar no navegador</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/php/boleto">PHP</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/python/boleto">Python</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/java/boleto">Java</a>
</p>

<br>

Cobre o **boleto bancário** (cobrança, código de barras de 44 dígitos e linha digitável de 47) e o
**boleto de arrecadação** (contas de consumo, tributos e convênios, código de barras de 44 dígitos
começando com 8 e linha digitável de 48). Confere o tamanho, os dígitos verificadores de cada campo
e o dígito verificador geral, converte a linha digitável em código de barras e vice-versa e informa
banco, vencimento, valor e segmento.

## Instalação

```sh
npm install @capibr/boleto
```

Node.js 22 ou mais recente. Pacote ESM com tipos incluídos; em CommonJS,
`require('@capibr/boleto')` funciona a partir do Node.js 22.12. Sem dependências além de
[`@capibr/core`](https://github.com/capibr/br/tree/main/packages/js/core).

## Uso

```ts
import {
    format,
    generate,
    isValid,
    parse,
    strip,
    toBarcode,
    toDigitableLine,
    validate,
} from '@capibr/boleto';

isValid('03399.02827 03356.661243 57800.201014 8 20460000027371'); // true
isValid('03398204600000273719028203356661245780020101'); // true (código de barras)
isValid('03399.02828 03356.661243 57800.201014 8 20460000027371'); // false
format('03399028270335666124357800201014820460000027371');
// '03399.02827 03356.661243 57800.201014 8 20460000027371'
strip('03399.02827 03356.661243 57800.201014 8 20460000027371');
// '03399028270335666124357800201014820460000027371'
toBarcode('03399.02827 03356.661243 57800.201014 8 20460000027371');
// '03398204600000273719028203356661245780020101'
toDigitableLine('03398204600000273719028203356661245780020101');
// '03399028270335666124357800201014820460000027371'
generate(); // uma linha digitável de boleto bancário válida, sem máscara
generate('collection', true); // uma linha digitável de arrecadação válida, com máscara

validate('03399.02828 03356.661243 57800.201014 8 20460000027371');
// { valid: false, reason: 'bad_check_digit', normalized: '0339902828...', meta: null }

parse('03399.02827 03356.661243 57800.201014 8 20460000027371');
// {
//   type: 'bank', barcode: '0339820460...', digitableLine: '0339902827...',
//   bankCode: '033', currencyCode: '9', dueFactor: 2046, dueDate: '2028-01-04',
//   amountInCents: 27371, segment: null, segmentName: null, valueIdentifier: null,
//   freeField: '9028203356661245780020101'
// }
```

Com a classe você tem listas de permissão e de bloqueio e a versão que lança exceção:

```ts
import { Boleto, ValidationException } from '@capibr/boleto';

const line = '03399.02827 03356.661243 57800.201014 8 20460000027371';
new Boleto(line).denyList([line]).validate().reason; // 'denied'
new Boleto('123').allowList(['123']).isValid(); // true

try {
    new Boleto('123').validateOrFail();
} catch (e) {
    if (e instanceof ValidationException) {
        e.reason; // 'wrong_length'
    }
}
```

As listas comparam só os dígitos. A lista de permissão vence tudo, inclusive os dígitos
verificadores, e um valor aceito por ela não traz `meta`. `parse()`, `toBarcode()` e
`toDigitableLine()` leem o número em si e não consultam as listas.

## API

| Função ou método                             | Devolve              | O que faz                                                                               |
| -------------------------------------------- | -------------------- | --------------------------------------------------------------------------------------- |
| `isValid(value)`                             | `boolean`            | `true` quando é um boleto válido (código de barras ou linha digitável)                  |
| `validate(value)`                            | `ValidationResult`   | `{ valid, reason, normalized, meta }`                                                   |
| `format(value)`                              | `string`             | Aplica a máscara da linha digitável (47 ou 48 dígitos); o resto volta só com os dígitos |
| `strip(value)`                               | `string`             | Tira tudo o que não é dígito                                                            |
| `parse(value)`                               | `BoletoInfo \| null` | Os dados do boleto, ou `null` quando ele não é válido                                   |
| `toBarcode(value)`                           | `string \| null`     | O código de barras de 44 dígitos                                                        |
| `toDigitableLine(value)`                     | `string \| null`     | A linha digitável, só os dígitos                                                        |
| `generate(type = 'bank', formatted = false)` | `string`             | Uma linha digitável válida e aleatória, para dados de teste                             |
| `new Boleto(value)`                          | `Boleto`             | Mesmo comportamento, com `allowList()`, `denyList()`, `validateOrFail()` e `raw()`      |

As máscaras são `00000.00000 00000.000000 00000.000000 0 00000000000000` (bancário) e
`00000000000-0 00000000000-0 00000000000-0 00000000000-0` (arrecadação). O código de barras não
tem máscara.

### Motivos de rejeição

Na ordem em que são verificados (as listas vêm antes do cálculo):

| `reason`          | Quando                                                                                                                                                      |
| ----------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `invalid_format`  | A entrada não é string (`null`, número, objeto)                                                                                                             |
| `denied`          | O valor está na lista de bloqueio                                                                                                                           |
| `wrong_length`    | Não sobram 44, 47 ou 48 dígitos                                                                                                                             |
| `invalid_format`  | Arrecadação com segmento `0` ou `8`, identificação do valor fora de `6` a `9`, linha de 48 dígitos que não começa com `8` ou linha de 47 que começa com `8` |
| `invalid_format`  | Bancário com código da moeda (posição 4) diferente de `9` (real) e `0` (outra moeda)                                                                        |
| `bad_check_digit` | Um dígito verificador de campo ou o dígito verificador geral não bate                                                                                       |

`meta.type` traz `bank` ou `collection`. `parse()` devolve:

| Campo             | Bancário                                  | Arrecadação                                                  |
| ----------------- | ----------------------------------------- | ------------------------------------------------------------ |
| `type`            | `'bank'`                                  | `'collection'`                                               |
| `barcode`         | o código de barras de 44 dígitos          | o código de barras de 44 dígitos                             |
| `digitableLine`   | a linha de 47 dígitos                     | a linha de 48 dígitos                                        |
| `bankCode`        | o código do banco (posições 1 a 3)        | `null`                                                       |
| `currencyCode`    | o código da moeda (posição 4)             | `null`                                                       |
| `dueFactor`       | o fator de vencimento (posições 6 a 9)    | `null`                                                       |
| `dueDate`         | o vencimento `AAAA-MM-DD`, ou `null`      | `null`                                                       |
| `amountInCents`   | o valor em centavos (posições 10 a 19)    | o valor em centavos (identificação `6` ou `8`), senão `null` |
| `segment`         | `null`                                    | o segmento (posição 2)                                       |
| `segmentName`     | `null`                                    | o nome do segmento                                           |
| `valueIdentifier` | `null`                                    | a identificação do valor (posição 3)                         |
| `freeField`       | o campo livre do banco (posições 20 a 44) | `null`                                                       |

`generate()` serve para dados de teste: os boletos passam na validação, mas os números são
aleatórios (sem fonte criptográfica) e não correspondem a cobrança nenhuma.

## Boleto bancário

O código de barras tem 44 dígitos: banco (3), moeda (1: `9` é o real e `0`, outra moeda, os dois
únicos códigos que a FEBRABAN define; qualquer outro dá `invalid_format`), dígito verificador geral
(1), fator de vencimento (4), valor em centavos (10) e campo livre do banco (25). A linha digitável
tem 47 dígitos em cinco campos: os três primeiros levam o banco, a moeda e o campo livre, cada um
com o seu dígito verificador (módulo 10); o quarto é o dígito verificador geral (módulo 11, pesos de
2 a 9, e `1` quando o resultado é 0, 10 ou 11); o quinto é o fator de vencimento e o valor.

O **fator de vencimento** conta os dias desde 07/10/1997 e chegou a 9999 em 21/02/2025. A partir
de 22/02/2025 ele voltou a 1000 e segue somando um por dia. `parse()` lê o fator nesse ciclo novo:
`1000` é 22/02/2025 e `9999` é 13/10/2049. Um fator abaixo de 1000 (`0000` é um boleto sem
vencimento) dá `dueDate: null`. Um boleto antigo, vencido antes de 22/02/2025, tem o mesmo fator
de uma data do ciclo novo; o fator vem em `dueFactor` para quem precisar fazer outra conta.

## Boleto de arrecadação

O código de barras tem 44 dígitos e começa com `8` (identificação do produto). Depois vêm o
segmento, a identificação do valor, o dígito verificador geral, o valor (11) e os dados da
empresa ou do órgão. A linha digitável tem 48 dígitos em quatro blocos de 11 dígitos, cada um
seguido do seu dígito verificador. A identificação do valor escolhe o módulo de todos os dígitos
verificadores:

| Valor | O que é                                                | Módulo |
| ----- | ------------------------------------------------------ | ------ |
| `6`   | valor a cobrar em reais                                | 10     |
| `7`   | quantidade de moeda ou valor a reajustar por um índice | 10     |
| `8`   | valor a cobrar em reais                                | 11     |
| `9`   | quantidade de moeda ou valor a reajustar por um índice | 11     |

No módulo 11 da arrecadação, resto 0 ou 1 dá dígito `0` e resto 10 dá `1`. Os segmentos são os da
FEBRABAN: `1` Prefeituras, `2` Saneamento, `3` Energia Elétrica e Gás, `4` Telecomunicações, `5`
Órgãos Governamentais, `6` Carnes e Assemelhados ou demais, `7` Multas de trânsito e `9` Uso
exclusivo do banco. Os segmentos `0` e `8` não existem e são rejeitados. `amountInCents` só vem
preenchido quando a identificação do valor é `6` ou `8`.

Um valor que começa com `8` é sempre lido como arrecadação: é assim que a FEBRABAN separa os dois
tipos. Por isso uma linha digitável de 47 dígitos começando com `8` é rejeitada.

## Fontes

- Banco Central do Brasil, [Carta-Circular nº 2.926, de 24/07/2000](https://www.bcb.gov.br/pre/normativos/c_circ/2000/pdf/c_circ_2926_v1_O.pdf):
  as 44 posições do código de barras do bloqueto, os cinco campos da linha digitável e o dígito
  verificador geral (módulo 11, de 2 a 9, `1` para 0, 10 ou 11).
- FEBRABAN, [Layout Padrão de Arrecadação/Recebimento com Utilização do Código de Barras, versão 8](https://cmsarquivos.febraban.org.br/Arquivos/documentos/PDF/Layout%20-%20C%C3%B3digo%20de%20Barras%20-%20Vers%C3%A3o%208%20-%2011_05_2026.pdf)
  (vigência em 01/06/2026): estrutura da arrecadação, segmentos, identificação do valor, módulos
  10 e 11 e os exemplos de cálculo (`01230067896` dá `3` no módulo 10 e `0` no módulo 11).
- Banco Santander, [Cash Management, Código de Barras, Cobrança, versão 36](https://cms.santander.com.br/sites/WPS/documentos/arq-cobranca-barras-port-jul22/25-05-06_134319_codigo-de+barras-santander-abril-2025-v36-ptbr.pdf)
  (abril de 2025): fator de vencimento desde 07/10/1997 e o reinício em 1000 a partir de
  22/02/2025, módulos 10 e 11 e o exemplo `033990282.7 0335666124.3 5780020101.4 8 20460000027371`.
- Banco Bradesco, [Manual de Procedimentos Operacionais, Cobrança, nº 4008.524.0121, versão 17](https://assets.bradesco/content/dam/portal-bradesco/assets/pessoajuridica/pdf/4008-524-0121-layout-cobranca-versao-portugues.pdf):
  a máscara da linha digitável (ponto e espaço entre os campos), o fator 9999 em 21/02/2025 e o
  exemplo `23790.03102 40031.772003 28009.527905 7 10010000000000`.

## Licença

[MIT](https://github.com/capibr/br/blob/main/packages/js/boleto/LICENSE) · Parte da
[Capibr](https://github.com/capibr), ferramentas abertas para o que só existe no Brasil.
