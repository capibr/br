<p align="center">
  <a href="https://capibr.github.io/bibliotecas/phone"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="96" alt="Capi, a capivara da Capibr"></a>
</p>

<h1 align="center">capibr-phone</h1>

<p align="center">
  <strong>Validação, formatação e geração de telefones, pelas regras da Anatel, para Python.</strong><br>
  Offline, sem dependências de terceiros e com a mesma API em TypeScript, PHP e Java.
</p>

<p align="center">
  <a href="https://pypi.org/project/capibr-phone/"><img src="https://img.shields.io/pypi/v/capibr-phone?style=flat-square&color=1F9D55&label=pypi" alt="Versão no PyPI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/capibr/br/ci.yml?branch=main&style=flat-square&label=CI" alt="CI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/badge/cobertura-100%25-1F9D55?style=flat-square" alt="Cobertura 100%"></a>
  <a href="https://www.python.org"><img src="https://img.shields.io/pypi/pyversions/capibr-phone?style=flat-square&color=15402A" alt="Python"></a>
  <a href="https://github.com/capibr/br/blob/main/packages/python/phone/LICENSE"><img src="https://img.shields.io/badge/licen%C3%A7a-MIT-0E2A1B?style=flat-square" alt="Licença MIT"></a>
</p>

<p align="center">
  <a href="https://capibr.github.io/bibliotecas/phone"><b>Documentação</b></a> ·
  <a href="https://capibr.github.io/ferramentas/#phone">Testar no navegador</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/js/phone">TypeScript</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/php/phone">PHP</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/java/phone">Java</a>
</p>

<br>

Cobre fixo, celular, satélite, os números não geográficos (0300, 0303, 0500, 0800 e 0900) e os
códigos de serviços de utilidade pública e de emergência (190, 192, 193 e outros), pelo plano de
numeração da Anatel. Informa o tipo, o DDD e a UF.

## Instalação

```sh
pip install capibr-phone
```

