<p align="center"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="72" alt="Capibr"></p>

# capibr-ddd (Java)

Códigos DDD (Códigos Nacionais) do Brasil para Java, conforme o plano de numeração da Anatel: os
67 códigos em vigor, a UF de cada um, as UFs que ele alcança e as principais cidades. A mesma API
existe em TypeScript ([`@capibr/ddd`](https://github.com/capibr/br/tree/main/packages/js/ddd)), em
PHP ([`capibr/ddd`](https://github.com/capibr/br/tree/main/packages/php/ddd)) e em Python
([`capibr-ddd`](https://github.com/capibr/br/tree/main/packages/python/ddd)).

**Documentação completa: [capibr.github.io/bibliotecas/ddd](https://capibr.github.io/bibliotecas/ddd)**

## Instalação

<!-- x-release-please-start-version -->

Maven:

```xml
<dependency>
    <groupId>io.github.capibr</groupId>
    <artifactId>capibr-ddd</artifactId>
    <version>0.1.0</version>
</dependency>
```

Gradle:

```kotlin
implementation("io.github.capibr:capibr-ddd:0.1.0")
```

<!-- x-release-please-end -->

Java 17 ou mais recente. Sem dependências além de [`capibr-core`](../core). O jar é o módulo
`io.github.capibr.ddd`, que já traz o `io.github.capibr.core` (`requires transitive`).

## Uso

```java
import io.github.capibr.ddd.Ddd;
import io.github.capibr.ddd.DddInfo;

Ddd.isValid("(011)"); // true
Ddd.isValid(20);      // false

DddInfo info = Ddd.info("61").orElseThrow();
info.uf();            // "DF"
info.ufs();           // [DF, GO]
info.cities().get(0); // "Brasília"

Ddd.byUf("go");       // [61, 62, 64]
Ddd.all().size();     // 67
```

## API

| Java               | TypeScript     | O que faz                                                                    |
| ------------------ | -------------- | ---------------------------------------------------------------------------- |
| `Ddd.info(ddd)`    | `info(ddd)`    | `Optional<DddInfo>` do código, vazio quando ele não está em vigor            |
| `Ddd.isValid(ddd)` | `isValid(ddd)` | `true` quando é um Código Nacional em vigor (`11`, `"(61)"`, `"011"`)        |
| `Ddd.byUf(uf)`     | `byUf(uf)`     | Os códigos usados no estado, em ordem (lista vazia para uma UF desconhecida) |
| `Ddd.all()`        | `all()`        | Todos os códigos em vigor, em ordem (`List<DddInfo>`)                        |

A UF segue a regra de todos os pacotes Capibr (`Uf.normalize()` do `capibr-core`): das pontas saem
só espaço, tabulação, quebra de linha, retorno de carro, NUL e tabulação vertical (o que o `trim()`
do PHP tira), só as letras ASCII mudam de caixa e o resultado precisa ser uma das 27 UFs. Assim
`" sp "` vale `"SP"`, mas `"S P"`, uma sigla com espaço sem quebra (U+00A0) e `"ＳＰ"` (letras de
largura total) não valem.

`info()` e `isValid()` aceitam o código como texto ou como `int`. `DddInfo` é um record com `ddd`,
`uf`, `ufs` e `cities` (as duas últimas como listas imutáveis); `toMap()` dá os nomes do
TypeScript. As listas devolvidas são imutáveis. A tabela (`Codes.java`) é gerada de
`packages/js/ddd/scripts/national-codes.json`, a mesma fonte do TypeScript, do PHP e do
Python, por `java scripts/GenerateTables.java` (rodado em `packages/java`), e um teste confere que
as duas estão iguais.

## Fontes

- Anatel, [Resolução nº 749, de 15 de março de 2022](https://informacoes.anatel.gov.br/legislacao/resolucoes/2022/1641-resolucao-749)
  (Regulamento de Numeração): arts. 10, III, e 15 (o Código Nacional tem dois dígitos, de 1 a 9
  cada) e a tabela do Plano Geral de Códigos Nacionais (PGCN), de município, UF e código,
  que a página da resolução ainda publica (o anexo foi revogado pela Resolução nº 755 e o
  PGCN passou a sair por despacho da Anatel). É dela que vêm os códigos, os estados e os
  municípios.
- Anatel, [Resolução nº 755, de 11 de outubro de 2022](https://informacoes.anatel.gov.br/legislacao/resolucoes/2022/1745-resolucao-755),
  Anexo II (Áreas Locais por região metropolitana, com o Código Nacional de cada município) e
  art. 8º do Anexo I (cada Área de Numeração tem um Código Nacional e não passa do limite do
  estado, salvo exceções).
- Agência Gov, [implementação das novas áreas locais da telefonia fixa](https://agenciagov.ebc.com.br/noticias/202601/implementacao-das-novas-areas-locais-da-telefonia-fixa-comeca-em-janeiro-com-reducao-de-4-118-para-67-areas)
  (janeiro de 2026): as áreas locais passam a ser as dos 67 códigos DDD, com o cronograma por
  código.

A tabela foi lida em 23/12/2026. A Anatel republica o PGCN por despacho (o vigente é o
Despacho Decisório nº 17/2025/PRRE/SPR); quando um código mudar, a tabela em
`packages/js/ddd/scripts/national-codes.json` é atualizada e
`java scripts/GenerateTables.java` gera de novo `Codes.java`.

## Licença

[MIT](LICENSE)
