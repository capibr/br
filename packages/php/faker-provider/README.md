<p align="center">
  <a href="https://capibr.github.io/bibliotecas/faker"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="96" alt="Capi, a capivara da Capibr"></a>
</p>

<h1 align="center">capibr/faker-provider</h1>

<p align="center">
  <strong>Provider do Faker com documentos brasileiros válidos, para PHP.</strong><br>
  Offline, sem outra dependência além do próprio Faker e com o equivalente em TypeScript.
</p>

<p align="center">
  <a href="https://packagist.org/packages/capibr/faker-provider"><img src="https://img.shields.io/packagist/v/capibr/faker-provider?style=flat-square&color=1F9D55&label=packagist" alt="Versão no Packagist"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/capibr/br/ci.yml?branch=main&style=flat-square&label=CI" alt="CI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/badge/cobertura-100%25-1F9D55?style=flat-square" alt="Cobertura 100%"></a>
  <a href="https://www.php.net"><img src="https://img.shields.io/packagist/dependency-v/capibr/faker-provider/php?style=flat-square&color=15402A&label=php" alt="PHP"></a>
  <a href="https://github.com/capibr/br/blob/main/packages/php/faker-provider/LICENSE"><img src="https://img.shields.io/badge/licen%C3%A7a-MIT-0E2A1B?style=flat-square" alt="Licença MIT"></a>
</p>

<p align="center">
  <a href="https://capibr.github.io/bibliotecas/faker"><b>Documentação</b></a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/js/faker">TypeScript</a>
</p>

<br>

