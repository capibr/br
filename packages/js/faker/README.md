<p align="center">
  <a href="https://capibr.github.io/bibliotecas/faker"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="96" alt="Capi, a capivara da Capibr"></a>
</p>

<h1 align="center">@capibr/faker</h1>

<p align="center">
  <strong>Plugin do Faker com documentos brasileiros válidos, para TypeScript e JavaScript.</strong><br>
  Offline, sem outra dependência além do próprio Faker e com o equivalente em PHP.
</p>

<p align="center">
  <a href="https://www.npmjs.com/package/@capibr/faker"><img src="https://img.shields.io/npm/v/@capibr/faker?style=flat-square&color=1F9D55&label=npm" alt="Versão no npm"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/capibr/br/ci.yml?branch=main&style=flat-square&label=CI" alt="CI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/badge/cobertura-100%25-1F9D55?style=flat-square" alt="Cobertura 100%"></a>
  <a href="https://nodejs.org"><img src="https://img.shields.io/node/v/@capibr/faker?style=flat-square&color=15402A" alt="Node.js"></a>
  <a href="https://github.com/capibr/br/blob/main/packages/js/faker/LICENSE"><img src="https://img.shields.io/badge/licen%C3%A7a-MIT-0E2A1B?style=flat-square" alt="Licença MIT"></a>
</p>

<p align="center">
  <a href="https://capibr.github.io/bibliotecas/faker"><b>Documentação</b></a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/php/faker-provider">PHP</a>
</p>

<br>

