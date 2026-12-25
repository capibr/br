<p align="center">
  <a href="https://capibr.github.io/bibliotecas/cnh"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="96" alt="Capi, a capivara da Capibr"></a>
</p>

<h1 align="center">capibr-cnh</h1>

<p align="center">
  <strong>Validação e geração do número de registro da CNH para Python.</strong><br>
  Offline, sem dependências de terceiros e com a mesma API em TypeScript, PHP e Java.
</p>

<p align="center">
  <a href="https://pypi.org/project/capibr-cnh/"><img src="https://img.shields.io/pypi/v/capibr-cnh?style=flat-square&color=1F9D55&label=pypi" alt="Versão no PyPI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/capibr/br/ci.yml?branch=main&style=flat-square&label=CI" alt="CI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/badge/cobertura-100%25-1F9D55?style=flat-square" alt="Cobertura 100%"></a>
  <a href="https://www.python.org"><img src="https://img.shields.io/pypi/pyversions/capibr-cnh?style=flat-square&color=15402A" alt="Python"></a>
  <a href="https://github.com/capibr/br/blob/main/packages/python/cnh/LICENSE"><img src="https://img.shields.io/badge/licen%C3%A7a-MIT-0E2A1B?style=flat-square" alt="Licença MIT"></a>
</p>

<p align="center">
  <a href="https://capibr.github.io/bibliotecas/cnh"><b>Documentação</b></a> ·
  <a href="https://capibr.github.io/ferramentas/#cnh">Testar no navegador</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/js/cnh">TypeScript</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/php/cnh">PHP</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/java/cnh">Java</a>
</p>

<br>

Confere o tamanho (11 dígitos), as sequências reservadas (`11111111111`) e os dois dígitos
verificadores (módulo 11).

## Instalação

```sh
pip install capibr-cnh
```

Python 3.10 ou mais recente. Sem dependências além de
[`capibr-core`](https://github.com/capibr/br/tree/main/packages/python/core). O pacote traz tipos
(`py.typed`).

## Uso

```python
from capibr import cnh

cnh.is_valid("225.227.915-08")   # True
cnh.is_valid("225.227.915-09")   # False
cnh.format("225.227.915-08")     # '22522791508' (a CNH não tem máscara)
cnh.strip("225.227.915-08")      # '22522791508'
cnh.generate()                   # um número de CNH válido

result = cnh.validate("225.227.915-09")
result.valid                     # False
result.reason                    # ReasonCode.BAD_CHECK_DIGIT (igual a 'bad_check_digit')
result.normalized                # '22522791509'
```

Com o objeto você tem listas de permissão e de bloqueio e a versão que lança exceção:

```python
from capibr.cnh import Cnh, ValidationError

Cnh("225.227.915-08").deny_list(["22522791508"]).validate().reason  # ReasonCode.DENIED
Cnh("11111111111").allow_list(["11111111111"]).is_valid()           # True

try:
    Cnh("11111111111").validate_or_fail()
except ValidationError as e:
    e.reason  # ReasonCode.KNOWN_INVALID
```

As listas comparam sem separadores: `'225.227.915-08'` e `'22522791508'` são o mesmo valor. A lista
de permissão vence tudo, inclusive o dígito verificador.

## API

| Python        | TypeScript    | O que faz                                                                              |
| ------------- | ------------- | -------------------------------------------------------------------------------------- |
| `is_valid(v)` | `isValid(v)`  | `True` quando é um número de CNH válido, com ou sem separadores                        |
| `validate(v)` | `validate(v)` | `ValidationResult` com `valid`, `reason`, `normalized` e `meta`                        |
| `format(v)`   | `format(v)`   | A CNH não tem máscara: devolve só os dígitos                                           |
| `strip(v)`    | `strip(v)`    | Tira tudo o que não é dígito                                                           |
| `generate()`  | `generate()`  | Um número de CNH válido e aleatório, para dados de teste                               |
| `Cnh(v)`      | `new Cnh(v)`  | Mesmo comportamento, com `allow_list()`, `deny_list()`, `validate_or_fail()` e `raw()` |

### Motivos de rejeição

Os valores de `ReasonCode`, na ordem em que são verificados (as listas vêm antes do cálculo):

| `reason`          | Quando                                                   |
| ----------------- | -------------------------------------------------------- |
| `invalid_format`  | O valor não é `str` (por exemplo `None`)                 |
| `denied`          | O valor está na lista de bloqueio                        |
| `wrong_length`    | Não sobram 11 dígitos depois de tirar o resto            |
| `known_invalid`   | Os 11 dígitos são iguais (`00000000000` a `99999999999`) |
| `bad_check_digit` | Os dígitos verificadores não batem                       |

Os dígitos verificadores saem dos 9 primeiros dígitos. O primeiro é a soma com pesos de 9 a 1,
módulo 11; o segundo, a soma com pesos de 1 a 9, módulo 11. Quando o primeiro dá 10, ele vira 0 e o
segundo perde 2 (somando 11 se ficar negativo); um segundo dígito 10 vira 0.

`generate()` serve para dados de teste: os números passam na validação, mas são aleatórios e podem
coincidir com a CNH de uma pessoa real. Para uma sequência repetível, passe uma fonte com semente:
`capibr.core.use_source(random.Random(42).randint)`.

## Licença

[MIT](https://github.com/capibr/br/blob/main/packages/python/cnh/LICENSE) · Parte da
[Capibr](https://github.com/capibr), ferramentas abertas para o que só existe no Brasil.
