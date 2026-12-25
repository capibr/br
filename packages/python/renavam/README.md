<p align="center">
  <a href="https://capibr.github.io/bibliotecas/renavam"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="96" alt="Capi, a capivara da Capibr"></a>
</p>

<h1 align="center">capibr-renavam</h1>

<p align="center">
  <strong>Validação e geração de RENAVAM para Python.</strong><br>
  Offline, sem dependências de terceiros e com a mesma API em TypeScript, PHP e Java.
</p>

<p align="center">
  <a href="https://pypi.org/project/capibr-renavam/"><img src="https://img.shields.io/pypi/v/capibr-renavam?style=flat-square&color=1F9D55&label=pypi" alt="Versão no PyPI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/capibr/br/ci.yml?branch=main&style=flat-square&label=CI" alt="CI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/badge/cobertura-100%25-1F9D55?style=flat-square" alt="Cobertura 100%"></a>
  <a href="https://www.python.org"><img src="https://img.shields.io/pypi/pyversions/capibr-renavam?style=flat-square&color=15402A" alt="Python"></a>
  <a href="https://github.com/capibr/br/blob/main/packages/python/renavam/LICENSE"><img src="https://img.shields.io/badge/licen%C3%A7a-MIT-0E2A1B?style=flat-square" alt="Licença MIT"></a>
</p>

<p align="center">
  <a href="https://capibr.github.io/bibliotecas/renavam"><b>Documentação</b></a> ·
  <a href="https://capibr.github.io/ferramentas/#renavam">Testar no navegador</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/js/renavam">TypeScript</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/php/renavam">PHP</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/java/renavam">Java</a>
</p>

<br>

Confere o tamanho (11 dígitos), as sequências reservadas (`11111111111`) e o dígito verificador
(módulo 11).

## Instalação

```sh
pip install capibr-renavam
```

Python 3.10 ou mais recente. Sem dependências além de
[`capibr-core`](https://github.com/capibr/br/tree/main/packages/python/core). O pacote traz tipos
(`py.typed`).

## Uso

```python
from capibr import renavam

renavam.is_valid("6039 0908-553")   # True
renavam.is_valid("60390908554")     # False
renavam.format("6039 0908-553")     # '60390908553' (o RENAVAM não tem máscara)
renavam.strip("6039 0908-553")      # '60390908553'
renavam.generate()                  # um RENAVAM válido

result = renavam.validate("60390908554")
result.valid                        # False
result.reason                       # ReasonCode.BAD_CHECK_DIGIT (igual a 'bad_check_digit')
result.normalized                   # '60390908554'
```

Com o objeto você tem listas de permissão e de bloqueio e a versão que lança exceção:

```python
from capibr.renavam import Renavam, ValidationError

Renavam("60390908553").deny_list(["6039 0908-553"]).validate().reason  # ReasonCode.DENIED
Renavam("11111111111").allow_list(["11111111111"]).is_valid()         # True

try:
    Renavam("11111111111").validate_or_fail()
except ValidationError as e:
    e.reason  # ReasonCode.KNOWN_INVALID
```

As listas comparam sem separadores: `'6039 0908-553'` e `'60390908553'` são o mesmo valor. A lista
de permissão vence tudo, inclusive o dígito verificador.

## API

| Python        | TypeScript       | O que faz                                                                              |
| ------------- | ---------------- | -------------------------------------------------------------------------------------- |
| `is_valid(v)` | `isValid(v)`     | `True` quando é um RENAVAM válido, com ou sem separadores                              |
| `validate(v)` | `validate(v)`    | `ValidationResult` com `valid`, `reason`, `normalized` e `meta`                        |
| `format(v)`   | `format(v)`      | O RENAVAM não tem máscara: devolve só os dígitos                                       |
| `strip(v)`    | `strip(v)`       | Tira tudo o que não é dígito                                                           |
| `generate()`  | `generate(f)`    | Um RENAVAM válido e aleatório, para dados de teste (sem `formatted`: não há máscara)   |
| `Renavam(v)`  | `new Renavam(v)` | Mesmo comportamento, com `allow_list()`, `deny_list()`, `validate_or_fail()` e `raw()` |

### Motivos de rejeição

Os valores de `ReasonCode`, na ordem em que são verificados (as listas vêm antes do cálculo):

| `reason`          | Quando                                                   |
| ----------------- | -------------------------------------------------------- |
| `invalid_format`  | O valor não é `str` (por exemplo `None`)                 |
| `denied`          | O valor está na lista de bloqueio                        |
| `wrong_length`    | Não sobram 11 dígitos depois de tirar o resto            |
| `known_invalid`   | Os 11 dígitos são iguais (`00000000000` a `99999999999`) |
| `bad_check_digit` | O dígito verificador não bate                            |

O dígito verificador sai dos 10 primeiros dígitos: a soma com pesos 2, 3, 4, 5, 6, 7, 8, 9, 2 e 3,
do décimo dígito para o primeiro; o dígito é 11 menos o resto da divisão por 11, e um resultado de
10 ou 11 vira 0. Um RENAVAM do formato antigo, de 9 dígitos, entra com dois zeros à esquerda (`00` +
os 9 dígitos); sem eles, o motivo é `wrong_length`.

`generate()` serve para dados de teste: os números passam na validação, mas são aleatórios e podem
coincidir com o RENAVAM de um veículo real. Para uma sequência repetível, passe uma fonte com
semente: `capibr.core.use_source(random.Random(42).randint)`.

## Licença

[MIT](https://github.com/capibr/br/blob/main/packages/python/renavam/LICENSE) · Parte da
[Capibr](https://github.com/capibr), ferramentas abertas para o que só existe no Brasil.
