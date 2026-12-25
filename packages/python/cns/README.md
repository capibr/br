<p align="center"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="72" alt="Capibr"></p>

# capibr-cns

Validação, formatação e geração de CNS (Cartão Nacional de Saúde, o cartão do SUS) para Python.
Funciona offline e segue a rotina de validação do Ministério da Saúde: o cartão definitivo (começa
com 1 ou 2) é montado a partir de um PIS, e o provisório (começa com 7, 8 ou 9) precisa ter a soma
ponderada divisível por 11. A mesma API existe em TypeScript
([`@capibr/cns`](https://github.com/capibr/br/tree/main/packages/js/cns)), em PHP
([`capibr/cns`](https://github.com/capibr/br/tree/main/packages/php/cns)) e em Java
([`capibr-cns`](https://github.com/capibr/br/tree/main/packages/java/cns)).

**Documentação completa: [capibr.github.io/bibliotecas/cns](https://capibr.github.io/bibliotecas/cns)**

## Instalação

```sh
pip install capibr-cns
```

Python 3.10 ou mais recente. Sem dependências além de
[`capibr-core`](https://github.com/capibr/br/tree/main/packages/python/core). O pacote traz tipos
(`py.typed`).

## Uso

```python
from capibr import cns

cns.is_valid("700 0000 0000 0005")   # True
cns.is_valid("700000000000004")      # False
cns.format("700000000000005")        # '700 0000 0000 0005'
cns.strip("700 0000 0000 0005")      # '700000000000005'
cns.generate()                       # um CNS provisório válido, sem máscara
cns.generate(formatted=True)         # um CNS provisório válido, com máscara

result = cns.validate("700000000000004")
result.valid                         # False
result.reason                        # ReasonCode.BAD_CHECK_DIGIT (igual a 'bad_check_digit')

cns.validate("100 0000 0006 0018").meta.type  # 'definitive'
```

Com o objeto você tem listas de permissão e de bloqueio e a versão que lança exceção:

```python
from capibr.cns import Cns, ValidationError

Cns("700000000000005").deny_list(["700 0000 0000 0005"]).validate().reason  # ReasonCode.DENIED
Cns("300000000000000").allow_list(["300000000000000"]).is_valid()           # True

try:
    Cns("300000000000000").validate_or_fail()
except ValidationError as e:
    e.reason  # ReasonCode.INVALID_FORMAT
```

As listas comparam sem máscara: `'700 0000 0000 0005'` e `'700000000000005'` são o mesmo valor. A
lista de permissão vence tudo, inclusive o dígito verificador, e um valor aceito por ela não traz
`meta`.

## API

| Python                      | TypeScript    | O que faz                                                                                    |
| --------------------------- | ------------- | -------------------------------------------------------------------------------------------- |
| `is_valid(v)`               | `isValid(v)`  | `True` quando é um CNS válido, com ou sem separadores                                        |
| `validate(v)`               | `validate(v)` | `ValidationResult` com `valid`, `reason`, `normalized` e `meta`                              |
| `format(v)`                 | `format(v)`   | Aplica a máscara `000 0000 0000 0000`; o que não cabe na máscara volta só sem os separadores |
| `strip(v)`                  | `strip(v)`    | Tira tudo o que não é dígito                                                                 |
| `generate(formatted=False)` | `generate(f)` | Um CNS provisório válido e aleatório, para dados de teste                                    |
| `Cns(v)`                    | `new Cns(v)`  | Mesmo comportamento, com `allow_list()`, `deny_list()`, `validate_or_fail()` e `raw()`       |

Motivos de rejeição (`ReasonCode`), na ordem em que são verificados (as listas vêm antes do
cálculo):

| `reason`          | Quando                                                              |
| ----------------- | ------------------------------------------------------------------- |
| `invalid_format`  | O valor não é `str` (antes de tudo)                                 |
| `denied`          | O valor está na lista de bloqueio                                   |
| `wrong_length`    | Não sobram 15 dígitos depois de tirar o resto                       |
| `invalid_format`  | Com 15 dígitos, o primeiro não é 1, 2, 7, 8 nem 9                   |
| `bad_check_digit` | A soma ou os dígitos finais não batem com a regra do tipo de cartão |

`meta.type` traz o tipo do cartão pelo primeiro dígito:

| 1º dígito | `meta.type`   | Regra                                                                                     |
| --------- | ------------- | ----------------------------------------------------------------------------------------- |
| 1 ou 2    | `definitive`  | PIS nos 11 primeiros dígitos (pesos 15 a 5), depois `000` e o dígito, ou `001` e o dígito |
| 7, 8 ou 9 | `provisional` | A soma de cada dígito vezes o peso (15 a 1) é divisível por 11                            |

`generate()` gera só cartões provisórios e serve para dados de teste: os números passam na
validação, mas são aleatórios e podem coincidir com o cartão de uma pessoa real. Para uma sequência
repetível, passe uma fonte com semente: `capibr.core.use_source(random.Random(42).randint)`.

## Licença

[MIT](https://github.com/capibr/br/blob/main/packages/python/cns/LICENSE)
