<p align="center">
  <a href="https://capibr.github.io/bibliotecas/banks"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="96" alt="Capi, a capivara da Capibr"></a>
</p>

<h1 align="center">capibr-banks</h1>

<p align="center">
  <strong>Os participantes do STR, com busca pelo código COMPE e pelo ISPB, para Python.</strong><br>
  Offline, sem dependências de terceiros e com a mesma API em TypeScript, PHP e Java.
</p>

<p align="center">
  <a href="https://pypi.org/project/capibr-banks/"><img src="https://img.shields.io/pypi/v/capibr-banks?style=flat-square&color=1F9D55&label=pypi" alt="Versão no PyPI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/capibr/br/ci.yml?branch=main&style=flat-square&label=CI" alt="CI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/badge/cobertura-100%25-1F9D55?style=flat-square" alt="Cobertura 100%"></a>
  <a href="https://www.python.org"><img src="https://img.shields.io/pypi/pyversions/capibr-banks?style=flat-square&color=15402A" alt="Python"></a>
  <a href="https://github.com/capibr/br/blob/main/packages/python/banks/LICENSE"><img src="https://img.shields.io/badge/licen%C3%A7a-MIT-0E2A1B?style=flat-square" alt="Licença MIT"></a>
</p>

<p align="center">
  <a href="https://capibr.github.io/bibliotecas/banks"><b>Documentação</b></a> ·
  <a href="https://capibr.github.io/ferramentas/#banks">Testar no navegador</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/js/banks">TypeScript</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/php/banks">PHP</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/java/banks">Java</a>
</p>

<br>

A lista é a dos bancos e demais instituições participantes do STR (Sistema de Transferência de
Reservas), publicada pelo Banco Central, e a busca é pelo código de três dígitos (o código COMPE dos
boletos e das transferências) ou pelo ISPB. A lista vem embutida no pacote.

## Instalação

```sh
pip install capibr-banks
```

Python 3.10 ou mais recente. Sem dependências. O pacote traz tipos (`py.typed`).

## Uso

```python
from capibr import banks

bank = banks.find_by_code("001")
bank.ispb  # '00000000'
bank.short_name  # 'BCO DO BRASIL S.A.'
bank.full_name  # 'Banco do Brasil S.A.'
bank.compe  # True
bank.main_access  # 'RSFN'
bank.start_date  # datetime.date(2002, 4, 22)
bank.to_dict()["startDate"]  # '2002-04-22', as chaves do TypeScript

banks.find_by_code(341).short_name  # 'ITAÚ UNIBANCO S.A.'
banks.find_by_code(" 1 ").ispb  # '00000000', espaços saem e zeros completam à esquerda
banks.find_by_code("999")  # None, nenhum participante tem esse código

banks.find_by_ispb("60701190").code  # '341'
banks.find_by_ispb(208).short_name  # 'BRB - BCO DE BRASILIA S.A.'
banks.find_by_ispb("00038121").code  # None, o Selic não tem código de três dígitos

len(banks.all())  # 473
```

## API

| Função               | Devolve        | O que faz                                                 |
| -------------------- | -------------- | --------------------------------------------------------- |
| `find_by_code(code)` | `Bank \| None` | O participante com o código de três dígitos, ou `None`    |
| `find_by_ispb(ispb)` | `Bank \| None` | O participante com o ISPB, ou `None`                      |
| `all()`              | `list[Bank]`   | Os 473 participantes da lista, em ordem crescente de ISPB |

`code` pode ser `int` (`1`) ou texto de 1 a 3 dígitos ASCII; `ispb`, `int` ou texto de 1 a 8
dígitos ASCII. Nos dois, os espaços em branco ASCII (espaço, tabulação, quebra de linha, retorno
de carro, avanço de página e tabulação vertical) saem de qualquer posição e o valor é completado
com zeros à esquerda (`1` é `'001'`, `208` é `'00000208'`). Qualquer outro caractere (ponto,
hífen, sinal, espaço sem quebra, dígitos de largura total) e qualquer outro tipo (`bool`, `float`)
fazem a busca devolver `None`.

`Bank` é uma dataclass imutável (`frozen`) e `to_dict()` dá as chaves em camelCase e a data
`AAAA-MM-DD` do TypeScript:

- `ispb`: o ISPB de 8 dígitos, o identificador do participante no Sistema de Pagamentos
  Brasileiro.
- `short_name` e `full_name`: o nome reduzido e o nome extenso, como a lista os traz (caixa,
  acentos e espaços repetidos incluídos).
- `code`: o código de três dígitos (`Número_Código`), ou `None` para os 10 participantes que não
  têm um: os sistemas do Banco Central (Selic e Bacen) e as câmaras e infraestruturas de mercado
  (CIP, CERC, CSD BR e as câmaras da B3), que a lista marca com `n/a` ou `0`. Esses só são
  achados por `find_by_ispb()`; `find_by_code("0")` e `find_by_code("000")` dão `None`.
- `compe`: `True` quando o participante está na Compe (`Participa_da_Compe` é `Sim`).
- `main_access`: o acesso principal ao STR, `'RSFN'` ou `'Internet'`.
- `start_date`: o início da operação, um `datetime.date`.

## Fonte

Banco Central do Brasil, Lista de Participantes do STR (`ParticipantesSTR.csv`), em
[dadosabertos.bcb.gov.br/dataset/lista-de-participantes-do-str](https://dadosabertos.bcb.gov.br/dataset/lista-de-participantes-do-str).
A lista não traz número de versão nem ato; a data de referência é 24/12/2026, o dia em que o
arquivo foi baixado (a entrada mais recente começou a operar em 14/12/2026). São 473
participantes, 463 com código de três dígitos.

O Banco Central atualiza a lista quando entra ou sai um participante. Para atualizar, troque
`scripts/data/banks/ParticipantesSTR.csv` na raiz do repositório, rode
`node scripts/data/banks.mjs --date=AAAA-MM-DD`, que gera a tabela das quatro linguagens, e depois
`mvn spotless:apply -pl banks` em `packages/java`.

## Licença

[MIT](https://github.com/capibr/br/blob/main/packages/python/banks/LICENSE) · Parte da
[Capibr](https://github.com/capibr), ferramentas abertas para o que só existe no Brasil.
