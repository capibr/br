<p align="center">
  <a href="https://capibr.github.io/bibliotecas/pix"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="96" alt="Capi, a capivara da Capibr"></a>
</p>

<h1 align="center">capibr-pix</h1>

<p align="center">
  <strong>Validação e geração de chaves PIX para Python.</strong><br>
  Offline, sem dependências de terceiros e com a mesma API em TypeScript, PHP e Java.
</p>

<p align="center">
  <a href="https://pypi.org/project/capibr-pix/"><img src="https://img.shields.io/pypi/v/capibr-pix?style=flat-square&color=1F9D55&label=pypi" alt="Versão no PyPI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/capibr/br/ci.yml?branch=main&style=flat-square&label=CI" alt="CI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/badge/cobertura-100%25-1F9D55?style=flat-square" alt="Cobertura 100%"></a>
  <a href="https://www.python.org"><img src="https://img.shields.io/pypi/pyversions/capibr-pix?style=flat-square&color=15402A" alt="Python"></a>
  <a href="https://github.com/capibr/br/blob/main/packages/python/pix/LICENSE"><img src="https://img.shields.io/badge/licen%C3%A7a-MIT-0E2A1B?style=flat-square" alt="Licença MIT"></a>
</p>

<p align="center">
  <a href="https://capibr.github.io/bibliotecas/pix"><b>Documentação</b></a> ·
  <a href="https://capibr.github.io/ferramentas/#validador-de-chave-pix">Testar no navegador</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/js/pix">TypeScript</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/php/pix">PHP</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/java/pix">Java</a>
</p>

<br>

Cobre os cinco tipos de chave: CPF, CNPJ, e-mail, telefone e chave aleatória (EVP). Descobre o tipo
da chave pelo formato, confere o dígito verificador das chaves CPF e CNPJ e devolve o tipo em
`meta.key_type`. Não consulta o DICT do Banco Central, então não diz se a chave está cadastrada.

## Instalação

```sh
pip install capibr-pix
```

