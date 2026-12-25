<p align="center"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="72" alt="Capibr"></p>

# @capibr/number-to-words

Números, valores em reais e ordinais por extenso em português do Brasil, para TypeScript e
JavaScript: cardinais até 999 quatrilhões, com as regras do "e", o feminino e o "de reais" dos
milhões. A mesma API existe em PHP
([`capibr/number-to-words`](https://github.com/capibr/br/tree/main/packages/php/number-to-words)),
em Python
([`capibr-number-to-words`](https://github.com/capibr/br/tree/main/packages/python/number-to-words))
e em Java
([`capibr-number-to-words`](https://github.com/capibr/br/tree/main/packages/java/number-to-words)).

**Documentação completa:
[capibr.github.io/bibliotecas/number-to-words](https://capibr.github.io/bibliotecas/number-to-words)**

## Instalação

```sh
npm install @capibr/number-to-words
```

Node.js 22 ou mais recente. Pacote ESM com tipos incluídos; em CommonJS,
`require('@capibr/number-to-words')` funciona a partir do Node.js 22.12. Sem dependências.

## Uso

```ts
import { cardinal, currency, ordinal } from '@capibr/number-to-words';

cardinal(1200); // 'mil e duzentos'
cardinal(1409); // 'mil quatrocentos e nove'
cardinal(2_000_000); // 'dois milhões'
cardinal(200_000, { feminine: true }); // 'duzentas mil'
cardinal(14, { alternateFourteen: true }); // 'quatorze'
cardinal(-5); // 'menos cinco'
cardinal('999999999999999999'); // 'novecentos e noventa e nove quatrilhões ...'

currency(150); // 'um real e cinquenta centavos' (um número é um valor em centavos)
currency('1000000'); // 'um milhão de reais' (um texto é um valor em reais)
currency('1458,46'); // 'mil quatrocentos e cinquenta e oito reais e quarenta e seis centavos'

ordinal(21); // 'vigésimo primeiro'
ordinal(21, { feminine: true }); // 'vigésima primeira'
```

## API

| Função                     | Devolve  | O que faz                                                      |
| -------------------------- | -------- | -------------------------------------------------------------- |
| `cardinal(value, options)` | `string` | Um inteiro por extenso, de zero a 999 quatrilhões (18 dígitos) |
| `currency(value, options)` | `string` | Um valor em reais por extenso                                  |
| `ordinal(value, options)`  | `string` | Um ordinal por extenso, de 1 a 1.999                           |

`value` aceita `number` (inteiro seguro), `bigint` ou um texto só com dígitos ASCII e um sinal de
menos opcional (`'-0012'`). Em `currency()`, um `number` ou `bigint` é um valor inteiro em
**centavos**, para fugir dos erros de ponto flutuante (`currency(150)` é R$ 1,50); um texto é um
valor em **reais** com até duas casas decimais depois de ponto ou vírgula (`'1.50'`, `'1,5'`), sem
separador de milhar. As opções são `feminine` (em `cardinal()` e `ordinal()`) e `alternateFourteen`
(em `cardinal()` e `currency()`). Valor fora do formato ou do intervalo lança `RangeError`; tipo
errado lança `TypeError`.

## Regras

- **"e"** entre centenas, dezenas e unidades (`trezentos e quarenta e nove`). Entre duas classes
  (milhar, milhão...) só entra "e" quando a classe seguinte é uma centena inteira ou fica abaixo de
  cem: `mil e duzentos`, `mil e cinquenta`, `um milhão e duzentos mil`, mas
  `mil quatrocentos e nove`. As classes não levam vírgula entre si.
- **Mil** sem "um": `mil`, `mil e um`. Milhão, bilhão, trilhão e quatrilhão são substantivos:
  `um milhão`, `dois milhões`, e na moeda `um milhão de reais` quando o valor fecha em milhões
  (mas `um milhão e quinhentos mil reais`).
- **Feminino** (`feminine`): `uma`, `duas` e as centenas (`duzentas`) nas unidades e no milhar,
  porque mil concorda com o substantivo (`duzentas mil pessoas`); milhão e os maiores são
  masculinos (`dois milhões de pessoas`).
- **14**: `catorze` por padrão; com `alternateFourteen`, `quatorze`. As duas formas estão corretas.
- **Moeda**: `um real`, `dois reais`, `um centavo`, `um real e cinquenta centavos`; zero é
  `zero reais`.
- **Ordinais** de 1 a 1.999, sem hífen: `décimo primeiro`, `tricentésimo vigésimo quarto`,
  `milésimo octogésimo nono`. Nas formas com duas grafias, o pacote usa a primeira da fonte:
  `septuagésimo`, `sexcentésimo`, `septingentésimo`, `noningentésimo`. Acima de 1.999 as fontes
  consultadas não dão regra, e o pacote não escreve.
- Grafia do Brasil, pelo Acordo Ortográfico: `dezesseis`, `dezessete`, `dezenove`, `cinquenta`.

## Fontes

Lidas em 23/12/2026.

- Tribunal de Justiça de Minas Gerais, "Uma gota de gramática" nº 51 (o "e" entre milhar e
  centena; ordinais sem hífen):
  <https://bd.tjmg.jus.br/bitstreams/9ef154bc-d001-4ebd-88ee-2ae1aac1b1bd/download>.
- Câmara Municipal de Belo Horizonte, Guia de Redação, "Algarismo ou extenso":
  <https://www.cmbh.mg.gov.br/atividade-legislativa/guia-de-reda%C3%A7%C3%A3o/algarismo-ou-extenso>.
- Senado Federal, Manual de Comunicação, "Números" (apenas mil, nunca "1 mil"; milhão com "de"):
  <https://www12.senado.leg.br/manualdecomunicacao/estilos/numeros>.
- Embrapa, Manual de Produção Editorial, "Número" (plural da moeda por extenso):
  <https://www.embrapa.br/en/manual-de-producao-editorial/numero>.
- Dad Squarisi, Correio Braziliense, concordância de milhão e mil:
  <https://blogs.correiobraziliense.com.br/dad/duas-milhoes-de-vagas-naoooooooooo/>.
- Dad Squarisi, Correio Braziliense, ordinais:
  <https://blogs.correiobraziliense.com.br/dad/qual-o-ordinal-de-200-e-de-500-600-700/>.
- Dicio, catorze ou quatorze: <https://www.dicio.com.br/catorze-ou-quatorze/>.

Os ordinais conferem com as regras do CLDR (ICU 74, `pt`) em todos os números de 1 a 1.999, nos
dois gêneros. Nos cardinais, o CLDR põe "e" entre duas classes olhando para todo o resto do número,
e não só para a classe seguinte (`cento e oito trilhões e quatrocentos e trinta e um bilhões...`);
este pacote segue a regra das fontes acima, aplicada a cada classe.

## Licença

[MIT](https://github.com/capibr/br/blob/main/packages/js/number-to-words/LICENSE)
