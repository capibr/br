<p align="center">
  <a href="https://capibr.github.io/bibliotecas/fake-data"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="96" alt="Capi, a capivara da Capibr"></a>
</p>

<h1 align="center">capibr-fake-data (Java)</h1>

<p align="center">
  <strong>Dados de teste coerentes do Brasil para Java.</strong><br>
  Offline, sem dependências de terceiros e com a mesma API em TypeScript, PHP e Python.
</p>

<p align="center">
  <a href="https://central.sonatype.com/artifact/io.github.capibr/capibr-fake-data"><img src="https://img.shields.io/maven-central/v/io.github.capibr/capibr-fake-data?style=flat-square&color=1F9D55&label=maven%20central" alt="Versão no Maven Central"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/capibr/br/ci.yml?branch=main&style=flat-square&label=CI" alt="CI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/badge/cobertura-100%25-1F9D55?style=flat-square" alt="Cobertura 100%"></a>
  <a href="https://openjdk.org"><img src="https://img.shields.io/badge/java-17%2B-15402A?style=flat-square" alt="Java 17 ou mais recente"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/licen%C3%A7a-MIT-0E2A1B?style=flat-square" alt="Licença MIT"></a>
</p>

<p align="center">
  <a href="https://capibr.github.io/bibliotecas/fake-data"><b>Documentação</b></a> ·
  <a href="https://capibr.github.io/ferramentas/#fake-data">Testar no navegador</a> ·
  <a href="../../js/fake-data">TypeScript</a> ·
  <a href="../../php/fake-data">PHP</a> ·
  <a href="../../python/fake-data">Python</a>
</p>

<br>

Gera pessoa, empresa, veículo e cartão com documentos que passam na validação dos próprios pacotes
Capibr e que combinam entre si (o título de eleitor, o CEP, o DDD e a Inscrição Estadual são da
mesma UF). A mesma semente dá os mesmos dados em Java, TypeScript, PHP e Python.

> Os dados são fictícios e servem só para testes, exemplos e desenvolvimento. Um número gerado
> pode coincidir com o de uma pessoa ou empresa real: não use os dados para se passar por
> ninguém nem em cadastros reais.

## Instalação

<!-- x-release-please-start-version -->

Maven:

```xml
<dependency>
    <groupId>io.github.capibr</groupId>
    <artifactId>capibr-fake-data</artifactId>
    <version>0.1.0</version>
</dependency>
```

Gradle:

```kotlin
implementation("io.github.capibr:capibr-fake-data:0.1.0")
```

<!-- x-release-please-end -->

Java 17 ou mais recente. Depende de [`capibr-core`](../core) e dos pacotes de documentos
(`capibr-cpf`, `capibr-cnpj`, `capibr-ie`, `capibr-phone` e os demais). O jar é o módulo
`io.github.capibr.fakedata`, que já traz o `io.github.capibr.core` e o
`io.github.capibr.paymentcard` (`requires transitive`).

## Uso

```java
import io.github.capibr.paymentcard.CardBrand;
import io.github.capibr.fakedata.*;
import java.util.List;

Person p = FakeData.person(
        PersonOptions.defaults().withSeed(100).withReferenceDate("2026-12-23").withSex(Sex.F));
p.name();      // "Luciana Dias Araújo"
p.uf();        // "CE"
p.cpf();       // "05256112317"
p.birthDate(); // LocalDate 1974-08-31
p.toMap();     // os mesmos dados com os nomes do TypeScript, byte a byte

Company e = FakeData.company(
        CompanyOptions.defaults().withUf("SP").withAlphanumeric(true).withFormatted(true));
Vehicle v = FakeData.vehicle(VehicleOptions.defaults().withOldPlate(true));
TestPaymentCard c = FakeData.paymentCard(PaymentCardOptions.defaults().withBrand(CardBrand.ELO));

// Várias chamadas na mesma sequência:
List<Object> records = FakeData.withSeed(1, () -> List.of(FakeData.person(), FakeData.company()));
```

## API

