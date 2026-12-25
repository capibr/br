<p align="center">
  <a href="https://capibr.github.io/bibliotecas/fake-data"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="96" alt="Capi, a capivara da Capibr"></a>
</p>

<h1 align="center">capibr-fake-data</h1>

<p align="center">
  <strong>Dados de teste coerentes do Brasil para Python.</strong><br>
  Offline, sem dependências de terceiros e com a mesma API em TypeScript, PHP e Java.
</p>

<p align="center">
  <a href="https://pypi.org/project/capibr-fake-data/"><img src="https://img.shields.io/pypi/v/capibr-fake-data?style=flat-square&color=1F9D55&label=pypi" alt="Versão no PyPI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/capibr/br/ci.yml?branch=main&style=flat-square&label=CI" alt="CI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/badge/cobertura-100%25-1F9D55?style=flat-square" alt="Cobertura 100%"></a>
  <a href="https://www.python.org"><img src="https://img.shields.io/pypi/pyversions/capibr-fake-data?style=flat-square&color=15402A" alt="Python"></a>
  <a href="https://github.com/capibr/br/blob/main/packages/python/fake-data/LICENSE"><img src="https://img.shields.io/badge/licen%C3%A7a-MIT-0E2A1B?style=flat-square" alt="Licença MIT"></a>
</p>

<p align="center">
  <a href="https://capibr.github.io/bibliotecas/fake-data"><b>Documentação</b></a> ·
  <a href="https://capibr.github.io/ferramentas/#fake-data">Testar no navegador</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/js/fake-data">TypeScript</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/php/fake-data">PHP</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/java/fake-data">Java</a>
</p>

<br>

Gera pessoa, empresa, veículo e cartão com documentos que passam na validação dos próprios pacotes
Capibr e que combinam entre si (o título de eleitor, o CEP, o DDD e a Inscrição Estadual são da
mesma UF). A mesma semente dá os mesmos dados em Python, TypeScript, PHP e Java.

> Os dados são fictícios e servem só para testes, exemplos e desenvolvimento. Um número gerado
> pode coincidir com o de uma pessoa ou empresa real: não use os dados para se passar por
> ninguém nem em cadastros reais.

## Instalação

```sh
pip install capibr-fake-data
```

Python 3.10 ou mais recente. Depende de
[`capibr-core`](https://github.com/capibr/br/tree/main/packages/python/core) e dos pacotes de
documentos
(`capibr-cpf`, `capibr-cnpj`, `capibr-ie`, `capibr-phone` e os demais). O pacote traz tipos
(`py.typed`).

## Uso

```python
from capibr import fake_data

p = fake_data.person(seed=100, reference_date="2026-12-23", sex="F")
p.name, p.uf, p.cpf, p.birth_date  # ('Luciana Dias Araújo', 'CE', '05256112317', datetime.date(1974, 8, 31))
p.to_dict()  # os mesmos dados com os nomes do TypeScript, byte a byte

e = fake_data.company(uf="SP", alphanumeric=True, formatted=True)
v = fake_data.vehicle(old_plate=True)
c = fake_data.payment_card(brand="elo")

# Várias chamadas na mesma sequência:
person, company = fake_data.with_seed(1, lambda: (fake_data.person(), fake_data.company()))
```

## API

| Python                                                                          | TypeScript             | O que faz                              |
| ------------------------------------------------------------------------------- | ---------------------- | -------------------------------------- |
| `person(seed, formatted, reference_date, uf, sex, min_age=18, max_age=80, pix)` | `person(options)`      | Uma pessoa (`Person`)                  |
| `company(seed, formatted, reference_date, uf, alphanumeric)`                    | `company(options)`     | Uma empresa (`Company`)                |
| `vehicle(seed, formatted, reference_date, old_plate)`                           | `vehicle(options)`     | Um veículo (`Vehicle`)                 |
| `payment_card(seed, formatted, reference_date, brand="visa")`                   | `paymentCard(options)` | Um cartão de teste (`TestPaymentCard`) |
| `with_seed(seed, fn)`                                                           | `withSeed(seed, fn)`   | Roda `fn` com os sorteios da semente   |

Todas as opções são nomeadas. `seed` é um inteiro de -(2^53 - 1) a 2^53 - 1; `reference_date` é um
texto `AAAA-MM-DD` de 1900 em diante ou um `datetime.date` (hoje, em UTC, quando ausente). Os
registros são dataclasses imutáveis com os campos em snake_case; `birth_date` e `opening_date` são
`datetime.date`, e `to_dict()` dá os nomes e os valores do TypeScript. Uma UF desconhecida lança
`ValidationError` (motivo `unknown_uf`); as outras opções fora do intervalo lançam `ValueError`.

A UF segue a regra de todos os pacotes Capibr (`normalize_uf()` do `capibr.core`): das pontas saem
só espaço, tabulação, quebra de linha, retorno de carro, NUL e tabulação vertical (o que o `trim()`
do PHP tira), só as letras ASCII mudam de caixa e o resultado precisa ser uma das 27 UFs. Assim
`' sp '` vale `'SP'`, mas `'S P'`, uma sigla com espaço sem quebra (U+00A0) e `'ＳＰ'` (letras de
largura total) não valem.

A semente substitui a fonte de `capibr.core.use_source()` enquanto a chamada roda, com a sequência
Mulberry32 transformada em número como no `randomInt()` do TypeScript, e restaura a anterior no fim
(também numa chamada com semente dentro de outra).

## Nomes e listas

Os nomes, sobrenomes, ramos de atividade e terminações da razão social vêm de listas curtas
escritas para este pacote, com nomes comuns no Brasil separados por sexo. São ilustrativos: não
são estatística, não seguem a frequência real dos nomes e não vêm de nenhuma base de terceiros.
Os veículos não têm marca nem modelo.

## Cartão

`payment_card()` serve só para testes: o número é de uma bandeira e passa no algoritmo de Luhn, mas
nenhum emissor o criou, então não paga nada. Use-o apenas onde um teste precisa de um número bem
formado. Não há nome do titular nem código de segurança.

## Fontes

- Faixas de CEP por UF: as faixas que os Correios atribuem a cada estado (os cinco primeiros
  dígitos), em `src/tables.ts`.
- Código da UF no título de eleitor: Resolução TSE nº 23.659/2021, art. 36 (01 SP a 27 TO; o 28,
  ZZ, é do eleitor no exterior e não é usado aqui).
- Domínios de e-mail: RFC 2606, seção 3 (`example.com`, `example.net`, `example.org`).
- As regras de cada documento estão nos READMEs dos pacotes de cada um.

## Licença

[MIT](https://github.com/capibr/br/blob/main/packages/python/fake-data/LICENSE) · Parte da
[Capibr](https://github.com/capibr), ferramentas abertas para o que só existe no Brasil.