Python 3.10 ou mais recente. Depende de
[`capibr-core`](https://github.com/capibr/br/tree/main/packages/python/core) e
[`capibr-ddd`](https://github.com/capibr/br/tree/main/packages/python/ddd). O pacote
traz tipos (`py.typed`).

## Uso

```python
from capibr import phone

phone.is_valid("+55 (11) 98765-4321")  # True
phone.format("11987654321")  # '(11) 98765-4321'
phone.format_e164("(11) 2345-6789")  # '+551123456789'
phone.info("0800 123 4567")  # PhoneInfo(type='toll_free', ddd=None, uf=None)
phone.validate("(52) 3333-4444").reason  # ReasonCode.UNKNOWN_UF
phone.generate("landline", "61", formatted=True)  # um fixo de Brasília, com máscara
```

## API

| Python                                                     | TypeScript                       | O que faz                                                                    |
| ---------------------------------------------------------- | -------------------------------- | ---------------------------------------------------------------------------- |
| `is_valid(v)`                                              | `isValid(v)`                     | `True` quando é um número válido                                             |
| `validate(v)`                                              | `validate(v)`                    | `ValidationResult`; `meta` traz `type` e `uf`                                |
| `info(v)`                                                  | `info(v)`                        | `PhoneInfo` com `type`, `ddd` e `uf`, ou `None`                              |
| `format(v)`                                                | `format(v)`                      | `(11) 2345-6789`, `(11) 98765-4321`, `0800 123 4567`                         |
| `format_e164(v)`                                           | `formatE164(v)`                  | `+5511987654321` para números com DDD                                        |
| `strip(v)`                                                 | `strip(v)`                       | A forma nacional sem separadores, código do país e prefixos                  |
| `generate(phone_type="mobile", ddd=None, formatted=False)` | `generate(type, ddd, formatted)` | Um número válido do tipo, para dados de teste                                |
| `Phone(v)`                                                 | `new Phone(v)`                   | Mesmo comportamento, com `allow_list()`, `deny_list()`, `validate_or_fail()` |

Um DDD fora de vigor em `generate()` lança `ValidationError` (motivo `unknown_uf`), e um tipo
desconhecido lança `ValueError`. A lista de códigos de utilidade pública é gerada de
`packages/js/phone/scripts/public-utility-codes.json`, a mesma fonte do TypeScript e do PHP,
por `python scripts/generate.py`.

## O que é aceito

A entrada pode ter espaços, pontos, hífens e parênteses, o código do país (`+55`, ou `55` na
frente de 10 ou 11 dígitos), o prefixo nacional `0` e o código de seleção de prestadora (`0`
mais dois dígitos de 1 a 9 na frente de 10 ou 11 dígitos). Qualquer outro caractere torna o
número `invalid_format`.

| `type`           | Formato (depois de tirar o resto)                                             |
| ---------------- | ----------------------------------------------------------------------------- |
| `landline`       | DDD + 8 dígitos, o primeiro de 2 a 6                                          |
| `mobile`         | DDD + 9 dígitos, o primeiro 7, 8 ou 9                                         |
| `satellite`      | DDD + 9 dígitos começando com 700 (Serviço Móvel Global por Satélite)         |
| `shared_cost`    | 0300 ou 0303 + 7 dígitos                                                      |
| `donation`       | 0500 + 7 dígitos                                                              |
| `toll_free`      | 0800 + 7 dígitos                                                              |
| `premium_rate`   | 0900 + 7 dígitos                                                              |
| `emergency`      | um código da lista de emergência da Anatel (190, 192, 193, 112, 911 e outros) |
| `public_utility` | um código da lista de utilidade pública da Anatel (156, 102, 1331 e outros)   |

Os intervalos de fixo (2 a 6) e de celular (7 a 9) são os que o regulamento destina; hoje os
celulares começam com 9 e os fixos com 2 a 5, e é isso que `generate()` produz.

### Motivos de rejeição

Na ordem em que são verificados (as listas vêm antes):

| `reason`         | Quando                                                                                                                             |
| ---------------- | ---------------------------------------------------------------------------------------------------------------------------------- |
| `invalid_format` | Sobra um caractere que não é dígito, o primeiro dígito do número não cabe no tipo, ou um código de 3 a 5 dígitos não está na lista |
| `wrong_length`   | O número não tem tamanho de nenhum tipo                                                                                            |
| `unknown_uf`     | O DDD não é um Código Nacional em vigor (20, 52 e outros)                                                                          |

## Fontes

- Anatel, [Resolução nº 749, de 15 de março de 2022](https://informacoes.anatel.gov.br/legislacao/resolucoes/2022/1641-resolucao-749)
  (Regulamento de Numeração dos Serviços de Telecomunicações): art. 10 (prefixo nacional `0`,
  internacional `00`, CSP de dois dígitos), art. 11 (8 dígitos, de 2 a 6: fixo e SCM), art. 12
  (9 dígitos, 7, 8 ou 9: SMP; 700: SMGS), arts. 13 e 14 (códigos de utilidade pública `1XX`,
  designados pela Anatel, com dígitos de extensão), art. 16 (CSP com dígitos de 1 a 9) e
  art. 18 (códigos não geográficos 300, 303, 500, 800 e 900, com 10 dígitos).
- Anatel, [Serviços de Utilidade Pública e de Emergência](https://www.gov.br/anatel/pt-br/regulado/numeracao/codigos-nacionais/servicos-de-utilidade-publica-e-de-emergencia)
  (página atualizada em 22/06/2023): a lista de códigos de emergência e de utilidade pública,
  com as extensões dos códigos 103, 105 e 106. A lista está em
  `scripts/public-utility-codes.json` e `scripts/generate.mjs` gera `src/short-codes.ts`.
- Os DDDs vêm de [`@capibr/ddd`](https://github.com/capibr/br/tree/main/packages/python/ddd), que
  cita as próprias fontes.

## Licença

[MIT](https://github.com/capibr/br/blob/main/packages/python/phone/LICENSE) · Parte da
[Capibr](https://github.com/capibr), ferramentas abertas para o que só existe no Brasil.
