<p align="center">
  <a href="https://capibr.github.io/bibliotecas/titulo-eleitor"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="96" alt="Capi, a capivara da Capibr"></a>
</p>

<h1 align="center">capibr-titulo-eleitor</h1>

<p align="center">
  <strong>Validação e geração de título de eleitor para Python.</strong><br>
  Offline, sem dependências de terceiros e com a mesma API em TypeScript, PHP e Java.
</p>

<p align="center">
  <a href="https://pypi.org/project/capibr-titulo-eleitor/"><img src="https://img.shields.io/pypi/v/capibr-titulo-eleitor?style=flat-square&color=1F9D55&label=pypi" alt="Versão no PyPI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/capibr/br/ci.yml?branch=main&style=flat-square&label=CI" alt="CI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/badge/cobertura-100%25-1F9D55?style=flat-square" alt="Cobertura 100%"></a>
  <a href="https://www.python.org"><img src="https://img.shields.io/pypi/pyversions/capibr-titulo-eleitor?style=flat-square&color=15402A" alt="Python"></a>
  <a href="https://github.com/capibr/br/blob/main/packages/python/titulo-eleitor/LICENSE"><img src="https://img.shields.io/badge/licen%C3%A7a-MIT-0E2A1B?style=flat-square" alt="Licença MIT"></a>
</p>

<p align="center">
  <a href="https://capibr.github.io/bibliotecas/titulo-eleitor"><b>Documentação</b></a> ·
  <a href="https://capibr.github.io/ferramentas/#titulo-eleitor">Testar no navegador</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/js/titulo-eleitor">TypeScript</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/php/titulo-eleitor">PHP</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/java/titulo-eleitor">Java</a>
</p>

<br>

Confere o tamanho, as sequências reservadas (`1111 1111 1111`), o código da UF (de 01 a 28) e os
dois dígitos verificadores (módulo 11), o primeiro sobre o número sequencial e o segundo sobre o
código da UF seguido do primeiro dígito.

## Instalação

```sh
pip install capibr-titulo-eleitor
```

Python 3.10 ou mais recente. Sem dependências além de
[`capibr-core`](https://github.com/capibr/br/tree/main/packages/python/core). O pacote traz tipos
(`py.typed`).

## Uso

```python
from capibr import titulo_eleitor

titulo_eleitor.is_valid("1234 5678 1295")   # True
titulo_eleitor.is_valid("123456781294")     # False
titulo_eleitor.format("1234 5678 1295")     # '123456781295' (o título não tem máscara)
titulo_eleitor.strip("1234 5678 1295")      # '123456781295'
titulo_eleitor.generate()                   # um título de eleitor válido

result = titulo_eleitor.validate("123456780094")
result.valid                                # False
result.reason                               # ReasonCode.UNKNOWN_UF (igual a 'unknown_uf')
```

Com o objeto você tem listas de permissão e de bloqueio e a versão que lança exceção:

```python
from capibr.titulo_eleitor import TituloEleitor, ValidationError

TituloEleitor("123456781295").deny_list(["1234 5678 1295"]).validate().reason  # ReasonCode.DENIED
TituloEleitor("111111111111").allow_list(["111111111111"]).is_valid()          # True

try:
    TituloEleitor("111111111111").validate_or_fail()
except ValidationError as e:
    e.reason  # ReasonCode.KNOWN_INVALID
```

O pacote se instala como `capibr-titulo-eleitor` e se importa como `capibr.titulo_eleitor`. As
listas comparam sem separadores: `'1234 5678 1295'` e `'123456781295'` são o mesmo valor. A lista de
permissão vence tudo, inclusive o dígito verificador.

## API

| Python             | TypeScript             | O que faz                                                                                      |
| ------------------ | ---------------------- | ---------------------------------------------------------------------------------------------- |
| `is_valid(v)`      | `isValid(v)`           | `True` quando é um título de eleitor válido, com ou sem separadores                            |
| `validate(v)`      | `validate(v)`          | `ValidationResult` com `valid`, `reason`, `normalized` e `meta`                                |
| `format(v)`        | `format(v)`            | O título de eleitor não tem máscara: devolve só os dígitos                                     |
| `strip(v)`         | `strip(v)`             | Tira tudo o que não é dígito                                                                   |
| `generate()`       | `generate(f)`          | Um título de eleitor válido e aleatório, para dados de teste (sem `formatted`: não há máscara) |
| `TituloEleitor(v)` | `new TituloEleitor(v)` | Mesmo comportamento, com `allow_list()`, `deny_list()`, `validate_or_fail()` e `raw()`         |

### Motivos de rejeição

Os valores de `ReasonCode`, na ordem em que são verificados (as listas vêm antes do cálculo):

| `reason`          | Quando                                              |
| ----------------- | --------------------------------------------------- |
| `invalid_format`  | O valor não é `str` (por exemplo `None`)            |
| `denied`          | O valor está na lista de bloqueio                   |
| `wrong_length`    | Não sobram 12 dígitos depois de tirar o resto       |
| `known_invalid`   | Os 12 dígitos são iguais (`0000 0000 0000` e afins) |
| `bad_check_digit` | Os dígitos verificadores não batem                  |
| `unknown_uf`      | O código da UF não vai de 01 a 28                   |

Os 12 dígitos são o número sequencial (8), o código da UF onde o título foi emitido (2, de 01 para
São Paulo a 28 para o exterior) e os dois dígitos verificadores, como manda o art. 36 da Resolução
TSE nº 23.659/2021. O primeiro dígito é o resto por 11 da soma dos dígitos do sequencial com pesos 2
a 9; o segundo é o resto por 11 da soma do código da UF e do primeiro dígito com pesos 7, 8 e 9. Nos
dois, resto 10 vira 0.

`generate()` serve para dados de teste: os números passam na validação, mas são aleatórios e podem
coincidir com o título de uma pessoa real. Para uma sequência repetível, passe uma fonte com
semente: `capibr.core.use_source(random.Random(42).randint)`.

## Licença

[MIT](https://github.com/capibr/br/blob/main/packages/python/titulo-eleitor/LICENSE) · Parte da
[Capibr](https://github.com/capibr), ferramentas abertas para o que só existe no Brasil.
