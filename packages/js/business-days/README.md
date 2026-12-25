<p align="center"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="72" alt="Capibr"></p>

# @capibr/business-days

Dias úteis no Brasil para TypeScript e JavaScript: confere se um dia é útil, soma e subtrai dias
úteis e conta os dias úteis entre duas datas, com os feriados nacionais, os do estado e, se você
quiser, os pontos facultativos federais. A mesma API existe em PHP
([`capibr/business-days`](https://github.com/capibr/br/tree/main/packages/php/business-days)), em
Python
([`capibr-business-days`](https://github.com/capibr/br/tree/main/packages/python/business-days)) e
em Java
([`capibr-business-days`](https://github.com/capibr/br/tree/main/packages/java/business-days)).

**Documentação completa:
[capibr.github.io/bibliotecas/business-days](https://capibr.github.io/bibliotecas/business-days)**

## Instalação

```sh
npm install @capibr/business-days
```

Node.js 22 ou mais recente. Pacote ESM com tipos incluídos; em CommonJS,
`require('@capibr/business-days')` funciona a partir do Node.js 22.12. Sem dependências além de
[`@capibr/holidays`](https://github.com/capibr/br/tree/main/packages/js/holidays).

## Uso

```ts
import {
    addBusinessDays,
    businessDaysBetween,
    isBusinessDay,
    nextBusinessDay,
} from '@capibr/business-days';

isBusinessDay('2026-12-25'); // false (Natal)
isBusinessDay('2026-02-16'); // true: Carnaval é ponto facultativo
isBusinessDay('2026-02-16', { optional: true }); // false
isBusinessDay('2026-07-09', { uf: 'SP' }); // false

addBusinessDays('2026-12-24', 1); // '2026-12-28'
addBusinessDays('2026-12-31', 1); // '2027-01-04' (1º de janeiro é feriado)
addBusinessDays('2026-02-19', -1, { optional: true }); // '2026-02-18'
nextBusinessDay('2026-04-02'); // '2026-04-06' (Sexta-feira Santa no meio)

businessDaysBetween('2026-01-01', '2026-12-31'); // 252
businessDaysBetween('2026-01-01', '2026-12-31', { uf: 'SP' }); // 251
```

## API

| Função                                     | Devolve   | O que faz                                                        |
| ------------------------------------------ | --------- | ---------------------------------------------------------------- |
| `isBusinessDay(date, options)`             | `boolean` | `true` quando `date` é dia útil                                  |
| `addBusinessDays(date, amount, options)`   | `string`  | A data `amount` dias úteis depois de `date` (antes, se negativo) |
| `businessDaysBetween(start, end, options)` | `number`  | Os dias úteis de `start` até `end` (negativo se `end` vem antes) |
| `nextBusinessDay(date, options)`           | `string`  | O primeiro dia útil depois de `date`                             |

`date`, `start` e `end` são textos `yyyy-mm-dd` ou `Date` (lido pelo dia local). As datas
devolvidas são textos `yyyy-mm-dd`. `options` tem `uf` (a sigla do estado, pela regra de UF
abaixo) e `optional` (`true` fecha também os pontos facultativos; o padrão é
`false`). Data inválida, ano fora de 1950 a 9999 (inclusive ao somar) e UF desconhecida lançam
`RangeError`; `amount` que não é inteiro lança `TypeError`.

A UF segue a regra de todos os pacotes Capibr (a de `normalizeUf()` do `@capibr/core`, que este
pacote repete sem depender do core): das pontas saem só espaço, tabulação, quebra de linha, retorno
de carro, NUL e tabulação vertical (o que o `trim()` do PHP tira), só as letras ASCII mudam de caixa
e o resultado precisa ser uma das 27 UFs. Assim `' sp '` vale `'SP'`, mas `'S P'`, uma sigla com
espaço sem quebra (U+00A0) e `'ＳＰ'` (letras de largura total) não valem.

## Regras

- **Dia útil** é de segunda a sexta-feira, fora dos feriados nacionais e, com `uf`, dos feriados
  do estado. Com `optional`, os pontos facultativos federais (segunda e terça de Carnaval e Corpus
  Christi) também deixam de ser dias úteis. Os feriados vêm de `@capibr/holidays` (no PHP,
  `capibr/holidays`), com as mesmas regras, fontes e limites: anos de 1950 a 9999, sem feriados
  municipais.
- **Somar** `n` dias úteis anda dia a dia a partir de `date`, sem contar `date`, e para no `n`-ésimo
  dia útil; com `n` negativo, anda para trás. `n = 0` devolve `date` como veio, mesmo num sábado.
- **Contar** de `start` até `end` anda de `start` em direção a `end` e conta os dias úteis em que
  pisa, sem contar `start` e contando `end`; para trás, o resultado é negativo. Assim
  `businessDaysBetween(d, addBusinessDays(d, n))` é sempre `n`.
- Cada chamada calcula os feriados de um ano uma vez só, quando a caminhada entra nele, e usa a
  mesma lista nos outros dias do ano. Assim um intervalo longo continua rápido: somar um milhão de
  dias úteis (uns 4 mil anos) leva de décimos de segundo a poucos segundos, conforme a linguagem.
- As datas são datas de calendário (sem hora e sem fuso): as contas são feitas em UTC, então o fuso
  da máquina nunca muda o dia. A virada do ano e os anos bissextos seguem o calendário gregoriano.

Este pacote não decide prazos processuais nem bancários: cada tribunal e o Banco Central têm
calendários próprios, com recessos e feriados que não estão aqui.

## Fontes

- Os feriados e as fontes de cada um estão em
  [@capibr/holidays](https://github.com/capibr/br/tree/main/packages/js/holidays#fontes).
- Calendário federal de 2026 (Portaria MGI nº 11.460/2025), usado nos casos de teste de 2026:
  <https://agenciagov.ebc.com.br/noticias/202512/confira-o-calendario-oficial-de-feriados-nacionais-e-pontos-facultativos-em-2026>.

## Licença

[MIT](https://github.com/capibr/br/blob/main/packages/js/business-days/LICENSE)
