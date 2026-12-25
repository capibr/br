<p align="center">
  <a href="https://capibr.github.io/bibliotecas/cnpj"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="96" alt="Capi, a capivara da Capibr"></a>
</p>

<h1 align="center">capibr-cnpj</h1>

<p align="center">
  <strong>Validação, formatação e geração de CNPJ, numérico e alfanumérico, para Python.</strong><br>
  Offline, sem dependências de terceiros e com a mesma API em TypeScript, PHP e Java.
</p>

<p align="center">
  <a href="https://pypi.org/project/capibr-cnpj/"><img src="https://img.shields.io/pypi/v/capibr-cnpj?style=flat-square&color=1F9D55&label=pypi" alt="Versão no PyPI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/capibr/br/ci.yml?branch=main&style=flat-square&label=CI" alt="CI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/badge/cobertura-100%25-1F9D55?style=flat-square" alt="Cobertura 100%"></a>
  <a href="https://www.python.org"><img src="https://img.shields.io/pypi/pyversions/capibr-cnpj?style=flat-square&color=15402A" alt="Python"></a>
  <a href="https://github.com/capibr/br/blob/main/packages/python/cnpj/LICENSE"><img src="https://img.shields.io/badge/licen%C3%A7a-MIT-0E2A1B?style=flat-square" alt="Licença MIT"></a>
</p>

<p align="center">
  <a href="https://capibr.github.io/bibliotecas/cnpj"><b>Documentação</b></a> ·
  <a href="https://capibr.github.io/ferramentas/#validador-de-cnpj">Testar no navegador</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/js/cnpj">TypeScript</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/php/cnpj">PHP</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/java/cnpj">Java</a>
</p>

<br>

Aceita o formato numérico e o **CNPJ alfanumérico**, que a Receita Federal emite a partir de julho
de 2026. Confere o tamanho, os caracteres, as sequências reservadas (`00.000.000/0000-00`) e os dois
dígitos verificadores (módulo 11), e informa se é matriz e se é alfanumérico.

## Instalação

```sh
pip install capibr-cnpj
```

