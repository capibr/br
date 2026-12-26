<p align="center">
  <a href="https://capibr.github.io/bibliotecas/number-to-words"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="96" alt="Capi, a capivara da Capibr"></a>
</p>

<h1 align="center">capibr-number-to-words</h1>

<p align="center">
  <strong>Números, valores em reais e ordinais por extenso para Python.</strong><br>
  Offline, sem dependências de terceiros e com a mesma API em TypeScript, PHP e Java.
</p>

<p align="center">
  <a href="https://pypi.org/project/capibr-number-to-words/"><img src="https://img.shields.io/pypi/v/capibr-number-to-words?style=flat-square&color=1F9D55&label=pypi" alt="Versão no PyPI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/capibr/br/ci.yml?branch=main&style=flat-square&label=CI" alt="CI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/badge/cobertura-100%25-1F9D55?style=flat-square" alt="Cobertura 100%"></a>
  <a href="https://www.python.org"><img src="https://img.shields.io/pypi/pyversions/capibr-number-to-words?style=flat-square&color=15402A" alt="Python"></a>
  <a href="https://github.com/capibr/br/blob/main/packages/python/number-to-words/LICENSE"><img src="https://img.shields.io/badge/licen%C3%A7a-MIT-0E2A1B?style=flat-square" alt="Licença MIT"></a>
</p>

<p align="center">
  <a href="https://capibr.github.io/bibliotecas/number-to-words"><b>Documentação</b></a> ·
  <a href="https://capibr.github.io/ferramentas/#number-to-words">Testar no navegador</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/js/number-to-words">TypeScript</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/php/number-to-words">PHP</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/java/number-to-words">Java</a>
</p>

<br>

Escreve em português do Brasil os cardinais de zero a 999 quatrilhões, com as regras do "e", o
feminino e a forma `quatorze`, os valores em reais com centavos (com o "de reais" dos milhões) e os
ordinais de 1 a 1.999.

## Instalação

```sh
pip install capibr-number-to-words
```

Python 3.10 ou mais recente. Sem dependências. O pacote traz tipos (`py.typed`).

## Uso

```python
from capibr import number_to_words

number_to_words.cardinal(1234567)  # 'um milhão duzentos e trinta e quatro mil quinhentos e sessenta e sete'
number_to_words.cardinal(201000, feminine=True)  # 'duzentas e uma mil'
number_to_words.cardinal("-14", alternate_fourteen=True)  # 'menos quatorze'
number_to_words.currency(150)  # 'um real e cinquenta centavos' (um int são centavos)
number_to_words.currency("1000000,01")  # 'um milhão de reais e um centavo' (um texto são reais)
number_to_words.ordinal(21, feminine=True)  # 'vigésima primeira'
```

## API

| Python                                                  | TypeScript             | O que faz                                                                        |
| ------------------------------------------------------- | ---------------------- | -------------------------------------------------------------------------------- |
| `cardinal(v, feminine=False, alternate_fourteen=False)` | `cardinal(v, options)` | Um inteiro por extenso, de zero a 999 quatrilhões                                |
| `currency(v, alternate_fourteen=False)`                 | `currency(v, options)` | Um valor em reais: um `int` em centavos, ou um texto em reais com até duas casas |
| `ordinal(v, feminine=False)`                            | `ordinal(v, options)`  | Um ordinal de 1 a 1.999                                                          |

Os valores são um `int` (qualquer tamanho, sem o limite de inteiro seguro do JavaScript) ou um texto
de dígitos ASCII com um `-` opcional na frente. Outro tipo (`float`, `bool`, `None`) lança
`TypeError`; um texto que não é número, um número de mais de 18 dígitos e um ordinal fora de 1 a
1.999 lançam `ValueError`.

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
- **14**: `catorze` por padrão; com `alternate_fourteen=True`, `quatorze`. As duas formas estão
  corretas.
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

[MIT](https://github.com/capibr/br/blob/main/packages/python/number-to-words/LICENSE) · Parte da
[Capibr](https://github.com/capibr), ferramentas abertas para o que só existe no Brasil.
