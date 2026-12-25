<p align="center">
  <a href="https://capibr.github.io/bibliotecas/business-days"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="96" alt="Capi, a capivara da Capibr"></a>
</p>

<h1 align="center">capibr/business-days</h1>

<p align="center">
  <strong>Dias úteis no Brasil, com os feriados nacionais e estaduais, para PHP.</strong><br>
  Offline, sem dependências de terceiros e com a mesma API em TypeScript, Python e Java.
</p>

<p align="center">
  <a href="https://packagist.org/packages/capibr/business-days"><img src="https://img.shields.io/packagist/v/capibr/business-days?style=flat-square&color=1F9D55&label=packagist" alt="Versão no Packagist"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/capibr/br/ci.yml?branch=main&style=flat-square&label=CI" alt="CI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/badge/cobertura-100%25-1F9D55?style=flat-square" alt="Cobertura 100%"></a>
  <a href="https://www.php.net"><img src="https://img.shields.io/packagist/dependency-v/capibr/business-days/php?style=flat-square&color=15402A&label=php" alt="PHP"></a>
  <a href="https://github.com/capibr/br/blob/main/packages/php/business-days/LICENSE"><img src="https://img.shields.io/badge/licen%C3%A7a-MIT-0E2A1B?style=flat-square" alt="Licença MIT"></a>
</p>

<p align="center">
  <a href="https://capibr.github.io/bibliotecas/business-days"><b>Documentação</b></a> ·
  <a href="https://capibr.github.io/ferramentas/#business-days">Testar no navegador</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/js/business-days">TypeScript</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/python/business-days">Python</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/java/business-days">Java</a>
</p>

<br>

Confere se um dia é útil, soma e subtrai dias úteis e conta os dias úteis entre duas datas, com os
feriados nacionais, os do estado e, se você quiser, os pontos facultativos federais.

## Instalação

```sh
composer require capibr/business-days
```

PHP 8.3 ou mais recente. Sem dependências além de
[`capibr/holidays`](https://github.com/capibr/br/tree/main/packages/php/holidays).

## Uso

```php
use Capibr\BusinessDays\BusinessDays;

BusinessDays::isBusinessDay('2026-12-25');                 // false (Natal)
BusinessDays::isBusinessDay('2026-02-16');                 // true: Carnaval é ponto facultativo
BusinessDays::isBusinessDay('2026-02-16', optional: true); // false
BusinessDays::isBusinessDay('2026-07-09', 'SP');           // false

BusinessDays::addBusinessDays('2026-12-24', 1); // '2026-12-28'
BusinessDays::addBusinessDays('2026-12-31', 1); // '2027-01-04' (1º de janeiro é feriado)
BusinessDays::addBusinessDays('2026-02-19', -1, optional: true); // '2026-02-18'
BusinessDays::nextBusinessDay('2026-04-02');    // '2026-04-06' (Sexta-feira Santa no meio)

BusinessDays::businessDaysBetween('2026-01-01', '2026-12-31');       // 252
BusinessDays::businessDaysBetween('2026-01-01', '2026-12-31', 'SP'); // 251
```

## API

| Método                                                            | Devolve  | O que faz                                                           |
| ----------------------------------------------------------------- | -------- | ------------------------------------------------------------------- |
| `BusinessDays::isBusinessDay($date, $uf, $optional)`              | `bool`   | `true` quando `$date` é dia útil                                    |
| `BusinessDays::addBusinessDays($date, $amount, $uf, $optional)`   | `string` | A data `$amount` dias úteis depois de `$date` (antes, se negativo)  |
| `BusinessDays::businessDaysBetween($start, $end, $uf, $optional)` | `int`    | Os dias úteis de `$start` até `$end` (negativo se `$end` vem antes) |
| `BusinessDays::nextBusinessDay($date, $uf, $optional)`            | `string` | O primeiro dia útil depois de `$date`                               |

`$date`, `$start` e `$end` são textos `Y-m-d` ou `DateTimeInterface` (lido pelo seu próprio dia).
As datas devolvidas são textos `Y-m-d`. `$uf` é a sigla do estado (pela regra de UF abaixo) e `$optional` (`true`) fecha também os pontos facultativos. Data inválida, ano fora
de 1950 a 9999 (inclusive ao somar) e UF desconhecida lançam `InvalidArgumentException`.

A UF segue a regra de todos os pacotes Capibr (a de `Uf::normalize()` do `capibr/core`, que este
pacote repete sem depender do core): das pontas saem só espaço, tabulação, quebra de linha, retorno
de carro, NUL e tabulação vertical (o que o `trim()` do PHP tira), só as letras ASCII mudam de caixa
e o resultado precisa ser uma das 27 UFs. Assim `' sp '` vale `'SP'`, mas `'S P'`, uma sigla com
espaço sem quebra (U+00A0) e `'ＳＰ'` (letras de largura total) não valem.

## Regras

- **Dia útil** é de segunda a sexta-feira, fora dos feriados nacionais e, com `uf`, dos feriados
  do estado. Com `optional`, os pontos facultativos federais (segunda e terça de Carnaval e Corpus
  Christi) também deixam de ser dias úteis. Os feriados vêm do `capibr/holidays`, com as mesmas
  regras, fontes e limites: anos de 1950 a 9999, sem feriados municipais.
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

[MIT](https://github.com/capibr/br/blob/main/packages/php/business-days/LICENSE) · Parte da
[Capibr](https://github.com/capibr), ferramentas abertas para o que só existe no Brasil.