Gera com o [Faker](https://fakerphp.org) (`fakerphp/faker`) documentos que passam na validação dos
pacotes Capibr: CPF, CNPJ (numérico e alfanumérico), Inscrição Estadual, CNH, RENAVAM, placa, PIS,
CNS, título de eleitor, CEP, telefone, boleto, chave PIX, chave de acesso da NF-e e agência e conta
bancária, além de pessoa, empresa e veículo coerentes, do
[`capibr/fake-data`](https://github.com/capibr/br/tree/main/packages/php/fake-data). Os valores saem
do gerador do próprio Faker, então `$faker->seed()` os torna reproduzíveis.

> Os dados são fictícios e servem só para testes, exemplos e desenvolvimento. Um número gerado
> pode coincidir com o de uma pessoa ou empresa real: não use os dados para se passar por
> ninguém nem em cadastros reais.

## Instalação

```sh
composer require --dev fakerphp/faker capibr/faker-provider
```

PHP 8.3 ou mais recente e `fakerphp/faker` 1.24 ou mais recente (o Composer recusa versões
mais antigas). O Faker não é dependência deste pacote: instale-o junto, como no comando acima.
Depende de [`capibr/core`](https://github.com/capibr/br/tree/main/packages/php/core), do
[`capibr/fake-data`](https://github.com/capibr/br/tree/main/packages/php/fake-data) e dos pacotes
dos
documentos que gera.

## Uso

```php
use Capibr\FakerProvider\CapibrProvider;
use Faker\Factory;

$faker = Factory::create('pt_BR');
$faker->addProvider(new CapibrProvider($faker));

$faker->seed(42);
$faker->cpf(formatted: true);                   // '276.465.040-09'
$faker->cnpj(formatted: true);                  // '38.404.125/5769-65'
$faker->licensePlate();                         // 'OXB9F19'
$faker->phone('landline', 65, formatted: true); // '(65) 5920-5934'
$faker->bankAccount('341', formatted: true);
// ['bank' => '341', 'branch' => '9620', 'account' => '62797-7']

$faker->seed(42);
$faker->cpf(formatted: true);                         // '276.465.040-09' de novo
```

Os valores dos exemplos são os do `fakerphp/faker` 1.24; outra versão do Faker pode dar outros.
Os métodos funcionam com os modificadores do Faker (`$faker->unique()->cpf()`,
`$faker->optional()->cnh()`) e aceitam as opções por posição ou por nome.

Adicionado depois dos providers do locale `pt_BR`, o `cpf()` e o `cnpj()` deste pacote tomam o
lugar dos do Faker: saem sem máscara por padrão, como em todos os pacotes Capibr, e passam no
validador do Capibr (o CNPJ pode ser alfanumérico).

## API

| Método            | Argumentos                                                            | Devolve                                                |
| ----------------- | --------------------------------------------------------------------- | ------------------------------------------------------ |
| `cpf()`           | `formatted`                                                           | CPF                                                    |
| `cnpj()`          | `formatted`, `alphanumeric`                                           | CNPJ                                                   |
| `ie()`            | `uf` (sigla, código do IBGE ou `StateEnum`; sorteada entre as 27)     | Inscrição Estadual, só dígitos                         |
| `cnh()`           |                                                                       | Número de registro da CNH, 11 dígitos                  |
| `renavam()`       |                                                                       | RENAVAM, 11 dígitos                                    |
| `licensePlate()`  | `formatted`, `old` (padrão antigo em vez do Mercosul)                 | Placa                                                  |
| `pis()`           | `formatted`                                                           | PIS/PASEP/NIT                                          |
| `cns()`           | `formatted`                                                           | CNS (cartão do SUS)                                    |
| `tituloEleitor()` |                                                                       | Título de eleitor, 12 dígitos                          |
| `cep()`           | `formatted`                                                           | CEP                                                    |
| `phone()`         | `type` (`'mobile'` por padrão), `ddd`, `formatted`                    | Telefone do tipo pedido                                |
| `boleto()`        | `type` (`'bank'` ou `'collection'`), `formatted`                      | Linha digitável                                        |
| `pixKey()`        | `type` (`'cpf'`, `'cnpj'`, `'email'`, `'phone'` ou `'evp'`, o padrão) | Chave PIX                                              |
| `chaveNfe()`      | `model` (`'55'` por padrão), `formatted`, `alphanumeric`              | Chave de acesso de 44 posições                         |
| `bankAccount()`   | `bank` (código COMPE; sorteado entre os suportados), `formatted`      | `['bank' => ..., 'branch' => ..., 'account' => ...]`   |
| `person()`        | os de `FakeData::person()` do `capibr/fake-data`, menos `seed`        | `Person`, com documentos coerentes entre si e com a UF |
| `company()`       | os de `FakeData::company()`, menos `seed`                             | `Company`, com CNPJ, IE da UF, CEP e telefone          |
| `vehicle()`       | os de `FakeData::vehicle()`, menos `seed`                             | `Vehicle` (`licensePlate`, `renavam`, `modelYear`)     |

Os argumentos têm os mesmos nomes das opções do pacote TypeScript, e todos são opcionais;
`formatted` é `false` por padrão. Cada método usa o `generate()` do pacote do documento
(`capibr/cpf`, `capibr/cnpj` e os demais), e os erros também são os dele: uma UF que não existe
em `ie()` lança `InvalidStateRuleException`, um banco sem regra em `bankAccount()` lança
`InvalidArgumentException`.

Em `person()`, `company()` e `vehicle()`, as idades e as datas contam a partir de
`referenceDate` ou, sem ele, de hoje (UTC). Para dados que não mudam com o passar dos dias, passe
`referenceDate` junto com a semente.

## Semente

Os pacotes Capibr sorteiam pelo `Random::randomInt()` do `capibr/core`. Durante cada chamada, a
fonte dele passa a ser o `numberBetween()` do gerador do Faker e, no fim, volta a ser a que era
antes (a de uma chamada de fora ou a de `FakeData::withSeed()`, se houver), mesmo se a chamada
lançar exceção. Assim `$faker->seed($n)` torna reproduzíveis tanto os valores do Faker quanto os
daqui, na ordem em que as chamadas acontecem.

Para usar o gerador do Faker com outro pacote Capibr (`capibr/rg`, `capibr/payment-card`,
`capibr/certidao`), use `withFaker()`:

```php
use Capibr\Rg\Rg;

$faker->seed(3);
$faker->withFaker(fn () => Rg::generate()); // sempre o mesmo RG para a semente 3
```

O gerador do Faker (o Mersenne Twister do PHP) não é criptográfico: serve para dados de teste,
não para segredos. A semente do Faker não é a semente do `capibr/fake-data`:
`FakeData::person(seed: 42)` dá o mesmo resultado em todas as linguagens, enquanto aqui cada
linguagem segue o gerador do seu Faker, e os valores diferem entre elas.

## Licença

[MIT](https://github.com/capibr/br/blob/main/packages/php/faker-provider/LICENSE) · Parte da
[Capibr](https://github.com/capibr), ferramentas abertas para o que só existe no Brasil.