Python 3.10 ou mais recente. Depende de
[`capibr-core`](https://github.com/capibr/br/tree/main/packages/python/core),
[`capibr-cpf`](https://github.com/capibr/br/tree/main/packages/python/cpf) e
[`capibr-cnpj`](https://github.com/capibr/br/tree/main/packages/python/cnpj). O pacote traz tipos
(`py.typed`).

## Uso

```python
from capibr import pix

pix.is_valid("52998224725")       # True (CPF)
pix.is_valid("pix@bcb.gov.br")    # True (e-mail)
pix.is_valid("+5511987654321")    # True (telefone)
pix.is_valid("529.982.247-25")    # False (CPF com máscara)
pix.strip("  pix@bcb.gov.br ")    # 'pix@bcb.gov.br'
pix.generate()                    # uma chave aleatória (EVP) válida
pix.generate("phone")             # um telefone válido, em E.164

pix.validate("550e8400-e29b-41d4-a716-446655440000").meta.key_type  # 'evp'
```

Com o objeto você tem listas de permissão e de bloqueio e a versão que lança exceção:

```python
from capibr.pix import Pix, ValidationError

Pix("pix@bcb.gov.br").deny_list(["pix@bcb.gov.br"]).validate().reason  # ReasonCode.DENIED

try:
    Pix("52998224724").validate_or_fail()
except ValidationError as e:
    e.reason  # ReasonCode.BAD_CHECK_DIGIT
```

As listas comparam a chave sem os espaços em volta. A lista de permissão vence tudo, e um valor
aceito por ela não traz `meta`. O tipo `PixKeyType` (um `Literal` com `'cpf'`, `'cnpj'`, `'email'`,
`'phone'` e `'evp'`) também é exportado.

## API

| Python                     | TypeScript       | O que faz                                                                                   |
| -------------------------- | ---------------- | ------------------------------------------------------------------------------------------- |
| `is_valid(v)`              | `isValid(v)`     | `True` quando é uma chave PIX válida de qualquer um dos cinco tipos                         |
| `validate(v)`              | `validate(v)`    | `ValidationResult` com `valid`, `reason`, `normalized` e `meta` (o tipo em `meta.key_type`) |
| `format(v)`                | `format(v)`      | A chave não tem máscara: devolve a chave sem os espaços em volta                            |
| `strip(v)`                 | `strip(v)`       | Tira os espaços em volta; a chave fica como foi digitada                                    |
| `generate(key_type="evp")` | `generate(type)` | Uma chave válida do tipo pedido, para dados de teste                                        |
| `Pix(v)`                   | `new Pix(v)`     | Mesmo comportamento, com `allow_list()`, `deny_list()`, `validate_or_fail()` e `raw()`      |

### Motivos de rejeição

Os valores de `ReasonCode`, na ordem em que são verificados (as listas vêm antes do formato):

| `reason`          | Quando                                                   |
| ----------------- | -------------------------------------------------------- |
| `invalid_format`  | O valor não é `str` (por exemplo `None`)                 |
| `denied`          | O valor está na lista de bloqueio                        |
| `invalid_format`  | O formato não é de nenhum dos cinco tipos                |
| `bad_check_digit` | Tem 11 ou 14 dígitos, mas não é um CPF ou um CNPJ válido |

Algumas decisões de formato, iguais em todas as linguagens:

- CPF e CNPJ entram só com dígitos, como o DICT guarda: `'529.982.247-25'` é `invalid_format`. Um
  CPF ou CNPJ com todos os dígitos iguais é `bad_check_digit`.
- O CNPJ alfanumérico ainda não é aceito como chave: só 14 dígitos contam como CNPJ.
- O telefone segue o E.164 em geral, sem exigir o `+55`.
- A chave e-mail, depois de aparadas as pontas (o que o `trim()` do PHP tira), tem de 5 a 77 bytes
  em UTF-8 (`'é'` conta como 2) e a forma `local@domínio`: a parte local tem ao menos um caractere,
  há um único `@`, e o domínio tem ao menos um ponto com algum caractere antes e depois dele.
  Nenhuma parte pode ter outro `@` nem espaço em branco ASCII (espaço, tabulação, quebra de linha,
  tabulação vertical, avanço de página, retorno de carro); qualquer outro caractere passa, inclusive
  letras acentuadas, aspas, pontos seguidos e o espaço sem quebra (U+00A0): `'ã@b.c'`, `'a..b@c.d'`
  e `'a@.b.c'` são aceitos, `'a@b.'` e `'a@b@c.d'` não. A caixa das letras fica como veio, e nenhum
  DNS é consultado: é um formato prático, não a RFC 5322.

`generate(key_type="evp")` gera chaves para dados de teste, que passam na validação mas não estão
cadastradas no DICT: CPF e CNPJ sem máscara, e-mail no domínio reservado `example.com`, telefone
celular brasileiro (`+55`, um DDD que existe e 9 dígitos começando por 9) e UUID versão 4 em
minúsculas. Um tipo desconhecido lança `ValueError`. Para uma sequência repetível, passe uma fonte
com semente: `capibr.core.use_source(random.Random(42).randint)`.

## Tipos de chave

O tipo vem do formato, nesta ordem:

| `meta.key_type` | Formato aceito                                                                                     |
| --------------- | -------------------------------------------------------------------------------------------------- |
| `phone`         | Começa com `+`: formato E.164, `+` e de 3 a 15 dígitos, o primeiro diferente de zero               |
| `email`         | Tem `@`: `algo@algo.algo`, sem outro `@` nem espaço, com até 77 bytes                              |
| `evp`           | Chave aleatória: um UUID `8-4-4-4-12` em hexadecimal, maiúsculas ou minúsculas, de qualquer versão |
| `cpf`           | Exatamente 11 dígitos, sem máscara, com dígito verificador válido                                  |
| `cnpj`          | Exatamente 14 dígitos, sem máscara, com dígito verificador válido                                  |

A chave é comparada como foi digitada, sem os espaços em volta: tiram-se do começo e do fim o
espaço, a tabulação, a quebra de linha (`\n` e `\r`), o NUL e a tabulação vertical, os mesmos
caracteres que o `trim()` do PHP tira. A chave não tem máscara, então `format()` devolve o mesmo que
`strip()`.

## Licença

[MIT](https://github.com/capibr/br/blob/main/packages/python/pix/LICENSE) · Parte da
[Capibr](https://github.com/capibr), ferramentas abertas para o que só existe no Brasil.
