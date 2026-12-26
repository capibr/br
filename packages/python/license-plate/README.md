<p align="center">
  <a href="https://capibr.github.io/bibliotecas/license-plate"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="96" alt="Capi, a capivara da Capibr"></a>
</p>

<h1 align="center">capibr-license-plate</h1>

<p align="center">
  <strong>Validação, formatação e geração de placas de veículos, no padrão Mercosul e no padrão antigo, para Python.</strong><br>
  Offline, sem dependências de terceiros e com a mesma API em TypeScript, PHP e Java.
</p>

<p align="center">
  <a href="https://pypi.org/project/capibr-license-plate/"><img src="https://img.shields.io/pypi/v/capibr-license-plate?style=flat-square&color=1F9D55&label=pypi" alt="Versão no PyPI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/capibr/br/ci.yml?branch=main&style=flat-square&label=CI" alt="CI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/badge/cobertura-100%25-1F9D55?style=flat-square" alt="Cobertura 100%"></a>
  <a href="https://www.python.org"><img src="https://img.shields.io/pypi/pyversions/capibr-license-plate?style=flat-square&color=15402A" alt="Python"></a>
  <a href="https://github.com/capibr/br/blob/main/packages/python/license-plate/LICENSE"><img src="https://img.shields.io/badge/licen%C3%A7a-MIT-0E2A1B?style=flat-square" alt="Licença MIT"></a>
</p>

<p align="center">
  <a href="https://capibr.github.io/bibliotecas/license-plate"><b>Documentação</b></a> ·
  <a href="https://capibr.github.io/ferramentas/#license-plate">Testar no navegador</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/js/license-plate">TypeScript</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/php/license-plate">PHP</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/java/license-plate">Java</a>
</p>

<br>

São os dois modelos em uso: o Mercosul (`BRA1A23`, três letras, um número, uma letra e dois números)
e o antigo, cinza (`ABC-1234`, três letras e quatro números). Informa qual dos dois modelos a placa
usa.

## Instalação

```sh
pip install capibr-license-plate
```

Python 3.10 ou mais recente. Sem dependências além de
[`capibr-core`](https://github.com/capibr/br/tree/main/packages/python/core). O pacote traz tipos
(`py.typed`).

## Uso

```python
from capibr import license_plate

license_plate.is_valid("BRA1A23")             # True (Mercosul)
license_plate.is_valid("abc-1234")            # True (antiga)
license_plate.is_valid("AB1CD23")             # False
license_plate.format("abc1234")               # 'ABC-1234'
license_plate.strip("bra-1a23")               # 'BRA1A23'
license_plate.generate()                      # uma placa Mercosul válida
license_plate.generate(old=True)              # uma placa antiga válida, sem hífen
license_plate.generate(formatted=True, old=True)  # uma placa antiga válida, com hífen

license_plate.validate("abc-1234").meta.pattern  # 'old'
license_plate.validate("BRA1A23").meta.pattern   # 'mercosul'
```

Com o objeto você tem listas de permissão e de bloqueio e a versão que lança exceção:

```python
from capibr.license_plate import LicensePlate, ValidationError

LicensePlate("ABC-1234").deny_list(["abc1234"]).validate().reason  # ReasonCode.DENIED
LicensePlate("1234567").allow_list(["1234567"]).is_valid()         # True

try:
    LicensePlate("AB1CD23").validate_or_fail()
except ValidationError as e:
    e.reason  # ReasonCode.INVALID_FORMAT
```

As listas comparam o valor normalizado (sem separadores e em maiúsculas): `'abc-1234'` e `'ABC1234'`
são o mesmo valor. A lista de permissão vence tudo, e um valor aceito por ela não traz `meta`.

## API

| Python                                 | TypeScript            | O que faz                                                                              |
| -------------------------------------- | --------------------- | -------------------------------------------------------------------------------------- |
| `is_valid(v)`                          | `isValid(v)`          | `True` quando é uma placa válida (Mercosul ou antiga), com ou sem separadores          |
| `validate(v)`                          | `validate(v)`         | `ValidationResult` com `valid`, `reason`, `normalized` e `meta`                        |
| `format(v)`                            | `format(v)`           | Escreve a placa antiga com hífen (`ABC-1234`); o resto volta normalizado               |
| `strip(v)`                             | `strip(v)`            | Passa as letras para maiúsculas e tira tudo o que não é `A-Z` ou `0-9`                 |
| `generate(formatted=False, old=False)` | `generate(f, old)`    | Uma placa válida e aleatória (Mercosul, ou antiga com `old=True`), para dados de teste |
| `LicensePlate(v)`                      | `new LicensePlate(v)` | Mesmo comportamento, com `allow_list()`, `deny_list()`, `validate_or_fail()` e `raw()` |

### Motivos de rejeição

Os valores de `ReasonCode`, na ordem em que são verificados (as listas vêm antes do padrão):

| `reason`         | Quando                                                |
| ---------------- | ----------------------------------------------------- |
| `invalid_format` | O valor não é `str` (por exemplo `None`)              |
| `denied`         | O valor está na lista de bloqueio                     |
| `wrong_length`   | Não sobram 7 letras e números depois de tirar o resto |
| `invalid_format` | Os 7 caracteres não seguem nenhum dos dois padrões    |

`meta.pattern` traz o padrão da placa válida: `'mercosul'` ou `'old'` (padrão antigo).

Só as letras sem acento (`a-z`) viram maiúsculas; qualquer outro caractere, inclusive letras com
acento e caracteres fora do ASCII, é descartado, do mesmo jeito em todas as linguagens.

`generate()` serve para dados de teste: as placas passam na validação, mas são aleatórias e podem
coincidir com a placa de um veículo real. Para uma sequência repetível, passe uma fonte com semente:
`capibr.core.use_source(random.Random(42).randint)`.

O padrão antigo segue valendo: a Resolução CONTRAN nº 969/2022 descreve a placa anterior como três
letras e quatro números no formato `AAA-1111` e deixa os veículos circularem com ela até trocarem de
placa.

## Licença

[MIT](https://github.com/capibr/br/blob/main/packages/python/license-plate/LICENSE) · Parte da
[Capibr](https://github.com/capibr), ferramentas abertas para o que só existe no Brasil.
