<p align="center"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="72" alt="Capibr"></p>

# capibr-renavam

Validação e geração de RENAVAM (Registro Nacional de Veículos Automotores) para Python. Funciona
offline: confere o tamanho (11 dígitos), as sequências reservadas (`11111111111`) e o dígito
verificador (módulo 11). A mesma API existe em TypeScript
([`@capibr/renavam`](https://github.com/capibr/br/tree/main/packages/js/renavam)), em PHP
([`capibr/renavam`](https://github.com/capibr/br/tree/main/packages/php/renavam)) e em Java
([`capibr-renavam`](https://github.com/capibr/br/tree/main/packages/java/renavam)).

**Documentação completa: [capibr.github.io/bibliotecas/renavam](https://capibr.github.io/bibliotecas/renavam)**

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

Motivos de rejeição (`ReasonCode`), na ordem em que são verificados (as listas vêm antes do
cálculo):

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

[MIT](https://github.com/capibr/br/blob/main/packages/python/renavam/LICENSE)
