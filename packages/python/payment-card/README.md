<p align="center">
  <a href="https://capibr.github.io/bibliotecas/payment-card"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="96" alt="Capi, a capivara da Capibr"></a>
</p>

<h1 align="center">capibr-payment-card</h1>

<p align="center">
  <strong>Validação, formatação e geração de número de cartão de pagamento para Python.</strong><br>
  Offline, sem dependências de terceiros e com a mesma API em TypeScript, PHP e Java.
</p>

<p align="center">
  <a href="https://pypi.org/project/capibr-payment-card/"><img src="https://img.shields.io/pypi/v/capibr-payment-card?style=flat-square&color=1F9D55&label=pypi" alt="Versão no PyPI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/capibr/br/ci.yml?branch=main&style=flat-square&label=CI" alt="CI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/badge/cobertura-100%25-1F9D55?style=flat-square" alt="Cobertura 100%"></a>
  <a href="https://www.python.org"><img src="https://img.shields.io/pypi/pyversions/capibr-payment-card?style=flat-square&color=15402A" alt="Python"></a>
  <a href="https://github.com/capibr/br/blob/main/packages/python/payment-card/LICENSE"><img src="https://img.shields.io/badge/licen%C3%A7a-MIT-0E2A1B?style=flat-square" alt="Licença MIT"></a>
</p>

<p align="center">
  <a href="https://capibr.github.io/bibliotecas/payment-card"><b>Documentação</b></a> ·
  <a href="https://capibr.github.io/ferramentas/#payment-card">Testar no navegador</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/js/payment-card">TypeScript</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/php/payment-card">PHP</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/java/payment-card">Java</a>
</p>

<br>

Confere o tamanho (8 a 19 dígitos, como na ISO/IEC 7812) e o dígito verificador pelo algoritmo de
Luhn, e tenta identificar a bandeira pelo BIN (Visa, Mastercard, American Express, Elo e Hipercard).
Não diz se o cartão existe, está ativo ou tem limite.

## Instalação

```sh
pip install capibr-payment-card
```

