<p align="center"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="72" alt="Capibr"></p>

# capibr-core

Base compartilhada dos pacotes Capibr para Python. Você só precisa dela diretamente para escrever um
validador novo; os pacotes de documento (como
[`capibr-cpf`](https://github.com/capibr/br/tree/main/packages/python/cpf)) já a instalam como
dependência. A mesma base existe em TypeScript
([`@capibr/core`](https://github.com/capibr/br/tree/main/packages/js/core)), em PHP
([`capibr/core`](https://github.com/capibr/br/tree/main/packages/php/core)) e em Java
([`capibr-core`](https://github.com/capibr/br/tree/main/packages/java/core)).

**Documentação completa: [capibr.github.io/bibliotecas/core](https://capibr.github.io/bibliotecas/core)**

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

[MIT](https://github.com/capibr/br/blob/main/packages/python/core/LICENSE)
