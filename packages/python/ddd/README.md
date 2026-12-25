<p align="center">
  <a href="https://capibr.github.io/bibliotecas/ddd"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="96" alt="Capi, a capivara da Capibr"></a>
</p>

<h1 align="center">capibr-ddd</h1>

<p align="center">
  <strong>Os códigos DDD da Anatel, com a UF e as principais cidades de cada um, para Python.</strong><br>
  Offline, sem dependências de terceiros e com a mesma API em TypeScript, PHP e Java.
</p>

<p align="center">
  <a href="https://pypi.org/project/capibr-ddd/"><img src="https://img.shields.io/pypi/v/capibr-ddd?style=flat-square&color=1F9D55&label=pypi" alt="Versão no PyPI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/capibr/br/ci.yml?branch=main&style=flat-square&label=CI" alt="CI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/badge/cobertura-100%25-1F9D55?style=flat-square" alt="Cobertura 100%"></a>
  <a href="https://www.python.org"><img src="https://img.shields.io/pypi/pyversions/capibr-ddd?style=flat-square&color=15402A" alt="Python"></a>
  <a href="https://github.com/capibr/br/blob/main/packages/python/ddd/LICENSE"><img src="https://img.shields.io/badge/licen%C3%A7a-MIT-0E2A1B?style=flat-square" alt="Licença MIT"></a>
</p>

<p align="center">
  <a href="https://capibr.github.io/bibliotecas/ddd"><b>Documentação</b></a> ·
  <a href="https://capibr.github.io/ferramentas/#ddd">Testar no navegador</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/js/ddd">TypeScript</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/php/ddd">PHP</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/java/ddd">Java</a>
</p>

<br>

A tabela segue o plano de numeração da Anatel: os 67 códigos em vigor (os Códigos Nacionais) e, para
cada um, a UF, as UFs que ele alcança e as principais cidades atendidas.

## Instalação

```sh
pip install capibr-ddd
```

Python 3.10 ou mais recente. Sem dependências além de
[`capibr-core`](https://github.com/capibr/br/tree/main/packages/python/core). O pacote traz tipos
(`py.typed`).

## Uso

```python
from capibr import ddd

ddd.is_valid("(011)")  # True
ddd.is_valid(20)  # False
info = ddd.info("61")
info.uf, info.ufs, info.cities[0]  # ('DF', ('DF', 'GO'), 'Brasília')
ddd.by_uf("go")  # ['61', '62', '64']
len(ddd.all())  # 67
```

## API

| Python          | TypeScript     | O que faz                                                             |
| --------------- | -------------- | --------------------------------------------------------------------- |
| `info(ddd)`     | `info(ddd)`    | `DddInfo` do código, ou `None` quando ele não está em vigor           |
| `is_valid(ddd)` | `isValid(ddd)` | `True` quando é um Código Nacional em vigor (`11`, `"(61)"`, `"011"`) |
| `by_uf(uf)`     | `byUf(uf)`     | Os códigos usados no estado, em ordem (`[]` para uma UF desconhecida) |
| `all()`         | `all()`        | Todos os códigos em vigor, em ordem                                   |

A UF segue a regra de todos os pacotes Capibr (`normalize_uf()` do `capibr.core`): das pontas saem
só espaço, tabulação, quebra de linha, retorno de carro, NUL e tabulação vertical (o que o `trim()`
do PHP tira), só as letras ASCII mudam de caixa e o resultado precisa ser uma das 27 UFs. Assim
`' sp '` vale `'SP'`, mas `'S P'`, uma sigla com espaço sem quebra (U+00A0) e `'ＳＰ'` (letras de
largura total) não valem.

`DddInfo` é uma dataclass imutável com `ddd`, `uf`, `ufs` e `cities` (as duas últimas como tuplas);
`to_dict()` dá as listas do TypeScript. A tabela é gerada de
`packages/js/ddd/scripts/national-codes.json`, a mesma fonte do TypeScript e do PHP, por
`python scripts/generate.py`.

## Fontes

- Anatel, [Resolução nº 749, de 15 de março de 2022](https://informacoes.anatel.gov.br/legislacao/resolucoes/2022/1641-resolucao-749)
  (Regulamento de Numeração): arts. 10, III, e 15 (o Código Nacional tem dois dígitos, de 1 a 9
  cada) e a tabela do Plano Geral de Códigos Nacionais (PGCN), de município, UF e código,
  que a página da resolução ainda publica (o anexo foi revogado pela Resolução nº 755 e o
  PGCN passou a sair por despacho da Anatel). É dela que vêm os códigos, os estados e os
  municípios.
- Anatel, [Resolução nº 755, de 11 de outubro de 2022](https://informacoes.anatel.gov.br/legislacao/resolucoes/2022/1745-resolucao-755),
  Anexo II (Áreas Locais por região metropolitana, com o Código Nacional de cada município) e
  art. 8º do Anexo I (cada Área de Numeração tem um Código Nacional e não passa do limite do
  estado, salvo exceções).
- Agência Gov, [implementação das novas áreas locais da telefonia fixa](https://agenciagov.ebc.com.br/noticias/202601/implementacao-das-novas-areas-locais-da-telefonia-fixa-comeca-em-janeiro-com-reducao-de-4-118-para-67-areas)
  (janeiro de 2026): as áreas locais passam a ser as dos 67 códigos DDD, com o cronograma por
  código.

A tabela foi lida em 23/12/2026. A Anatel republica o PGCN por despacho (o vigente é o
Despacho Decisório nº 17/2025/PRRE/SPR); quando um código mudar, a tabela em
`scripts/national-codes.json` é atualizada e `scripts/generate.mjs` gera de novo
`src/codes.ts`.

## Licença

[MIT](https://github.com/capibr/br/blob/main/packages/python/ddd/LICENSE) · Parte da
[Capibr](https://github.com/capibr), ferramentas abertas para o que só existe no Brasil.
