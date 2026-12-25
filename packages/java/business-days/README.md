<p align="center"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="72" alt="Capibr"></p>

# capibr-business-days (Java)

Dias úteis no Brasil para Java: confere, soma e conta dias úteis considerando os feriados nacionais,
os estaduais e, quando pedido, os pontos facultativos federais, pelos dados do
[`capibr-holidays`](../holidays). A mesma API existe em TypeScript
([`@capibr/business-days`](https://github.com/capibr/br/tree/main/packages/js/business-days)), em
PHP ([`capibr/business-days`](https://github.com/capibr/br/tree/main/packages/php/business-days)) e
em Python
([`capibr-business-days`](https://github.com/capibr/br/tree/main/packages/python/business-days)).

**Documentação completa:
[capibr.github.io/bibliotecas/business-days](https://capibr.github.io/bibliotecas/business-days)**

## Instalação

<!-- x-release-please-start-version -->

Maven:

```xml
<dependency>
    <groupId>io.github.capibr</groupId>
    <artifactId>capibr-business-days</artifactId>
    <version>0.1.0</version>
</dependency>
```

Gradle:

```kotlin
implementation("io.github.capibr:capibr-business-days:0.1.0")
```

<!-- x-release-please-end -->

Java 17 ou mais recente. Sem dependências além de [`capibr-holidays`](../holidays). O jar é o módulo
`io.github.capibr.businessdays`.

## Uso

```java
import io.github.capibr.businessdays.BusinessDayOptions;
import io.github.capibr.businessdays.BusinessDays;

BusinessDays.isBusinessDay("2026-12-25");      // false (Natal)
BusinessDays.addBusinessDays("2026-12-23", 2); // LocalDate 2026-12-28
BusinessDays.addBusinessDays("2026-07-08", 1, BusinessDayOptions.defaults().withUf("SP"));
// LocalDate 2026-07-10
BusinessDays.businessDaysBetween("2026-01-01", "2026-12-31"); // 252
BusinessDays.nextBusinessDay("2026-02-13", BusinessDayOptions.defaults().withOptional(true));
// LocalDate 2026-02-18
```

## API

| Java                                                    | TypeScript                                 | O que faz                                              |
| ------------------------------------------------------- | ------------------------------------------ | ------------------------------------------------------ |
| `BusinessDays.isBusinessDay(date, options)`             | `isBusinessDay(date, options)`             | `true` quando é dia útil                               |
| `BusinessDays.addBusinessDays(date, amount, options)`   | `addBusinessDays(date, amount, options)`   | A data `amount` dias úteis depois (antes, se negativo) |
| `BusinessDays.businessDaysBetween(start, end, options)` | `businessDaysBetween(start, end, options)` | Os dias úteis de `start` até `end`                     |
| `BusinessDays.nextBusinessDay(date, options)`           | `nextBusinessDay(date, options)`           | O primeiro dia útil depois da data                     |

As datas de entrada são um `LocalDate` ou um texto `AAAA-MM-DD` (cada método tem as duas versões,
com e sem `options`); as de saída são `LocalDate`. As opções são o record
`BusinessDayOptions(uf, optional)`: `BusinessDayOptions.defaults()` é sem UF e sem pontos
facultativos, e `withUf()` e `withOptional()` devolvem uma cópia com o campo trocado. Uma data
`null`, uma data que não existe ou não está no formato, um ano fora de 1950 a 9999 (também no meio
da soma) e uma UF desconhecida lançam `IllegalArgumentException`.

A UF segue a regra de todos os pacotes Capibr (a de `Uf.normalize()` do `capibr-core`, que este
pacote repete sem depender do core): das pontas saem só espaço, tabulação, quebra de linha, retorno
de carro, NUL e tabulação vertical (o que o `trim()` do PHP tira), só as letras ASCII mudam de caixa
e o resultado precisa ser uma das 27 UFs. Assim `" sp "` vale `"SP"`, mas `"S P"`, uma sigla com
espaço sem quebra (U+00A0) e `"ＳＰ"` (letras de largura total) não valem.

## Regras

- **Dia útil** é de segunda a sexta-feira, fora dos feriados nacionais e, com `uf`, dos feriados
  do estado. Com `optional`, os pontos facultativos federais (segunda e terça de Carnaval e Corpus
  Christi) também deixam de ser dias úteis. Os feriados vêm do `capibr-holidays`, com as mesmas
  regras, fontes e limites: anos de 1950 a 9999, sem feriados
  municipais.
- **Somar** `n` dias úteis anda dia a dia a partir de `date`, sem contar `date`, e para no `n`-ésimo
  dia útil; com `n` negativo, anda para trás. `n = 0` devolve `date` como veio, mesmo num sábado.
- **Contar** de `start` até `end` anda de `start` em direção a `end` e conta os dias úteis em que
  pisa, sem contar `start` e contando `end`; para trás, o resultado é negativo. Assim
  `businessDaysBetween(d, addBusinessDays(d, n))` é sempre `n`.
- Cada chamada calcula os feriados de um ano uma vez só, quando a caminhada entra nele, e usa a
  mesma lista nos outros dias do ano. Assim um intervalo longo continua rápido: somar um milhão de
  dias úteis (uns 4 mil anos) leva de décimos de segundo a poucos segundos, conforme a linguagem.
- As datas são datas de calendário (sem hora e sem fuso): as contas usam `LocalDate`, então o fuso
  da máquina nunca muda o dia. A virada do ano e os anos bissextos seguem o calendário gregoriano.

Este pacote não decide prazos processuais nem bancários: cada tribunal e o Banco Central têm
calendários próprios, com recessos e feriados que não estão aqui.

## Fontes

- Os feriados e as fontes de cada um estão em
  [@capibr/holidays](https://github.com/capibr/br/tree/main/packages/js/holidays#fontes).
- Calendário federal de 2026 (Portaria MGI nº 11.460/2025), usado nos casos de teste de 2026:
  <https://agenciagov.ebc.com.br/noticias/202512/confira-o-calendario-oficial-de-feriados-nacionais-e-pontos-facultativos-em-2026>.

## Licença

[MIT](LICENSE)