| Java                              | TypeScript             | O que faz                                                |
| --------------------------------- | ---------------------- | -------------------------------------------------------- |
| `FakeData.person(options)`        | `person(options)`      | Uma pessoa (`Person`)                                    |
| `FakeData.company(options)`       | `company(options)`     | Uma empresa (`Company`)                                  |
| `FakeData.vehicle(options)`       | `vehicle(options)`     | Um veículo (`Vehicle`)                                   |
| `FakeData.paymentCard(options)`   | `paymentCard(options)` | Um cartão de teste (`TestPaymentCard`)                   |
| `FakeData.withSeed(seed, action)` | `withSeed(seed, fn)`   | Roda `action` (um `Supplier`) com os sorteios da semente |

Cada método tem a versão sem opções. As opções são records com `defaults()` e métodos `with...` que
devolvem uma cópia: `PersonOptions` (`seed`, `formatted`, `referenceDate`, `uf`, `sex`, `minAge` 18,
`maxAge` 80 e `pix`), `CompanyOptions` (`seed`, `formatted`, `referenceDate`, `uf` e
`alphanumeric`), `VehicleOptions` (`seed`, `formatted`, `referenceDate` e `oldPlate`) e
`PaymentCardOptions` (`seed`, `formatted`, `referenceDate` e `brand`, Visa por padrão). `seed` é um
inteiro de -(2^53 - 1) a 2^53 - 1, ou `null` para dados novos a cada chamada; `referenceDate` é um
texto `AAAA-MM-DD` de 1900 em diante ou um `LocalDate` (hoje, em UTC, quando `null`). O sexo é o
enum `Sex` (`F` e `M`), o tipo da chave PIX o enum `PersonPixType` (`CPF`, `EMAIL`, `PHONE` e `EVP`)
e a bandeira o `CardBrand` do [`capibr-payment-card`](../payment-card), todos com `code()` igual ao
texto do TypeScript; um valor fora desses enums não tem como ser passado. Os registros (`Person`,
`Company`, `Vehicle`, `TestPaymentCard` e `PixKey`) são records; `birthDate` e `openingDate` são
`LocalDate`, e `toMap()` dá os nomes e os valores do TypeScript. Uma UF desconhecida lança
`ValidationException` (motivo `unknown_uf`); as outras opções fora do intervalo lançam
`IllegalArgumentException`.

A UF segue a regra de todos os pacotes Capibr (`Uf.normalize()` do `capibr-core`): das pontas saem
só espaço, tabulação, quebra de linha, retorno de carro, NUL e tabulação vertical (o que o `trim()`
do PHP tira), só as letras ASCII mudam de caixa e o resultado precisa ser uma das 27 UFs. Assim
`" sp "` vale `"SP"`, mas `"S P"`, uma sigla com espaço sem quebra (U+00A0) e `"ＳＰ"` (letras de
largura total) não valem.

A semente substitui a fonte de `RandomSource` do [`capibr-core`](../core) enquanto a chamada roda,
com a sequência Mulberry32 transformada em número como no `randomInt()` do TypeScript, e restaura
a anterior no fim (também numa chamada com semente dentro de outra, e quando a chamada lança uma
exceção).

## Nomes e listas

Os nomes, sobrenomes, ramos de atividade e terminações da razão social vêm de listas curtas
escritas para este pacote, com nomes comuns no Brasil separados por sexo. São ilustrativos: não
são estatística, não seguem a frequência real dos nomes e não vêm de nenhuma base de terceiros.
Os veículos não têm marca nem modelo.

## Cartão

`paymentCard()` serve só para testes: o número é de uma bandeira e passa no algoritmo de Luhn, mas
nenhum emissor o criou, então não paga nada. Use-o apenas onde um teste precisa de um número bem
formado. Não há nome do titular nem código de segurança.

## Fontes

- Faixas de CEP por UF: as faixas que os Correios atribuem a cada estado (os cinco primeiros
  dígitos), em `Tables.java`, conferidas com as listas de `spec/fake-data.json`.
- Código da UF no título de eleitor: Resolução TSE nº 23.659/2021, art. 36 (01 SP a 27 TO; o 28,
  ZZ, é do eleitor no exterior e não é usado aqui).
- Domínios de e-mail: RFC 2606, seção 3 (`example.com`, `example.net`, `example.org`).
- As regras de cada documento estão nos READMEs dos pacotes de cada um.

## Licença

[MIT](LICENSE) · Parte da [Capibr](https://github.com/capibr), ferramentas abertas para o que só
existe no Brasil.
