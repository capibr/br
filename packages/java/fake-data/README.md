<p align="center"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="72" alt="Capibr"></p>

# capibr-gerador (Java)

Gerador de dados de teste coerentes do Brasil para Java: pessoa, empresa, veículo e cartão, com
documentos válidos, UF consistente e geração determinística por semente. A mesma semente dá os
mesmos dados em Java, TypeScript, PHP e Python. A mesma API existe em TypeScript
([`@capibr/gerador`](https://github.com/capibr/br/tree/main/packages/js/gerador)), em PHP
([`capibr/gerador`](https://github.com/capibr/br/tree/main/packages/php/gerador)) e em Python
([`capibr-gerador`](https://github.com/capibr/br/tree/main/packages/python/gerador)).

**Documentação completa: [capibr.github.io/bibliotecas/gerador](https://capibr.github.io/bibliotecas/gerador)**

> Os dados são fictícios e servem só para testes, exemplos e desenvolvimento. Um número gerado
> pode coincidir com o de uma pessoa ou empresa real: não use os dados para se passar por
> ninguém nem em cadastros reais.

## Instalação

Maven:

```xml
<dependency>
    <groupId>io.github.capibr</groupId>
    <artifactId>capibr-gerador</artifactId>
    <version>0.1.0</version>
</dependency>
```

Gradle:

```kotlin
implementation("io.github.capibr:capibr-gerador:0.1.0")
```

Java 17 ou mais recente. Depende de [`capibr-core`](../core) e dos pacotes de documentos
(`capibr-cpf`, `capibr-cnpj`, `capibr-ie`, `capibr-telefone` e os demais). O jar é o módulo
`io.github.capibr.gerador`, que já traz o `io.github.capibr.core` e o `io.github.capibr.cartao`
(`requires transitive`).

## Uso

```java
import io.github.capibr.cartao.CardBrand;
import io.github.capibr.gerador.*;
import java.util.List;

Pessoa p = Gerador.pessoa(
        PessoaOptions.defaults().withSeed(100).withReferenceDate("2026-12-23").withSex(Sex.F));
p.name();      // "Luciana Dias Araújo"
p.uf();        // "CE"
p.cpf();       // "05256112317"
p.birthDate(); // LocalDate 1974-08-31
p.toMap();     // os mesmos dados com os nomes do TypeScript, byte a byte

Empresa e = Gerador.empresa(
        EmpresaOptions.defaults().withUf("SP").withAlphanumeric(true).withFormatted(true));
Veiculo v = Gerador.veiculo(VeiculoOptions.defaults().withOldPlate(true));
CartaoTeste c = Gerador.cartao(CartaoOptions.defaults().withBrand(CardBrand.ELO));

// Várias chamadas na mesma sequência:
List<Object> records = Gerador.withSeed(1, () -> List.of(Gerador.pessoa(), Gerador.empresa()));
```

## API

| Java                             | TypeScript           | O que faz                                                |
| -------------------------------- | -------------------- | -------------------------------------------------------- |
| `Gerador.pessoa(options)`        | `pessoa(options)`    | Uma pessoa (`Pessoa`)                                    |
| `Gerador.empresa(options)`       | `empresa(options)`   | Uma empresa (`Empresa`)                                  |
| `Gerador.veiculo(options)`       | `veiculo(options)`   | Um veículo (`Veiculo`)                                   |
| `Gerador.cartao(options)`        | `cartao(options)`    | Um cartão de teste (`CartaoTeste`)                       |
| `Gerador.withSeed(seed, action)` | `withSeed(seed, fn)` | Roda `action` (um `Supplier`) com os sorteios da semente |

Cada método tem a versão sem opções. As opções são records com `defaults()` e métodos `with...`
que devolvem uma cópia: `PessoaOptions` (`seed`, `formatted`, `referenceDate`, `uf`, `sex`,
`minAge` 18, `maxAge` 80 e `pix`), `EmpresaOptions` (`seed`, `formatted`, `referenceDate`, `uf` e
`alphanumeric`), `VeiculoOptions` (`seed`, `formatted`, `referenceDate` e `oldPlate`) e
`CartaoOptions` (`seed`, `formatted`, `referenceDate` e `brand`, Visa por padrão). `seed` é um
inteiro de -(2^53 - 1) a 2^53 - 1, ou `null` para dados novos a cada chamada; `referenceDate` é um
texto `AAAA-MM-DD` de 1900 em diante ou um `LocalDate` (hoje, em UTC, quando `null`). O sexo é o
enum `Sex` (`F` e `M`), o tipo da chave PIX o enum `PessoaPixType` (`CPF`, `EMAIL`, `PHONE` e
`EVP`) e a bandeira o `CardBrand` do [`capibr-cartao`](../cartao), todos com `code()` igual ao
texto do TypeScript; um valor fora desses enums não tem como ser passado. Os registros (`Pessoa`,
`Empresa`, `Veiculo`, `CartaoTeste` e `PixKey`) são records; `birthDate` e `openingDate` são
`LocalDate`, e `toMap()` dá os nomes e os valores do TypeScript. Uma UF desconhecida lança
`ValidationException` (motivo `unknown_uf`); as outras opções fora do intervalo lançam
`IllegalArgumentException`.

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

`cartao()` serve só para testes: o número é de uma bandeira e passa no algoritmo de Luhn, mas
nenhum emissor o criou, então não paga nada. Use-o apenas onde um teste precisa de um número bem
formado. Não há nome do titular nem código de segurança.

## Fontes

- Faixas de CEP por UF: as faixas que os Correios atribuem a cada estado (os cinco primeiros
  dígitos), em `Tables.java`, conferidas com as listas de `spec/gerador.json`.
- Código da UF no título de eleitor: Resolução TSE nº 23.659/2021, art. 36 (01 SP a 27 TO; o 28,
  ZZ, é do eleitor no exterior e não é usado aqui).
- Domínios de e-mail: RFC 2606, seção 3 (`example.com`, `example.net`, `example.org`).
- As regras de cada documento estão nos READMEs dos pacotes de cada um.

## Licença

[MIT](LICENSE)
