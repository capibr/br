<p align="center"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="72" alt="Capibr"></p>

# @capibr/cli

Os pacotes Capibr na linha de comando: o `capibr` valida, formata, limpa e gera documentos
brasileiros, lê boletos, Pix copia e cola e chaves de NF-e, lista feriados, soma e conta dias
úteis, escreve números por extenso e diz a UF de um DDD ou o tipo de um telefone. Funciona
offline e não depende de nada além dos próprios pacotes Capibr.

**Documentação: [capibr.github.io](https://capibr.github.io)**

## Instalação

```sh
npm install --global @capibr/cli
capibr --help

# ou, sem instalar
npx @capibr/cli validar cpf 529.982.247-25
```

Node.js 22 ou mais recente.

## Comandos

| Comando                               | Atalho | O que faz                                                        |
| ------------------------------------- | ------ | ---------------------------------------------------------------- |
| `capibr validar <tipo> <valor>`       | `v`    | Valida e diz o motivo quando o valor é inválido                  |
| `capibr formatar <tipo> <valor>`      | `f`    | Aplica a máscara oficial                                         |
| `capibr limpar <tipo> <valor>`        | `l`    | Tira a máscara e os separadores                                  |
| `capibr gerar <tipo>`                 | `g`    | Gera documentos válidos e dados de teste                         |
| `capibr boleto <linha>`               |        | Lê a linha digitável ou o código de barras                       |
| `capibr pix <copia-e-cola>`           |        | Lê um Pix copia e cola (BR Code)                                 |
| `capibr nfe <chave>`                  |        | Lê a chave de acesso de NF-e, NFC-e, CT-e e afins                |
| `capibr feriados <ano>`               |        | Lista os feriados e os pontos facultativos do ano                |
| `capibr dias-uteis somar <data> <n>`  | `du`   | A data `n` dias úteis depois (antes, com `n` negativo)           |
| `capibr dias-uteis contar <de> <ate>` | `du`   | Quantos dias úteis há entre duas datas                           |
| `capibr extenso <numero>`             |        | Números, valores em reais (`--reais`) e ordinais (`--ordinal`)   |
| `capibr ddd <codigo>`                 |        | A UF e as principais cidades de um DDD (`--uf XX` lista os DDDs) |
| `capibr telefone <numero>`            | `tel`  | O tipo, o DDD e as formas nacional e E.164 de um telefone        |

`capibr <comando> --help` mostra as opções de cada comando, e `capibr --version` a versão.

Os tipos de `validar`, `formatar` e `limpar` são `cpf`, `cnpj`, `pix`, `ie` (com `--uf`),
`cnh`, `renavam`, `placa`, `pis`, `cns`, `titulo-eleitor`, `certidao`, `cartao`, `cep`,
`boleto`, `pix-copia-e-cola`, `chave-nfe`, `telefone`, `rg` (com `--uf` ou `--cin`) e
`conta-bancaria` (agência e conta, com `--banco`). `gerar` faz os mesmos documentos e também
`pessoa`, `empresa`, `veiculo` e `cartao`, do
[`@capibr/fake-data`](https://github.com/capibr/br/tree/main/packages/js/fake-data). Os tipos
aceitam também o nome do pacote em inglês: `phone`, `license-plate`, `payment-card` e
`bank-account`, e no `gerar` também `person`, `company` e `vehicle`.

## Exemplos

```sh
$ capibr validar cpf 529.982.247-25
529.982.247-25: válido (UF ES-RJ)

$ capibr v cnpj 11.222.333/0001-80
11.222.333/0001-80: inválido (dígito verificador não confere)

$ capibr formatar cep 78005000
78005-000

$ capibr validar conta-bancaria 1234-3 12345678-9 --banco 001
1234-3 12345678-9: válido

$ capibr gerar cpf --qtd 3 --formatado
$ capibr gerar pessoa --uf MT --pix email --semente 42 --referencia 2026-12-23
$ capibr gerar empresa --uf SP --alfanumerico --json

$ capibr feriados 2026 --uf MT
$ capibr dias-uteis somar 2026-12-23 5 --uf MT
$ capibr dias-uteis contar 01/12/2026 31/12/2026

$ capibr extenso 1234,56 --reais
mil duzentos e trinta e quatro reais e cinquenta e seis centavos

$ capibr ddd 65
DDD:     65
UF:      MT
cidades: Cuiabá, Várzea Grande
```

## Em lote

Sem valor, ou com `-` no lugar dele, o comando lê um valor por linha da entrada padrão (linhas
em branco são ignoradas). Na conta bancária, cada linha traz a agência e a conta separadas por
espaço.

```sh
cat cnpjs.txt | capibr validar cnpj
capibr validar cpf - < cpfs.txt
capibr validar cnpj --json < cnpjs.txt > resultado.json
```

## Saída

- Texto para gente por padrão; `--json` (ou `-j`) dá JSON. Com um valor só, sai um objeto; com
  vários (da entrada padrão ou mais de um argumento), uma lista. `gerar --json` dá sempre uma
  lista. Em `validar`, o objeto é o resultado do pacote (`valid`, `reason`, `normalized`,
  `meta`) com a entrada em `input`.
- Código de saída: `0` quando tudo é válido, `1` quando algum valor é inválido (em `validar`,
  `boleto`, `pix`, `nfe`, `telefone` e `ddd`) e `2` em erro de uso (opção desconhecida, valor
  que falta, UF que não existe). As mensagens de erro vão para a saída de erro.
- `--uf` segue a regra de UF de todas as bibliotecas (`normalizeUf()` do `@capibr/core`): das
  pontas saem só espaço, tabulação, quebra de linha, retorno de carro, NUL e tabulação vertical,
  só as letras ASCII mudam de caixa e o resultado precisa ser uma das 27 UFs (`' mt '` vale `MT`;
  `'m t'` não vale).

## Mesma semente, mesmos dados

`gerar --semente N` dá sempre os mesmos dados, e a primeira pessoa, empresa, veículo ou cartão
de uma semente é o mesmo que o `@capibr/fake-data` devolve com `seed: N` (e o gerador das outras
linguagens com a mesma semente). Para que não mude com o passar dos dias, passe também
`--referencia AAAA-MM-DD`. Com `--qtd`, os itens seguem a mesma sequência da semente. Os dados
gerados são fictícios e servem só para testes.

## Em código

O pacote também exporta a função que o binário usa, para rodar a CLI dentro de outro programa:

```ts
import { nodeIo, run } from '@capibr/cli';

const code = await run(['validar', 'cpf', '529.982.247-25'], nodeIo());
```

Os tipos públicos não dependem de `@types/node`: o `nodeIo()` aceita qualquer objeto com o
formato de `Streams` (exportado junto com `Io`, `InputStream` e `OutputStream`), e usa os fluxos
do processo quando nada é passado.

## Licença

[MIT](https://github.com/capibr/br/blob/main/packages/js/cli/LICENSE)