Python 3.10 ou mais recente. Sem dependências além de
[`capibr-core`](https://github.com/capibr/br/tree/main/packages/python/core). O pacote traz tipos
(`py.typed`).

## Uso

```python
from capibr import payment_card

payment_card.is_valid("4111 1111 1111 1111")   # True
payment_card.is_valid("4111 1111 1111 1112")   # False
payment_card.format("378282246310005")         # '3782 822463 10005'
payment_card.strip("4111-1111-1111-1111")      # '4111111111111111'
payment_card.generate()                        # um número Visa de teste, sem espaços
payment_card.generate("elo", formatted=True)   # um número Elo de teste, agrupado

payment_card.validate("5555555555554444").meta.brand  # 'mastercard'
```

Com o objeto você tem listas de permissão e de bloqueio e a versão que lança exceção:

```python
from capibr.payment_card import PaymentCard, ValidationError

PaymentCard("4111111111111111").deny_list(["4111 1111 1111 1111"]).validate().reason  # ReasonCode.DENIED

try:
    PaymentCard("0000 0000 0000 0000").validate_or_fail()
except ValidationError as e:
    e.reason  # ReasonCode.KNOWN_INVALID
```

As listas comparam só os dígitos. A lista de permissão vence tudo, inclusive o dígito verificador, e
um valor aceito por ela não traz `meta`. O tipo `CardBrand` (um `Literal` com `'visa'`,
`'mastercard'`, `'amex'`, `'elo'` e `'hipercard'`) também é exportado.

## API

| Python                                    | TypeScript           | O que faz                                                                                    |
| ----------------------------------------- | -------------------- | -------------------------------------------------------------------------------------------- |
| `is_valid(v)`                             | `isValid(v)`         | `True` quando tem de 8 a 19 dígitos e passa no Luhn, com ou sem separadores                  |
| `validate(v)`                             | `validate(v)`        | `ValidationResult` com `valid`, `reason`, `normalized` e `meta` (a bandeira em `meta.brand`) |
| `format(v)`                               | `format(v)`          | Agrupa os dígitos como no cartão; o que não tem de 12 a 19 dígitos volta sem espaços         |
| `strip(v)`                                | `strip(v)`           | Tira tudo o que não é dígito                                                                 |
| `generate(brand="visa", formatted=False)` | `generate(b, f)`     | Um número de teste da bandeira pedida                                                        |
| `PaymentCard(v)`                          | `new PaymentCard(v)` | Mesmo comportamento, com `allow_list()`, `deny_list()`, `validate_or_fail()` e `raw()`       |

### Motivos de rejeição

Os valores de `ReasonCode`, na ordem em que são verificados (as listas vêm antes do cálculo):

| `reason`          | Quando                                                           |
| ----------------- | ---------------------------------------------------------------- |
| `invalid_format`  | O valor não é `str` (por exemplo `None`)                         |
| `denied`          | O valor está na lista de bloqueio                                |
| `wrong_length`    | Sobram menos de 8 ou mais de 19 dígitos depois de tirar o resto  |
| `known_invalid`   | Todos os dígitos são iguais (`0000 0000 0000 0000`, por exemplo) |
| `bad_check_digit` | O número não passa no algoritmo de Luhn                          |

`generate(brand="visa", formatted=False)` gera números de teste da bandeira pedida (`visa`,
`mastercard`, `amex`, `elo` ou `hipercard`), que passam no Luhn e são reconhecidos como dessa
bandeira, mas não são cartões reais. Uma bandeira desconhecida lança `ValueError`. Para uma
sequência repetível, passe uma fonte com semente:
`capibr.core.use_source(random.Random(42).randint)`.

## Bandeira

`meta.brand` vem do começo do número (o BIN), testado nesta ordem: Elo e Hipercard antes, porque
alguns dos seus BINs começam com 4, 5 ou 6 e seriam lidos como Visa ou Mastercard.

| `meta.brand` | BINs                                                                                                        |
| ------------ | ----------------------------------------------------------------------------------------------------------- |
| `elo`        | BINs e faixas da Elo, como `401178`, `504175`, `506699` a `506778`, `509xxx`, `636368`, `6500xx` a `6550xx` |
| `hipercard`  | `384100`, `384140`, `384160`, `606282`, `637095`, `637568`, `637599`, `637609`, `637612`                    |
| `amex`       | Começa com `34` ou `37`                                                                                     |
| `visa`       | Começa com `4`                                                                                              |
| `mastercard` | De `51` a `55` e de `2221` a `2720`                                                                         |
| `None`       | Nenhuma das anteriores (Diners, Discover, JCB e outras)                                                     |

A bandeira é uma estimativa: as faixas mudam quando os emissores mudam, então não use `meta.brand`
para autorizar um pagamento.

`meta.brand` sai só do prefixo (o BIN): o tamanho do número não é conferido contra a bandeira. Um
número de 8 a 19 dígitos que passa no Luhn é válido seja qual for a bandeira, então
`3400000000000000` (16 dígitos) vem como `amex`, embora os cartões American Express tenham 15, e
`4111111111119` (13 dígitos) vem como `visa`.

## Formato

`format()` agrupa os dígitos como no cartão impresso: `4-6-5` para American Express (15 dígitos,
`34` ou `37`), `4-6-4` para Diners Club (14 dígitos, `30`, `36` ou `38`) e grupos de quatro para os
demais de 12 a 19 dígitos. Com menos de 12 ou mais de 19 dígitos, devolve só os dígitos.

## Licença

[MIT](https://github.com/capibr/br/blob/main/packages/python/payment-card/LICENSE) · Parte da
[Capibr](https://github.com/capibr), ferramentas abertas para o que só existe no Brasil.
