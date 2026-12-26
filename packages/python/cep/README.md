<p align="center">
  <a href="https://capibr.github.io/bibliotecas/cep"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="96" alt="Capi, a capivara da Capibr"></a>
</p>

<h1 align="center">capibr-cep</h1>

<p align="center">
  <strong>Validação, formatação e geração de CEP para Python.</strong><br>
  Offline, sem dependências de terceiros e com a mesma API em TypeScript, PHP e Java.
</p>

<p align="center">
  <a href="https://pypi.org/project/capibr-cep/"><img src="https://img.shields.io/pypi/v/capibr-cep?style=flat-square&color=1F9D55&label=pypi" alt="Versão no PyPI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/capibr/br/ci.yml?branch=main&style=flat-square&label=CI" alt="CI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/badge/cobertura-100%25-1F9D55?style=flat-square" alt="Cobertura 100%"></a>
  <a href="https://www.python.org"><img src="https://img.shields.io/pypi/pyversions/capibr-cep?style=flat-square&color=15402A" alt="Python"></a>
  <a href="https://github.com/capibr/br/blob/main/packages/python/cep/LICENSE"><img src="https://img.shields.io/badge/licen%C3%A7a-MIT-0E2A1B?style=flat-square" alt="Licença MIT"></a>
</p>

<p align="center">
  <a href="https://capibr.github.io/bibliotecas/cep"><b>Documentação</b></a> ·
  <a href="https://capibr.github.io/ferramentas/#cep">Testar no navegador</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/js/cep">TypeScript</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/php/cep">PHP</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/java/cep">Java</a>
</p>

<br>

Confere só o formato: um CEP é válido quando sobram exatamente 8 dígitos depois de tirar o resto. O
CEP não tem dígito verificador, e a faixa (estado, cidade, logradouro) fica com a sua aplicação,
porque os Correios podem criar faixas novas a qualquer momento.

## Instalação

```sh
pip install capibr-cep
```

Python 3.10 ou mais recente. Sem dependências além de
[`capibr-core`](https://github.com/capibr/br/tree/main/packages/python/core). O pacote traz
tipos (`py.typed`).

## Uso

```python
from capibr import cep

cep.is_valid("78000-000")        # True
cep.is_valid("78000-00")         # False
cep.format("78000000")           # '78000-000'
cep.strip("78.000-000")          # '78000000'
cep.generate()                   # um CEP válido, sem máscara
cep.generate(formatted=True)     # um CEP válido, com máscara

result = cep.validate("78000-00")
result.valid                     # False
result.reason                    # ReasonCode.WRONG_LENGTH (igual a 'wrong_length')
result.normalized                # '7800000'
```

Com o objeto você tem listas de permissão e de bloqueio e a versão que lança exceção:

```python
from capibr.cep import Cep, ValidationError

Cep("78000-000").deny_list(["78000000"]).validate().reason  # ReasonCode.DENIED
Cep("123").allow_list(["123"]).is_valid()                   # True

try:
    Cep("78000-00").validate_or_fail()
except ValidationError as e:
    e.reason  # ReasonCode.WRONG_LENGTH
```

As listas comparam sem máscara: `'78000-000'` e `'78000000'` são o mesmo valor. A lista de
permissão vence tudo, inclusive o tamanho.

## API

| Python                      | TypeScript    | O que faz                                                                              |
| --------------------------- | ------------- | -------------------------------------------------------------------------------------- |
| `is_valid(v)`               | `isValid(v)`  | `True` quando é um CEP válido, com ou sem máscara                                      |
| `validate(v)`               | `validate(v)` | `ValidationResult` com `valid`, `reason`, `normalized` e `meta`                        |
| `format(v)`                 | `format(v)`   | Aplica a máscara `00000-000`; o que não cabe na máscara volta só sem os separadores    |
| `strip(v)`                  | `strip(v)`    | Tira tudo o que não é dígito                                                           |
| `generate(formatted=False)` | `generate(f)` | Um CEP aleatório de 8 dígitos, para dados de teste                                     |
| `Cep(v)`                    | `new Cep(v)`  | Mesmo comportamento, com `allow_list()`, `deny_list()`, `validate_or_fail()` e `raw()` |

### Motivos de rejeição

Os valores de `ReasonCode`, na ordem em que são verificados (as listas vêm antes do tamanho):

| `reason`         | Quando                                       |
| ---------------- | -------------------------------------------- |
| `invalid_format` | O valor não é `str` (por exemplo `None`)     |
| `denied`         | O valor está na lista de bloqueio            |
| `wrong_length`   | Não sobram 8 dígitos depois de tirar o resto |

O CEP não traz `meta`: o resultado sempre tem `meta` igual a `None`. Só os dígitos de `0` a `9`
contam; dígitos de outros alfabetos (como `７` ou `٧`) são descartados como qualquer outro
caractere.

`generate()` serve para dados de teste: os números passam na validação, mas são aleatórios e
podem não existir nos Correios. Para uma sequência repetível, passe uma fonte com semente:
`capibr.core.use_source(random.Random(42).randint)`.

## Licença

[MIT](https://github.com/capibr/br/blob/main/packages/python/cep/LICENSE) · Parte da
[Capibr](https://github.com/capibr), ferramentas abertas para o que só existe no Brasil.
