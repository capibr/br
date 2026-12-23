<p align="center"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="72" alt="Capibr"></p>

# capibr/extenso

Números, valores em reais e ordinais por extenso em português do Brasil, para PHP: cardinais até 999
quatrilhões, com as regras do "e", o feminino e o "de reais" dos milhões. A mesma API existe em
TypeScript ([`@capibr/extenso`](https://github.com/capibr/br/tree/main/packages/js/extenso)), em
Python ([`capibr-extenso`](https://github.com/capibr/br/tree/main/packages/python/extenso)) e em
Java ([`capibr-extenso`](https://github.com/capibr/br/tree/main/packages/java/extenso)).

**Documentação completa: [capibr.github.io/bibliotecas/extenso](https://capibr.github.io/bibliotecas/extenso)**

## Instalação

```sh
composer require capibr/extenso
```

PHP 8.3 ou mais recente. Sem dependências.

## Uso

```php
use Capibr\Extenso\Extenso;

Extenso::numero(1200);                      // 'mil e duzentos'
Extenso::numero(1409);                      // 'mil quatrocentos e nove'
Extenso::numero(2000000);                   // 'dois milhões'
Extenso::numero(200000, feminino: true);    // 'duzentas mil'
Extenso::numero(14, quatorze: true);        // 'quatorze'
Extenso::numero(-5);                        // 'menos cinco'
Extenso::numero('999999999999999999');      // 'novecentos e noventa e nove quatrilhões ...'

Extenso::moeda(150);                        // 'um real e cinquenta centavos' (int: centavos)
Extenso::moeda('1000000');                  // 'um milhão de reais' (texto: reais)
Extenso::moeda('1458,46');                  // 'mil quatrocentos e cinquenta e oito reais e quarenta e seis centavos'

Extenso::ordinal(21);                       // 'vigésimo primeiro'
Extenso::ordinal(21, feminino: true);       // 'vigésima primeira'
```

## API

| Método                                          | Devolve  | O que faz                                                      |
| ----------------------------------------------- | -------- | -------------------------------------------------------------- |
| `Extenso::numero($value, $feminino, $quatorze)` | `string` | Um inteiro por extenso, de zero a 999 quatrilhões (18 dígitos) |
| `Extenso::moeda($value, $quatorze)`             | `string` | Um valor em reais por extenso                                  |
| `Extenso::ordinal($value, $feminino)`           | `string` | Um ordinal por extenso, de 1 a 1.999                           |

`$value` aceita `int` ou um texto só com dígitos ASCII e um sinal de menos opcional (`'-0012'`). Em
`moeda()`, um `int` é um valor em **centavos**, para fugir dos erros de ponto flutuante
(`moeda(150)` é R$ 1,50); um texto é um valor em **reais** com até duas casas decimais depois de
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
