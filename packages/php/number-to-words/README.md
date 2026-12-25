<p align="center">
  <a href="https://capibr.github.io/bibliotecas/number-to-words"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="96" alt="Capi, a capivara da Capibr"></a>
</p>

<h1 align="center">capibr/number-to-words</h1>

<p align="center">
  <strong>Números, valores em reais e ordinais por extenso para PHP.</strong><br>
  Offline, sem dependências de terceiros e com a mesma API em TypeScript, Python e Java.
</p>

<p align="center">
  <a href="https://packagist.org/packages/capibr/number-to-words"><img src="https://img.shields.io/packagist/v/capibr/number-to-words?style=flat-square&color=1F9D55&label=packagist" alt="Versão no Packagist"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/capibr/br/ci.yml?branch=main&style=flat-square&label=CI" alt="CI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/badge/cobertura-100%25-1F9D55?style=flat-square" alt="Cobertura 100%"></a>
  <a href="https://www.php.net"><img src="https://img.shields.io/packagist/dependency-v/capibr/number-to-words/php?style=flat-square&color=15402A&label=php" alt="PHP"></a>
  <a href="https://github.com/capibr/br/blob/main/packages/php/number-to-words/LICENSE"><img src="https://img.shields.io/badge/licen%C3%A7a-MIT-0E2A1B?style=flat-square" alt="Licença MIT"></a>
</p>

<p align="center">
  <a href="https://capibr.github.io/bibliotecas/number-to-words"><b>Documentação</b></a> ·
  <a href="https://capibr.github.io/ferramentas/#number-to-words">Testar no navegador</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/js/number-to-words">TypeScript</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/python/number-to-words">Python</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/java/number-to-words">Java</a>
</p>

<br>

Escreve em português do Brasil os cardinais de zero a 999 quatrilhões, com as regras do "e", o
feminino e a forma `quatorze`, os valores em reais com centavos (com o "de reais" dos milhões) e os
ordinais de 1 a 1.999.

## Instalação

```sh
composer require capibr/number-to-words
```

PHP 8.3 ou mais recente. Sem dependências.

## Uso

```php
use Capibr\NumberToWords\NumberToWords;

NumberToWords::cardinal(1200);                        // 'mil e duzentos'
NumberToWords::cardinal(1409);                        // 'mil quatrocentos e nove'
NumberToWords::cardinal(2000000);                     // 'dois milhões'
NumberToWords::cardinal(200000, feminine: true);      // 'duzentas mil'
NumberToWords::cardinal(14, alternateFourteen: true); // 'quatorze'
NumberToWords::cardinal(-5);                          // 'menos cinco'
NumberToWords::cardinal('999999999999999999');        // 'novecentos e noventa e nove quatrilhões ...'

NumberToWords::currency(150);                         // 'um real e cinquenta centavos' (int: centavos)
NumberToWords::currency('1000000');                   // 'um milhão de reais' (texto: reais)
NumberToWords::currency('1458,46');                   // 'mil quatrocentos e cinquenta e oito reais e quarenta e seis centavos'

NumberToWords::ordinal(21);                           // 'vigésimo primeiro'
NumberToWords::ordinal(21, feminine: true);           // 'vigésima primeira'
```

## API

| Método                                                           | Devolve  | O que faz                                                      |
| ---------------------------------------------------------------- | -------- | -------------------------------------------------------------- |
| `NumberToWords::cardinal($value, $feminine, $alternateFourteen)` | `string` | Um inteiro por extenso, de zero a 999 quatrilhões (18 dígitos) |
| `NumberToWords::currency($value, $alternateFourteen)`            | `string` | Um valor em reais por extenso                                  |
| `NumberToWords::ordinal($value, $feminine)`                      | `string` | Um ordinal por extenso, de 1 a 1.999                           |

`$value` aceita `int` ou um texto só com dígitos ASCII e um sinal de menos opcional (`'-0012'`). Em
`currency()`, um `int` é um valor em **centavos**, para fugir dos erros de ponto flutuante
(`currency(150)` é R$ 1,50); um texto é um valor em **reais** com até duas casas decimais depois de
ponto ou vírgula (`'1.50'`, `'1,5'`), sem separador de milhar. Valores acima do `int` do PHP vão
como texto. Valor fora do formato ou do intervalo lança `InvalidArgumentException`.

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

[MIT](https://github.com/capibr/br/blob/main/packages/php/number-to-words/LICENSE) · Parte da
[Capibr](https://github.com/capibr), ferramentas abertas para o que só existe no Brasil.
