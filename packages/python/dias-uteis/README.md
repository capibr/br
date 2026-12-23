<p align="center"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="72" alt="Capibr"></p>

# capibr-dias-uteis

Dias úteis no Brasil para Python: confere, soma e conta dias úteis considerando os feriados
nacionais, os estaduais e, quando pedido, os pontos facultativos federais, pelos dados do
[`capibr-feriados`](../feriados). A mesma API existe em TypeScript
([`@capibr/dias-uteis`](https://github.com/capibr/br/tree/main/packages/js/dias-uteis)), em PHP
([`capibr/dias-uteis`](https://github.com/capibr/br/tree/main/packages/php/dias-uteis)) e em Java
([`capibr-dias-uteis`](https://github.com/capibr/br/tree/main/packages/java/dias-uteis)).

**Documentação completa: [capibr.github.io/bibliotecas/dias-uteis](https://capibr.github.io/bibliotecas/dias-uteis)**

## Instalação

```sh
pip install capibr-dias-uteis
```

Python 3.10 ou mais recente. Sem dependências além de [`capibr-feriados`](../feriados). O pacote
traz tipos (`py.typed`).

## Uso

```python
from capibr import dias_uteis

dias_uteis.is_business_day("2026-12-25")  # False (Natal)
dias_uteis.add_business_days("2026-12-23", 2)  # datetime.date(2026, 12, 28)
dias_uteis.add_business_days("2026-07-08", 1, uf="SP")  # datetime.date(2026, 7, 10)
dias_uteis.business_days_between("2026-01-01", "2026-12-31")  # 252
dias_uteis.next_business_day("2026-02-13", optional=True)  # datetime.date(2026, 2, 18)
```

## API

| Python                                                       | TypeScript                                 | O que faz                                              |
| ------------------------------------------------------------ | ------------------------------------------ | ------------------------------------------------------ |
| `is_business_day(date, uf=None, optional=False)`             | `isBusinessDay(date, options)`             | `True` quando é dia útil                               |
| `add_business_days(date, amount, uf=None, optional=False)`   | `addBusinessDays(date, amount, options)`   | A data `amount` dias úteis depois (antes, se negativo) |
| `business_days_between(start, end, uf=None, optional=False)` | `businessDaysBetween(start, end, options)` | Os dias úteis de `start` até `end`                     |
| `next_business_day(date, uf=None, optional=False)`           | `nextBusinessDay(date, options)`           | O primeiro dia útil depois da data                     |

As datas de entrada são um `datetime.date` (um `datetime` vale pelo dia do calendário) ou um texto
`AAAA-MM-DD`; as de saída são `datetime.date`. `amount` que não é `int` lança `TypeError`; uma data
que não existe, um ano fora de 1950 a 9999 (também no meio da soma) e uma UF desconhecida lançam
`ValueError`.

## Regras

- **Dia útil** é de segunda a sexta-feira, fora dos feriados nacionais e, com `uf`, dos feriados do
  estado. Com `optional`, os pontos facultativos federais (segunda e terça de Carnaval e Corpus
  Christi) também deixam de ser dias úteis. Os feriados vêm do `capibr-feriados`, com as mesmas
  regras, fontes e limites: anos de 1950 a 9999, sem feriados municipais.
- **Somar** `n` dias úteis anda dia a dia a partir de `date`, sem contar `date`, e para no `n`-ésimo
  dia útil; com `n` negativo, anda para trás. `n = 0` devolve `date` como veio, mesmo num sábado.
- **Contar** de `start` até `end` anda de `start` em direção a `end` e conta os dias úteis em que
  pisa, sem contar `start` e contando `end`; para trás, o resultado é negativo. Assim
  `business_days_between(d, add_business_days(d, n))` é sempre `n`.
- As datas são datas de calendário (sem hora e sem fuso): as contas são feitas em UTC, então o fuso
  da máquina nunca muda o dia. A virada do ano e os anos bissextos seguem o calendário gregoriano.

Este pacote não decide prazos processuais nem bancários: cada tribunal e o Banco Central têm
calendários próprios, com recessos e feriados que não estão aqui.

## Fontes

- Os feriados e as fontes de cada um estão em
  [@capibr/feriados](https://github.com/capibr/br/tree/main/packages/js/feriados#fontes).
- Calendário federal de 2026 (Portaria MGI nº 11.460/2025), usado nos casos de teste de 2026:
  <https://agenciagov.ebc.com.br/noticias/202512/confira-o-calendario-oficial-de-feriados-nacionais-e-pontos-facultativos-em-2026>.

## Licença

[MIT](LICENSE)
