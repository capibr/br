<p align="center"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="72" alt="Capibr"></p>

# capibr-extenso

Números, valores em reais e ordinais por extenso em português do Brasil, para Python: de zero a 999
quatrilhões, com feminino e com a forma `quatorze`, valores em reais com centavos e ordinais de 1 a
1.999. Sem dependências. A mesma API existe em TypeScript
([`@capibr/extenso`](https://github.com/capibr/br/tree/main/packages/js/extenso)), em PHP
([`capibr/extenso`](https://github.com/capibr/br/tree/main/packages/php/extenso)) e em Java
([`capibr-extenso`](https://github.com/capibr/br/tree/main/packages/java/extenso)).

**Documentação completa: [capibr.github.io/bibliotecas/extenso](https://capibr.github.io/bibliotecas/extenso)**

## Instalação

```sh
pip install capibr-extenso
```

Python 3.10 ou mais recente. Não depende de nenhum outro pacote. O pacote traz tipos (`py.typed`).

## Uso

```python
from capibr import extenso

extenso.numero(1234567)  # 'um milhão duzentos e trinta e quatro mil quinhentos e sessenta e sete'
extenso.numero(201000, feminino=True)  # 'duzentas e uma mil'
extenso.numero("-14", quatorze=True)  # 'menos quatorze'
extenso.moeda(150)  # 'um real e cinquenta centavos' (um int são centavos)
extenso.moeda("1000000,01")  # 'um milhão de reais e um centavo' (um texto são reais)
extenso.ordinal(21, feminino=True)  # 'vigésima primeira'
```

## API

| Python                                      | TypeScript            | O que faz                                                                        |
| ------------------------------------------- | --------------------- | -------------------------------------------------------------------------------- |
| `numero(v, feminino=False, quatorze=False)` | `numero(v, options)`  | Um inteiro por extenso, de zero a 999 quatrilhões                                |
| `moeda(v, quatorze=False)`                  | `moeda(v, options)`   | Um valor em reais: um `int` em centavos, ou um texto em reais com até duas casas |
| `ordinal(v, feminino=False)`                | `ordinal(v, options)` | Um ordinal de 1 a 1.999                                                          |

Os valores são um `int` (qualquer tamanho, sem o limite de inteiro seguro do JavaScript) ou um texto
de dígitos ASCII com um `-` opcional na frente. Outro tipo (`float`, `bool`, `None`) lança
`TypeError`; um texto que não é número, um número de mais de 18 dígitos e um ordinal fora de 1 a
1.999 lançam `ValueError`.

## Regras

- **"e"** entre centenas, dezenas e unidades (`trezentos e quarenta e nove`). Entre duas classes
  (milhar, milhão...) só entra "e" quando a classe seguinte é uma centena inteira ou fica abaixo de
  cem: `mil e duzentos`, `mil e cinquenta`, `um milhão e duzentos mil`, mas
  `mil quatrocentos e nove`. As classes não levam vírgula entre si.
- **Mil** sem "um": `mil`, `mil e um`. Milhão, bilhão, trilhão e quatrilhão são substantivos: `um
milhão`, `dois milhões`, e na moeda `um milhão de reais` quando o valor fecha em milhões (mas
  `um milhão e quinhentos mil reais`).
- **Feminino** (`feminino`): `uma`, `duas` e as centenas (`duzentas`) nas unidades e no milhar,
  porque mil concorda com o substantivo (`duzentas mil pessoas`); milhão e os maiores são
  masculinos (`dois milhões de pessoas`).
- **14**: `catorze` por padrão; com `quatorze`, `quatorze`. As duas formas estão corretas.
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

[MIT](LICENSE)
