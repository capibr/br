<p align="center">
  <a href="https://capibr.github.io/bibliotecas/core"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="96" alt="Capi, a capivara da Capibr"></a>
</p>

<h1 align="center">capibr-core</h1>

<p align="center">
  <strong>Base compartilhada dos pacotes Capibr para Python.</strong><br>
  Offline, sem dependências de terceiros e com a mesma base em TypeScript, PHP e Java.
</p>

<p align="center">
  <a href="https://pypi.org/project/capibr-core/"><img src="https://img.shields.io/pypi/v/capibr-core?style=flat-square&color=1F9D55&label=pypi" alt="Versão no PyPI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/capibr/br/ci.yml?branch=main&style=flat-square&label=CI" alt="CI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/badge/cobertura-100%25-1F9D55?style=flat-square" alt="Cobertura 100%"></a>
  <a href="https://www.python.org"><img src="https://img.shields.io/pypi/pyversions/capibr-core?style=flat-square&color=15402A" alt="Python"></a>
  <a href="https://github.com/capibr/br/blob/main/packages/python/core/LICENSE"><img src="https://img.shields.io/badge/licen%C3%A7a-MIT-0E2A1B?style=flat-square" alt="Licença MIT"></a>
</p>

<p align="center">
  <a href="https://capibr.github.io/bibliotecas/core"><b>Documentação</b></a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/js/core">TypeScript</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/php/core">PHP</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/java/core">Java</a>
</p>

<br>

Você só precisa dela diretamente para escrever um validador novo; os pacotes de documento (como
[`capibr-cpf`](https://github.com/capibr/br/tree/main/packages/python/cpf)) já a instalam como
dependência.

## Instalação

```sh
pip install capibr-core
```

Python 3.10 ou mais recente, sem dependências. O pacote traz tipos (`py.typed`).

## Uso

Um validador estende `AbstractValidatableDocument` e implementa `_do_validate()`, que devolve
`None` quando o valor é válido ou o `ReasonCode` que se aplica:

```python
from capibr.core import AbstractValidatableDocument, ReasonCode


class LicensePlate(AbstractValidatableDocument):
    def _document_name(self) -> str:
        return "license-plate"

    def _do_validate(self) -> ReasonCode | None:
        return None if len(self.strip()) == 7 else ReasonCode.WRONG_LENGTH


LicensePlate("ABC-1234").validate().reason  # ReasonCode.WRONG_LENGTH
```

A classe base cuida das listas de permissão e de bloqueio, de `is_valid()`, de
`validate_or_fail()` e da montagem do resultado.

## API

Tudo em `capibr.core`:

| Nome                          | O que é                                                                                                                                       |
| ----------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------- |
| `AbstractValidatableDocument` | Base dos validadores: `validate()`, `is_valid()`, `validate_or_fail()`, `allow_list()`, `deny_list()`, `raw()`, `strip()`, `format()`         |
| `ValidatableDocument`         | O contrato (um `Protocol`) que a classe base cumpre                                                                                           |
| `ReasonCode`                  | Enum (`str`) dos códigos de motivo: `invalid_format`, `wrong_length`, `bad_check_digit`, `unknown_uf`, `known_invalid`, `denied`              |
| `ValidationResult`            | `valid`, `reason`, `normalized` e `meta`, imutável; `to_dict()` devolve o mesmo formato do objeto do TypeScript                               |
| `DocumentMeta`                | Os metadados (`uf`, `type`, `brand`, `key_type`, `is_head_office`, `is_alphanumeric`, `pattern`); `to_dict()` usa as chaves `keyType` e afins |
| `ValidationError`             | Lançada por `validate_or_fail()`, com `document`, `reason` e `normalized`; também exportada como `ValidationException`                        |
| `random_int`, `random_digits` | Números aleatórios para os geradores de documentos de teste                                                                                   |
| `normalize_uf`, `UFS`         | A regra de UF de todos os pacotes (abaixo) e as 27 siglas em ordem alfabética                                                                 |
| `use_source`                  | Troca a fonte dos números; `use_source(random.Random(42).randint)` deixa a geração repetível, `use_source(None)` volta ao padrão              |

O que uma subclasse pode sobrescrever: `_do_validate()` e `_document_name()` (obrigatórios),
`_extract_meta()`, `_sanitize()` (por padrão tira tudo o que não é dígito de 0 a 9) e `_mask()`
(por padrão não aplica máscara).

`normalize_uf(value)` lê a sigla de um estado como todo pacote que recebe uma UF (`ie`, `holidays`,
`business-days`, `ddd`, `rg`, `ibge`, `fake-data`): tira das pontas só espaço, tabulação, quebra de
linha, retorno de carro, NUL e tabulação vertical (o que o `trim()` do PHP tira), põe em maiúscula
só as letras ASCII e exige uma das 27 UFs; devolve a sigla, ou `None` quando o valor não indica
estado. Assim `' sp '` vale `'SP'`, mas `'S P'`, uma sigla com espaço sem quebra (U+00A0) e `'ＳＰ'`
(letras de largura total) não valem. `holidays` não depende do core e repete a mesma regra.

Um valor que não é `str` (`None`, um número) não lança exceção: `validate()` devolve
`invalid_format`, como no pacote TypeScript.

## Licença

[MIT](https://github.com/capibr/br/blob/main/packages/python/core/LICENSE) · Parte da
[Capibr](https://github.com/capibr), ferramentas abertas para o que só existe no Brasil.