Gera com o [Faker](https://fakerjs.dev) (`@faker-js/faker`) documentos que passam na validação dos
pacotes Capibr: CPF, CNPJ (numérico e alfanumérico), Inscrição Estadual, CNH, RENAVAM, placa, PIS,
CNS, título de eleitor, CEP, telefone, boleto, chave PIX, chave de acesso da NF-e e agência e conta
bancária, além de pessoa, empresa e veículo coerentes, do
[`@capibr/fake-data`](https://github.com/capibr/br/tree/main/packages/js/fake-data). Os valores saem
do gerador do próprio Faker, então `faker.seed()` os torna reproduzíveis.

> Os dados são fictícios e servem só para testes, exemplos e desenvolvimento. Um número gerado
> pode coincidir com o de uma pessoa ou empresa real: não use os dados para se passar por
> ninguém nem em cadastros reais.

## Instalação

```sh
npm install --save-dev @faker-js/faker @capibr/faker
```

Node.js 22 ou mais recente. Pacote ESM com tipos incluídos; em CommonJS, `require('@capibr/faker')`
funciona a partir do Node.js 22.12. O `@faker-js/faker` (versão 10) é uma _peer dependency_:
instale-o junto. Depende de
[`@capibr/core`](https://github.com/capibr/br/tree/main/packages/js/core), do
[`@capibr/fake-data`](https://github.com/capibr/br/tree/main/packages/js/fake-data) e dos
pacotes dos documentos que gera.

## Uso

```ts
import { faker } from '@faker-js/faker';
import { capibr } from '@capibr/faker';

const br = capibr(faker);

faker.seed(42);
br.cpf({ formatted: true }); // '397.511.086-40'
br.cnpj({ formatted: true }); // '70.982.113/5426-00'
br.cnpj({ alphanumeric: true }); // um CNPJ alfanumérico, como '5ADGS7IL1L6242'
br.ie({ uf: 'MT' }); // uma IE válida para MT
br.licensePlate(); // 'FBI3H83'
br.phone({ type: 'landline', ddd: 65, formatted: true }); // '(65) 3518-0971'
br.bankAccount({ bank: '341', formatted: true });
// { bank: '341', branch: '0877', account: '70318-1' }

faker.seed(42);
br.cpf({ formatted: true }); // '397.511.086-40' de novo
```

Os valores dos exemplos são os do `@faker-js/faker` 10; outra versão do Faker pode dar outros.

### Como subclasse do Faker

O Faker não tem um sistema de plugins: o jeito que ele recomenda para estender a instância é
compor. Para ter os métodos na própria instância, use uma subclasse:

```ts
import { Faker, base, en, pt_BR } from '@faker-js/faker';
import { capibr } from '@capibr/faker';

class BrFaker extends Faker {
    readonly br = capibr(this);
}

export const faker = new BrFaker({ locale: [pt_BR, en, base] });

faker.seed(1);
faker.person.fullName();
faker.br.person({ uf: 'SP' });
```

`capibr()` aceita qualquer `Faker` ou `SimpleFaker` e lê a instância a cada chamada, então pode
ser criado num campo da subclasse, antes de a instância estar pronta.

## API

| Método            | Opções                                                                | Devolve                                                   |
| ----------------- | --------------------------------------------------------------------- | --------------------------------------------------------- |
| `cpf()`           | `formatted`                                                           | CPF                                                       |
| `cnpj()`          | `formatted`, `alphanumeric`                                           | CNPJ                                                      |
| `ie()`            | `uf` (sigla, qualquer caixa, ou código do IBGE; sorteada entre as 27) | Inscrição Estadual, só dígitos                            |
| `cnh()`           |                                                                       | Número de registro da CNH, 11 dígitos                     |
| `renavam()`       |                                                                       | RENAVAM, 11 dígitos                                       |
| `licensePlate()`  | `formatted`, `old` (padrão antigo em vez do Mercosul)                 | Placa                                                     |
| `pis()`           | `formatted`                                                           | PIS/PASEP/NIT                                             |
| `cns()`           | `formatted`                                                           | CNS (cartão do SUS)                                       |
| `tituloEleitor()` |                                                                       | Título de eleitor, 12 dígitos                             |
| `cep()`           | `formatted`                                                           | CEP                                                       |
| `phone()`         | `type` (`'mobile'` por padrão), `ddd`, `formatted`                    | Telefone do tipo pedido                                   |
| `boleto()`        | `type` (`'bank'` ou `'collection'`), `formatted`                      | Linha digitável                                           |
| `pixKey()`        | `type` (`'cpf'`, `'cnpj'`, `'email'`, `'phone'` ou `'evp'`, o padrão) | Chave PIX                                                 |
| `chaveNfe()`      | `model` (`'55'` por padrão), `formatted`, `alphanumeric`              | Chave de acesso de 44 posições                            |
| `bankAccount()`   | `bank` (código COMPE; sorteado entre os suportados), `formatted`      | `{ bank, branch, account }`, com os dígitos verificadores |
| `person()`        | as do `person()` do `@capibr/fake-data`, menos `seed`                 | Pessoa com documentos coerentes entre si e com a UF       |
| `company()`       | as do `company()` do `@capibr/fake-data`, menos `seed`                | Empresa com CNPJ, IE da UF, CEP e telefone                |
| `vehicle()`       | as do `vehicle()` do `@capibr/fake-data`, menos `seed`                | `{ licensePlate, renavam, modelYear }`                    |

Todas as opções são opcionais, e `formatted` é `false` por padrão, como nos pacotes Capibr. Cada
método usa o `generate()` do pacote do documento (`@capibr/cpf`, `@capibr/cnpj` e os demais), e
os erros também são os dele: uma UF que não existe em `ie()` lança
`InvalidStateRuleException`, um banco sem regra em `bankAccount()` lança `RangeError`. Os
bancos suportados são os do `supportedBanks()` do `@capibr/bank-account`.

Em `person()`, `company()` e `vehicle()`, as idades e as datas contam a partir de
`referenceDate` ou, sem ela, do dia (UTC) de `faker.defaultRefDate()`. Com
`faker.setDefaultRefDate()` e `faker.seed()` juntos, o resultado não muda com o passar dos dias.

## Semente

Os pacotes Capibr sorteiam pelo `randomInt()` do `@capibr/core`, que lê `Math.random()`.
Durante cada chamada, `Math.random` passa a ser `faker.number.float()` (um número de 0 a 1, do
gerador da própria instância) e volta ao que era no fim, mesmo se a chamada lançar exceção.
Assim:

- `faker.seed(n)` torna reproduzíveis tanto os valores do Faker quanto os daqui, na ordem em que
  as chamadas acontecem;
- cada instância usa o próprio gerador: semear uma não muda a outra;
- `Math.random` não é lido nem fica trocado depois da chamada.

Para usar o gerador do Faker com outro pacote Capibr (`@capibr/rg`, `@capibr/payment-card`,
`@capibr/certidao`), use `withFaker()`:

```ts
import { withFaker } from '@capibr/faker';
import { generate as rg } from '@capibr/rg';

faker.seed(3);
withFaker(faker, () => rg()); // sempre o mesmo RG para a semente 3
```

A função precisa ser síncrona, porque a troca termina quando ela retorna. O gerador do Faker não
é criptográfico: serve para dados de teste, não para segredos.

A semente do Faker não é a semente do `@capibr/fake-data`: `person({ seed: 42 })` de lá dá o
mesmo resultado em todas as linguagens, enquanto aqui cada linguagem segue o gerador do seu Faker, e
os valores diferem entre elas.

## Licença

[MIT](https://github.com/capibr/br/blob/main/packages/js/faker/LICENSE) · Parte da
[Capibr](https://github.com/capibr), ferramentas abertas para o que só existe no Brasil.