Python 3.10 ou mais recente. Sem dependências além de
[`capibr-core`](https://github.com/capibr/br/tree/main/packages/python/core). O pacote traz
tipos (`py.typed`).

## Uso

```python
from capibr import cnpj

cnpj.is_valid("84.773.274/0001-03")   # True
cnpj.is_valid("12.ABC.345/01DE-35")   # True (alfanumérico)
cnpj.is_valid("84.773.274/0001-04")   # False
cnpj.format("12abc34501de35")         # '12.ABC.345/01DE-35'
cnpj.strip("12.abc.345/01de-35")      # '12ABC34501DE35'
cnpj.generate()                       # um CNPJ numérico válido, sem máscara
cnpj.generate(formatted=True)         # um CNPJ numérico válido, com máscara
cnpj.generate(alphanumeric=True)      # um CNPJ alfanumérico válido, sem máscara

result = cnpj.validate("84.773.274/0001-04")
result.valid                          # False
result.reason                         # ReasonCode.BAD_CHECK_DIGIT (igual a 'bad_check_digit')
result.normalized                     # '84773274000104'

meta = cnpj.validate("12.ABC.345/01DE-35").meta
meta.is_head_office                   # False
meta.is_alphanumeric                  # True
```

Com o objeto você tem listas de permissão e de bloqueio e a versão que lança exceção:

```python
from capibr.cnpj import Cnpj, ValidationError

Cnpj("84.773.274/0001-03").deny_list(["84773274000103"]).validate().reason  # ReasonCode.DENIED
Cnpj("11.111.111/1111-11").allow_list(["11111111111111"]).is_valid()         # True

try:
    Cnpj("11.111.111/1111-11").validate_or_fail()
except ValidationError as e:
    e.reason  # ReasonCode.KNOWN_INVALID
```

As listas comparam o valor sem máscara e em maiúsculas: `'12.abc.345/01de-35'` e
`'12ABC34501DE35'` são o mesmo valor. A lista de permissão vence tudo, inclusive o dígito
verificador, e um valor aceito por ela não traz `meta`.

## API

| Python                                          | TypeScript       | O que faz                                                                                    |
| ----------------------------------------------- | ---------------- | -------------------------------------------------------------------------------------------- |
| `is_valid(v)`                                   | `isValid(v)`     | `True` quando é um CNPJ válido (numérico ou alfanumérico), com ou sem máscara                |
| `validate(v)`                                   | `validate(v)`    | `ValidationResult` com `valid`, `reason`, `normalized` e `meta`                              |
| `format(v)`                                     | `format(v)`      | Aplica a máscara `00.000.000/0000-00`; o que não cabe na máscara volta só sem os separadores |
| `strip(v)`                                      | `strip(v)`       | Tira os separadores (espaços, `.`, `/` e `-`) e passa as letras para maiúsculas              |
| `generate(formatted=False, alphanumeric=False)` | `generate(f, a)` | Um CNPJ válido e aleatório, para dados de teste                                              |
| `Cnpj(v)`                                       | `new Cnpj(v)`    | Mesmo comportamento, com `allow_list()`, `deny_list()`, `validate_or_fail()` e `raw()`       |

### Motivos de rejeição

Os valores de `ReasonCode`, na ordem em que são verificados (as listas vêm antes do cálculo):

| `reason`          | Quando                                                                              |
| ----------------- | ----------------------------------------------------------------------------------- |
| `invalid_format`  | O valor não é `str` (por exemplo `None`)                                            |
| `denied`          | O valor está na lista de bloqueio                                                   |
| `wrong_length`    | Não sobram 14 caracteres depois de tirar os separadores                             |
| `invalid_format`  | Sobra um caractere fora de `0-9A-Z` no corpo ou uma letra nos dígitos verificadores |
| `known_invalid`   | Os 14 dígitos são iguais (`00.000.000/0000-00` a `99.999.999/9999-99`)              |
| `bad_check_digit` | Os dígitos verificadores não batem                                                  |

O tamanho conta bytes em UTF-8, como o `strlen()` do PHP e os pacotes TypeScript e Java, para que
todas as linguagens deem o mesmo motivo quando a entrada tem acentos: `'é'` conta como 2.

`meta` traz dois campos:

| Campo                  | O que diz                                                          |
| ---------------------- | ------------------------------------------------------------------ |
| `meta.is_head_office`  | `True` quando a ordem (posições 9 a 12) é `0001`, isto é, a matriz |
| `meta.is_alphanumeric` | `True` quando o CNPJ tem alguma letra                              |

`meta.to_dict()` devolve os mesmos campos com os nomes do TypeScript (`isHeadOffice`,
`isAlphanumeric`).

`generate()` serve para dados de teste: os números passam na validação, mas são aleatórios e
podem coincidir com o CNPJ de uma empresa real. Com `alphanumeric=True`, o corpo tem pelo menos
uma letra. Para uma sequência repetível, passe uma fonte com semente:
`capibr.core.use_source(random.Random(42).randint)`.

## O CNPJ alfanumérico

A partir de julho de 2026 a Receita Federal passa a emitir CNPJs com letras: as 12 primeiras
posições (raiz e ordem) aceitam `0-9` e `A-Z`, e as 2 últimas (os dígitos verificadores)
continuam sendo números. Os CNPJs numéricos já emitidos continuam valendo. O cálculo do dígito
verificador é o mesmo módulo 11 de sempre, com cada caractere valendo o seu código ASCII menos
48: `0` a `9` valem 0 a 9 e `A` a `Z` valem 17 a 42.

Letras minúsculas de `a` a `z` são aceitas e convertidas para maiúsculas (`strip()` e
`normalized` já vêm em maiúsculas); outras letras, como `é`, ficam como estão e dão
`invalid_format`.

## Licença

[MIT](https://github.com/capibr/br/blob/main/packages/python/cnpj/LICENSE) · Parte da
[Capibr](https://github.com/capibr), ferramentas abertas para o que só existe no Brasil.
