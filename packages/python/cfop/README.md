<p align="center">
  <a href="https://capibr.github.io/bibliotecas/cfop"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="96" alt="Capi, a capivara da Capibr"></a>
</p>

<h1 align="center">capibr-cfop</h1>

<p align="center">
  <strong>A tabela de CFOP da NF-e, com consulta, vigência e busca sem acentos, para Python.</strong><br>
  Offline, sem dependências de terceiros e com a mesma API em TypeScript, PHP e Java.
</p>

<p align="center">
  <a href="https://pypi.org/project/capibr-cfop/"><img src="https://img.shields.io/pypi/v/capibr-cfop?style=flat-square&color=1F9D55&label=pypi" alt="Versão no PyPI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/capibr/br/ci.yml?branch=main&style=flat-square&label=CI" alt="CI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/badge/cobertura-100%25-1F9D55?style=flat-square" alt="Cobertura 100%"></a>
  <a href="https://www.python.org"><img src="https://img.shields.io/pypi/pyversions/capibr-cfop?style=flat-square&color=15402A" alt="Python"></a>
  <a href="https://github.com/capibr/br/blob/main/packages/python/cfop/LICENSE"><img src="https://img.shields.io/badge/licen%C3%A7a-MIT-0E2A1B?style=flat-square" alt="Licença MIT"></a>
</p>

<p align="center">
  <a href="https://capibr.github.io/bibliotecas/cfop"><b>Documentação</b></a> ·
  <a href="https://capibr.github.io/ferramentas/#cfop">Testar no navegador</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/js/cfop">TypeScript</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/php/cfop">PHP</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/java/cfop">Java</a>
</p>

<br>

Segue o Informe Técnico 2023.002 do Portal da NF-e: os 619 códigos da versão 2.10 da tabela de CFOP
(Código Fiscal de Operações e Prestações), com título, descrição, vigência e os indicadores da
tabela, consulta pelo código, validação numa data, formatação e busca sem acentos. A tabela vem
embutida no pacote.

## Instalação

```sh
pip install capibr-cfop
```

Python 3.10 ou mais recente. Sem dependências. O pacote traz tipos (`py.typed`).

## Uso

```python
import datetime

from capibr import cfop

cfop.is_valid("5101")  # True, em vigor hoje
cfop.is_valid("5.101", "2026-12-24")  # True
cfop.is_valid(5452, datetime.date(2019, 11, 30))  # False, o 5.452 vale a partir de 01/12/2019
cfop.is_valid("5100")  # False, não está na tabela

info = cfop.find("5101")
info.title  # 'Venda de produção do estabelecimento.'
info.start_date  # datetime.date(2006, 1, 1)
info.direction, info.scope  # ('exit', 'state')
info.to_dict()  # {'code': '5101', 'formatted': '5.101', ...}, o formato do TypeScript

cfop.format("5101")  # '5.101'
len(cfop.search("COMBUSTIVEIS armazenagem"))  # 12
len(cfop.all())  # 619
```

## API

| Python                 | TypeScript            | O que faz                                                                      |
| ---------------------- | --------------------- | ------------------------------------------------------------------------------ |
| `find(code)`           | `find(code)`          | `CfopInfo` do código, em vigor ou não, ou `None` quando ele não está na tabela |
| `is_valid(code, date)` | `isValid(code, date)` | `True` quando o código está na tabela e em vigor na data (hoje, se faltar)     |
| `format(code)`         | `format(code)`        | O código com o ponto (`"5.102"`), ou `None` quando não tem a forma de CFOP     |
| `search(text)`         | `search(text)`        | Os `CfopInfo` cujo título ou descrição contém todos os termos                  |
| `all()`                | `all()`               | Os 619 `CfopInfo`, em vigor ou não, em ordem crescente de código               |

`code` é `int` (`5102`) ou `str`: o primeiro dígito (1, 2, 3, 5, 6 ou 7), um ponto opcional e mais
três dígitos, com espaços em branco ASCII em volta (`" 5.102 "`); outro tipo dá `None`. `format` vai
só pela forma: `format("5100")` dá `"5.100"`, mesmo sem o código na tabela. `date` é um
`datetime.date` (um `datetime` é lido com o próprio ano, mês e dia), um texto `yyyy-mm-dd` ou
`None` (hoje, no fuso local); uma data inválida lança `ValueError`, e um valor de outro tipo,
`TypeError`. `CfopInfo` é uma dataclass imutável com os campos em snake_case e as datas como
`datetime.date`; `to_dict()` dá as chaves em camelCase e as datas `yyyy-mm-dd` do TypeScript.
`CfopDirection`, `CfopScope` e `CfopFuelIndicator` são os tipos `Literal` dos campos.

## Os indicadores

Cada entrada traz as colunas da planilha oficial com nomes em inglês. A tabela abaixo liga cada
coluna ao campo:

| Coluna da planilha             | TypeScript, PHP e Java  | Python                   | O que diz                                                                                                                 |
| ------------------------------ | ----------------------- | ------------------------ | ------------------------------------------------------------------------------------------------------------------------- |
| `CFOP`                         | `code`, `formatted`     | `code`, `formatted`      | O código (`'5102'`) e o código com ponto (`'5.102'`)                                                                      |
| `Título do CFOP`               | `title`                 | `title`                  | O título, como a tabela o escreve                                                                                         |
| `Descrição (nota explicativa)` | `description`           | `description`            | A nota explicativa, como a tabela a escreve                                                                               |
| `Início de vigência`           | `startDate`             | `start_date`             | O primeiro dia de vigência                                                                                                |
| `Fim de vigência`              | `endDate`               | `end_date`               | O último dia de vigência, ou nulo quando o código não tem fim                                                             |
| `indNFe`                       | `allowedInNfe`          | `allowed_in_nfe`         | O CFOP é aceito na NF-e (os CFOP só de serviço de comunicação ou de transporte não são)                                   |
| `indComunica`                  | `communication`         | `communication`          | CFOP de prestação de serviço de comunicação                                                                               |
| `indTransp`                    | `transport`             | `transport`              | CFOP de prestação de serviço de transporte ou ligado a ela                                                                |
| `indDevol`                     | `goodsReturn`           | `goods_return`           | CFOP de devolução                                                                                                         |
| `indRetor`                     | `shipmentReturn`        | `shipment_return`        | CFOP de retorno (a volta do que saiu em remessa)                                                                          |
| `indAnula`                     | `annulment`             | `annulment`              | CFOP de anulação de valor                                                                                                 |
| `indRemes`                     | `shipment`              | `shipment`               | CFOP de remessa                                                                                                           |
| `indComb`                      | `fuel`, `fuelIndicator` | `fuel`, `fuel_indicator` | `fuel` é `indComb` diferente de 0 (CFOP de combustível ou lubrificante); `fuelIndicator` é o valor da planilha, 0, 1 ou 2 |
| `indExcIBSCBS`                 | `ibsCbsOnlyTaxpayer`    | `ibs_cbs_only_taxpayer`  | O indicador da tabela para o contribuinte exclusivo do IBS e da CBS (o que não é contribuinte do ICMS)                    |

Além das colunas, `direction` e `scope` vêm do primeiro dígito do código: `entry` (entrada) para
1, 2 e 3 e `exit` (saída) para 5, 6 e 7; `state` (dentro do estado) para 1 e 5, `interstate` (com
outro estado) para 2 e 6 e `foreign` (com o exterior) para 3 e 7.

Os indicadores são copiados da planilha como ela os traz; o significado de cada um é o que o
Informe Técnico 2023.002 define. Em particular, o pacote não interpreta os valores 1 e 2 de
`indComb`: os dois contam como combustível em `fuel`, e o valor fica em `fuelIndicator`.

## Vigência

Cada código tem um início de vigência e, quando deixa de valer, um fim (os dois dias contam). A
consulta (`find`) devolve o código esteja ele em vigor ou não; a validação (`isValid`) também
confere a vigência na data de referência, que é hoje (no fuso horário local) quando falta. Na
versão 2.10 da tabela nenhum código tem fim de vigência, e 59 começam depois de 01/01/2006: o
5.452, por exemplo, vale a partir de 01/12/2019.

Uma data de referência fora do formato `yyyy-mm-dd` ou que não existe no calendário (como
`2026-02-30`) é um erro, mesmo quando o código não está na tabela.

## Busca

A busca procura no título e na descrição de cada código e devolve os que contêm todos os termos,
em ordem crescente de código. Os termos são separados por espaços em branco ASCII. A comparação
ignora a caixa das letras ASCII e os acentos das letras do português (á, à, â, ã, ä, é, è, ê, ë,
í, ì, î, ï, ó, ò, ô, õ, ö, ú, ù, û, ü, ç e ñ, maiúsculas ou minúsculas, inteiras ou decompostas
com marcas combinantes); qualquer outro caractere é comparado como está. Cada termo pode estar no
meio de uma palavra (`'comercializ'` acha `'comercialização'`). Uma busca sem termos devolve uma
lista vazia.

## Fonte

Portal da NF-e, Informe Técnico 2023.002, versão 2.10, Tabela de CFOP (arquivo
`IT_2023_002_v2_10_Tabela_CFOP.xlsx`, obtido em 24/12/2026), publicada em:

`https://www.nfe.fazenda.gov.br/portal/listaConteudo.aspx?tipoConteudo=hXzemuyNHW4=`

A tabela embutida tem os 619 códigos da planilha. Ela é gerada nas quatro linguagens por
`scripts/data/cfop.py`, na raiz do repositório, que lê a planilha só com a biblioteca padrão do
Python e confere o cabeçalho, os códigos, as datas e os valores dos indicadores:

```sh
python3 -I scripts/data/cfop.py IT_2023_002_v2_10_Tabela_CFOP.xlsx --retrieved 2026-12-24
```

Quando sair uma versão nova do Informe Técnico, rode o gerador com a planilha nova e formate os
arquivos gerados (o próprio script diz como).

## Licença

[MIT](https://github.com/capibr/br/blob/main/packages/python/cfop/LICENSE) · Parte da
[Capibr](https://github.com/capibr), ferramentas abertas para o que só existe no Brasil.
