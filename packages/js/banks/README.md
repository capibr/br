<p align="center">
  <a href="https://capibr.github.io/bibliotecas/banks"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="96" alt="Capi, a capivara da Capibr"></a>
</p>

<h1 align="center">@capibr/banks</h1>

<p align="center">
  <strong>Os participantes do STR, com busca pelo código COMPE e pelo ISPB, para TypeScript e JavaScript.</strong><br>
  Offline, sem dependências de terceiros e com a mesma API em PHP, Python e Java.
</p>

<p align="center">
  <a href="https://www.npmjs.com/package/@capibr/banks"><img src="https://img.shields.io/npm/v/@capibr/banks?style=flat-square&color=1F9D55&label=npm" alt="Versão no npm"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/capibr/br/ci.yml?branch=main&style=flat-square&label=CI" alt="CI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/badge/cobertura-100%25-1F9D55?style=flat-square" alt="Cobertura 100%"></a>
  <a href="https://nodejs.org"><img src="https://img.shields.io/node/v/@capibr/banks?style=flat-square&color=15402A" alt="Node.js"></a>
  <a href="https://github.com/capibr/br/blob/main/packages/js/banks/LICENSE"><img src="https://img.shields.io/badge/licen%C3%A7a-MIT-0E2A1B?style=flat-square" alt="Licença MIT"></a>
</p>

<p align="center">
  <a href="https://capibr.github.io/bibliotecas/banks"><b>Documentação</b></a> ·
  <a href="https://capibr.github.io/ferramentas/#banks">Testar no navegador</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/php/banks">PHP</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/python/banks">Python</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/java/banks">Java</a>
</p>

<br>

A lista é a dos bancos e demais instituições participantes do STR (Sistema de Transferência de
Reservas), publicada pelo Banco Central, e a busca é pelo código de três dígitos (o código COMPE dos
boletos e das transferências) ou pelo ISPB. A lista vem embutida no pacote.

## Instalação

```sh
npm install @capibr/banks
```

Node.js 22 ou mais recente. Pacote ESM com tipos incluídos; em CommonJS, `require('@capibr/banks')`
funciona a partir do Node.js 22.12. Sem dependências.

## Uso

```ts
import { all, findByCode, findByIspb } from '@capibr/banks';

findByCode('001');
// {
//     ispb: '00000000',
//     shortName: 'BCO DO BRASIL S.A.',
//     code: '001',
//     compe: true,
//     mainAccess: 'RSFN',
//     fullName: 'Banco do Brasil S.A.',
//     startDate: '2002-04-22',
// }

findByCode(341)?.shortName; // 'ITAÚ UNIBANCO S.A.'
findByCode(' 1 ')?.ispb; // '00000000', espaços saem e zeros completam à esquerda
findByCode('999'); // null, nenhum participante tem esse código

findByIspb('60701190')?.code; // '341'
findByIspb(208)?.shortName; // 'BRB - BCO DE BRASILIA S.A.'
findByIspb('00038121')?.code; // null, o Selic não tem código de três dígitos

all().length; // 473
```

## API

| Função             | Devolve        | O que faz                                                 |
| ------------------ | -------------- | --------------------------------------------------------- |
| `findByCode(code)` | `Bank \| null` | O participante com o código de três dígitos, ou `null`    |
| `findByIspb(ispb)` | `Bank \| null` | O participante com o ISPB, ou `null`                      |
| `all()`            | `Bank[]`       | Os 473 participantes da lista, em ordem crescente de ISPB |

`code` pode ser número (`1`) ou texto de 1 a 3 dígitos ASCII; `ispb`, número ou texto de 1 a 8
dígitos ASCII. Nos dois, os espaços em branco ASCII (espaço, tabulação, quebra de linha, retorno
de carro, avanço de página e tabulação vertical) saem de qualquer posição e o valor é completado
com zeros à esquerda (`1` é `'001'`, `208` é `'00000208'`). Qualquer outro caractere (ponto,
hífen, sinal, espaço sem quebra, dígitos de largura total) faz a busca devolver `null`. Cada
chamada devolve cópias: mudar o resultado não muda a lista embutida.

Em `Bank`:

- `ispb`: o ISPB de 8 dígitos, o identificador do participante no Sistema de Pagamentos
  Brasileiro.
- `shortName` e `fullName`: o nome reduzido e o nome extenso, como a lista os traz (caixa,
  acentos e espaços repetidos incluídos).
- `code`: o código de três dígitos (`Número_Código`), ou `null` para os 10 participantes que não
  têm um: os sistemas do Banco Central (Selic e Bacen) e as câmaras e infraestruturas de mercado
  (CIP, CERC, CSD BR e as câmaras da B3), que a lista marca com `n/a` ou `0`. Esses só são
  achados por `findByIspb()`; `findByCode('0')` e `findByCode('000')` dão `null`.
- `compe`: `true` quando o participante está na Compe (`Participa_da_Compe` é `Sim`).
- `mainAccess`: o acesso principal ao STR, `'RSFN'` ou `'Internet'`.
- `startDate`: o início da operação, como `AAAA-MM-DD`.

## Fonte

Banco Central do Brasil, Lista de Participantes do STR (`ParticipantesSTR.csv`), em
[dadosabertos.bcb.gov.br/dataset/lista-de-participantes-do-str](https://dadosabertos.bcb.gov.br/dataset/lista-de-participantes-do-str).
A lista não traz número de versão nem ato; a data de referência é 24/12/2026, o dia em que o
arquivo foi baixado (a entrada mais recente começou a operar em 14/12/2026). São 473
participantes, 463 com código de três dígitos.

O Banco Central atualiza a lista quando entra ou sai um participante. Para atualizar, troque
`scripts/data/banks/ParticipantesSTR.csv` na raiz do repositório, rode
`node scripts/data/banks.mjs --date=AAAA-MM-DD`, que gera a tabela das quatro linguagens, e depois
`mvn spotless:apply -pl banks` em `packages/java`.

## Licença

[MIT](https://github.com/capibr/br/blob/main/packages/js/banks/LICENSE) · Parte da
[Capibr](https://github.com/capibr), ferramentas abertas para o que só existe no Brasil.
