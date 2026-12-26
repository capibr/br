<p align="center">
  <a href="https://capibr.github.io/bibliotecas/cpf"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="96" alt="Capi, a capivara da Capibr"></a>
</p>

<h1 align="center">capibr-cpf</h1>

<p align="center">
  <strong>Validação, formatação e geração de CPF para Python.</strong><br>
  Offline, sem dependências de terceiros e com a mesma API em TypeScript, PHP e Java.
</p>

<p align="center">
  <a href="https://pypi.org/project/capibr-cpf/"><img src="https://img.shields.io/pypi/v/capibr-cpf?style=flat-square&color=1F9D55&label=pypi" alt="Versão no PyPI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/capibr/br/ci.yml?branch=main&style=flat-square&label=CI" alt="CI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/badge/cobertura-100%25-1F9D55?style=flat-square" alt="Cobertura 100%"></a>
  <a href="https://www.python.org"><img src="https://img.shields.io/pypi/pyversions/capibr-cpf?style=flat-square&color=15402A" alt="Python"></a>
  <a href="https://github.com/capibr/br/blob/main/packages/python/cpf/LICENSE"><img src="https://img.shields.io/badge/licen%C3%A7a-MIT-0E2A1B?style=flat-square" alt="Licença MIT"></a>
</p>

<p align="center">
  <a href="https://capibr.github.io/bibliotecas/cpf"><b>Documentação</b></a> ·
  <a href="https://capibr.github.io/ferramentas/#validador-de-cpf">Testar no navegador</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/js/cpf">TypeScript</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/php/cpf">PHP</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/java/cpf">Java</a>
</p>

<br>

Confere o tamanho, as sequências reservadas (`111.111.111-11`) e os dois dígitos verificadores
(módulo 11), e informa a região fiscal pelo nono dígito.

## Instalação

```sh
pip install capibr-cpf
```

Python 3.10 ou mais recente. Sem dependências além de
[`capibr-core`](https://github.com/capibr/br/tree/main/packages/python/core). O pacote traz
tipos (`py.typed`).

## Uso

```python
from capibr import cpf

cpf.is_valid("529.982.247-25")   # True
cpf.is_valid("529.982.247-24")   # False
cpf.format("52998224725")        # '529.982.247-25'
cpf.strip("529.982.247-25")      # '52998224725'
cpf.generate()                   # um CPF válido, sem máscara
cpf.generate(formatted=True)     # um CPF válido, com máscara

result = cpf.validate("529.982.247-24")
result.valid                     # False
result.reason                    # ReasonCode.BAD_CHECK_DIGIT (igual a 'bad_check_digit')
result.normalized                # '52998224724'

cpf.validate("529.982.247-25").meta.uf  # 'ES-RJ' (região fiscal)
```

Com o objeto você tem listas de permissão e de bloqueio e a versão que lança exceção:

```python
from capibr.cpf import Cpf, ValidationError

Cpf("529.982.247-25").deny_list(["52998224725"]).validate().reason  # ReasonCode.DENIED
Cpf("111.111.111-11").allow_list(["111.111.111-11"]).is_valid()      # True

try:
    Cpf("111.111.111-11").validate_or_fail()
except ValidationError as e:
    e.reason  # ReasonCode.KNOWN_INVALID
```

As listas comparam sem máscara: `'529.982.247-25'` e `'52998224725'` são o mesmo valor. A lista
de permissão vence tudo, inclusive o dígito verificador, e um valor aceito por ela não traz
`meta`.

## API

| Python                      | TypeScript    | O que faz                                                                                |
| --------------------------- | ------------- | ---------------------------------------------------------------------------------------- |
| `is_valid(v)`               | `isValid(v)`  | `True` quando é um CPF válido, com ou sem máscara                                        |
| `validate(v)`               | `validate(v)` | `ValidationResult` com `valid`, `reason`, `normalized` e `meta`                          |
| `format(v)`                 | `format(v)`   | Aplica a máscara `000.000.000-00`; o que não cabe na máscara volta só sem os separadores |
| `strip(v)`                  | `strip(v)`    | Tira tudo o que não é dígito                                                             |
| `generate(formatted=False)` | `generate(f)` | Um CPF válido e aleatório, para dados de teste                                           |
| `Cpf(v)`                    | `new Cpf(v)`  | Mesmo comportamento, com `allow_list()`, `deny_list()`, `validate_or_fail()` e `raw()`   |

### Motivos de rejeição

Os valores de `ReasonCode`, na ordem em que são verificados (as listas vêm antes do cálculo):

| `reason`          | Quando                                                         |
| ----------------- | -------------------------------------------------------------- |
| `invalid_format`  | O valor não é `str` (por exemplo `None`)                       |
| `denied`          | O valor está na lista de bloqueio                              |
| `wrong_length`    | Não sobram 11 dígitos depois de tirar o resto                  |
| `known_invalid`   | Os 11 dígitos são iguais (`000.000.000-00` a `999.999.999-99`) |
| `bad_check_digit` | Os dígitos verificadores não batem                             |

### Região fiscal

`meta.uf` traz a região fiscal do nono dígito, que é um grupo de estados e não um estado só:

| 9º dígito | `meta.uf`           | 9º dígito | `meta.uf` |
| --------- | ------------------- | --------- | --------- |
| 0         | `RS`                | 5         | `BA-SE`   |
| 1         | `DF-GO-MS-MT-TO`    | 6         | `MG`      |
| 2         | `AC-AM-AP-PA-RO-RR` | 7         | `ES-RJ`   |
| 3         | `CE-MA-PI`          | 8         | `SP`      |
| 4         | `AL-PB-PE-RN`       | 9         | `PR-SC`   |

`generate()` serve para dados de teste: os números passam na validação, mas são aleatórios e
podem coincidir com o CPF de uma pessoa real. Para uma sequência repetível, passe uma fonte com
semente: `capibr.core.use_source(random.Random(42).randint)`.

## Licença

[MIT](https://github.com/capibr/br/blob/main/packages/python/cpf/LICENSE) · Parte da
[Capibr](https://github.com/capibr), ferramentas abertas para o que só existe no Brasil.
