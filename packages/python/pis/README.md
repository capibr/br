<p align="center"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="72" alt="Capibr"></p>

# capibr-pis

Validação, formatação e geração de PIS/PASEP (Programa de Integração Social) para Python. O mesmo
número serve de NIT e NIS, então o pacote valida todos eles. Funciona offline: confere o tamanho, as
sequências reservadas (`111.11111.11-1`) e o dígito verificador (módulo 11 com pesos 3, 2, 9, 8, 7,
6, 5, 4, 3 e 2). A mesma API existe em TypeScript
([`@capibr/pis`](https://github.com/capibr/br/tree/main/packages/js/pis)), em PHP
([`capibr/pis`](https://github.com/capibr/br/tree/main/packages/php/pis)) e em Java
([`capibr-pis`](https://github.com/capibr/br/tree/main/packages/java/pis)).

**Documentação completa: [capibr.github.io/bibliotecas/pis](https://capibr.github.io/bibliotecas/pis)**

## Instalação

```sh
pip install capibr-pis
```

Python 3.10 ou mais recente. Sem dependências além de
[`capibr-core`](https://github.com/capibr/br/tree/main/packages/python/core). O pacote traz tipos
(`py.typed`).

## Uso

```python
from capibr import pis

pis.is_valid("329.95061.58-9")   # True
pis.is_valid("329.95061.58-0")   # False
pis.format("32995061589")        # '329.95061.58-9'
pis.strip("329.95061.58-9")      # '32995061589'
pis.generate()                   # um PIS válido, sem máscara
pis.generate(formatted=True)     # um PIS válido, com máscara

result = pis.validate("329.95061.58-0")
result.valid                     # False
result.reason                    # ReasonCode.BAD_CHECK_DIGIT (igual a 'bad_check_digit')
result.normalized                # '32995061580'
```

Com o objeto você tem listas de permissão e de bloqueio e a versão que lança exceção:

```python
from capibr.pis import Pis, ValidationError

Pis("329.95061.58-9").deny_list(["32995061589"]).validate().reason  # ReasonCode.DENIED
Pis("111.11111.11-1").allow_list(["11111111111"]).is_valid()        # True

try:
    Pis("111.11111.11-1").validate_or_fail()
except ValidationError as e:
    e.reason  # ReasonCode.KNOWN_INVALID
```

As listas comparam sem máscara: `'329.95061.58-9'` e `'32995061589'` são o mesmo valor. A lista de
permissão vence tudo, inclusive o dígito verificador.

## API

| Python                      | TypeScript    | O que faz                                                                                |
| --------------------------- | ------------- | ---------------------------------------------------------------------------------------- |
| `is_valid(v)`               | `isValid(v)`  | `True` quando é um PIS/PASEP/NIT válido, com ou sem separadores                          |
| `validate(v)`               | `validate(v)` | `ValidationResult` com `valid`, `reason`, `normalized` e `meta`                          |
| `format(v)`                 | `format(v)`   | Aplica a máscara `000.00000.00-0`; o que não cabe na máscara volta só sem os separadores |
| `strip(v)`                  | `strip(v)`    | Tira tudo o que não é dígito                                                             |
| `generate(formatted=False)` | `generate(f)` | Um PIS válido e aleatório, para dados de teste                                           |
| `Pis(v)`                    | `new Pis(v)`  | Mesmo comportamento, com `allow_list()`, `deny_list()`, `validate_or_fail()` e `raw()`   |

Motivos de rejeição (`ReasonCode`), na ordem em que são verificados (as listas vêm antes do
cálculo):

| `reason`          | Quando                                                         |
| ----------------- | -------------------------------------------------------------- |
| `invalid_format`  | O valor não é `str` (por exemplo `None`)                       |
| `denied`          | O valor está na lista de bloqueio                              |
| `wrong_length`    | Não sobram 11 dígitos depois de tirar o resto                  |
| `known_invalid`   | Os 11 dígitos são iguais (`000.00000.00-0` a `999.99999.99-9`) |
| `bad_check_digit` | O dígito verificador não bate                                  |

O dígito verificador é 11 menos o resto da soma ponderada por 11; quando dá 10 ou 11, vira 0.

`generate()` serve para dados de teste: os números passam na validação, mas são aleatórios e podem
coincidir com o PIS de uma pessoa real. Para uma sequência repetível, passe uma fonte com semente:
`capibr.core.use_source(random.Random(42).randint)`.

## Licença

[MIT](https://github.com/capibr/br/blob/main/packages/python/pis/LICENSE)
