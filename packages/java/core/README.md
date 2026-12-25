<p align="center">
  <a href="https://capibr.github.io/bibliotecas/core"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="96" alt="Capi, a capivara da Capibr"></a>
</p>

<h1 align="center">capibr-core (Java)</h1>

<p align="center">
  <strong>Base compartilhada dos pacotes Capibr para Java.</strong><br>
  Offline, sem dependências de terceiros e com a mesma base em TypeScript, PHP e Python.
</p>

<p align="center">
  <a href="https://central.sonatype.com/artifact/io.github.capibr/capibr-core"><img src="https://img.shields.io/maven-central/v/io.github.capibr/capibr-core?style=flat-square&color=1F9D55&label=maven%20central" alt="Versão no Maven Central"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/capibr/br/ci.yml?branch=main&style=flat-square&label=CI" alt="CI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/badge/cobertura-100%25-1F9D55?style=flat-square" alt="Cobertura 100%"></a>
  <a href="https://openjdk.org"><img src="https://img.shields.io/badge/java-17%2B-15402A?style=flat-square" alt="Java 17 ou mais recente"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/licen%C3%A7a-MIT-0E2A1B?style=flat-square" alt="Licença MIT"></a>
</p>

<p align="center">
  <a href="https://capibr.github.io/bibliotecas/core"><b>Documentação</b></a> ·
  <a href="../../js/core">TypeScript</a> ·
  <a href="../../php/core">PHP</a> ·
  <a href="../../python/core">Python</a>
</p>

<br>

Você só precisa dela diretamente para escrever um validador novo; os pacotes de documento (como
[`capibr-cpf`](../cpf)) já a trazem como dependência.

## Instalação

<!-- x-release-please-start-version -->

Maven:

```xml
<dependency>
    <groupId>io.github.capibr</groupId>
    <artifactId>capibr-core</artifactId>
    <version>0.1.0</version>
</dependency>
```

Gradle:

```kotlin
implementation("io.github.capibr:capibr-core:0.1.0")
```

<!-- x-release-please-end -->

Java 17 ou mais recente, sem dependências. O jar é um módulo (`io.github.capibr.core`) e também
funciona no classpath.

## Uso

Um validador estende `AbstractValidatableDocument` e implementa `doValidate()`, que devolve um
`Optional` vazio quando o valor é válido ou o `ReasonCode` que se aplica:

```java
import io.github.capibr.core.AbstractValidatableDocument;
import io.github.capibr.core.ReasonCode;
import java.util.Optional;

final class LicensePlate extends AbstractValidatableDocument {
    LicensePlate(String value) {
        super(value);
    }

    @Override
    protected String documentName() {
        return "license-plate";
    }

    @Override
    protected Optional<ReasonCode> doValidate() {
        return strip().length() == 7 ? Optional.empty() : Optional.of(ReasonCode.WRONG_LENGTH);
    }
}

new LicensePlate("ABC-1234").validate().reason(); // ReasonCode.WRONG_LENGTH
```

A classe base cuida das listas de permissão e de bloqueio, de `isValid()`, de `validateOrFail()`
e da montagem do resultado.

## API

Tudo no pacote `io.github.capibr.core`:

| Nome                          | O que é                                                                                                                                      |
| ----------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------- |
| `AbstractValidatableDocument` | Base dos validadores: `validate()`, `isValid()`, `validateOrFail()`, `allowList()`, `denyList()`, `raw()`, `strip()`, `format()`             |
| `ValidatableDocument`         | O contrato (uma interface) que a classe base cumpre                                                                                          |
| `ReasonCode`                  | Enum dos motivos; `code()` (e `toString()`) devolve o código da spec: `invalid_format`, `wrong_length`, `bad_check_digit`, `unknown_uf`, ... |
| `ValidationResult`            | Record imutável com `valid()`, `reason()`, `normalized()` e `meta()`; `toMap()` devolve o mesmo formato do objeto do TypeScript              |
| `DocumentMeta`                | Record dos metadados (`uf`, `type`, `brand`, `keyType`, `isHeadOffice`, `isAlphanumeric`, `pattern`), montado com `DocumentMeta.builder()`   |
| `ValidationException`         | Lançada por `validateOrFail()` (não checada), com `document()`, `reason()` e `normalized()`; a mensagem é `"cpf: bad_check_digit"`           |
| `Uf`                          | `Uf.normalize()`, a regra de UF de todos os pacotes (abaixo), e `Uf.ALL`, as 27 siglas em ordem alfabética                                   |
| `RandomSource`                | `randomInt`, `randomDigits` e a fonte dos números: `useSource`, `withSource` e `fromUnitInterval`, para gerar documentos de teste repetíveis |

O que uma subclasse pode sobrescrever: `doValidate()` e `documentName()` (obrigatórios),
`extractMeta()`, `sanitize()` (por padrão tira tudo o que não é dígito de 0 a 9) e `mask()` (por
padrão não aplica máscara).

`Uf.normalize(value)` lê a sigla de um estado como todo pacote que recebe uma UF (`ie`, `holidays`,
`business-days`, `ddd`, `rg`, `ibge`, `fake-data`): tira das pontas só espaço, tabulação, quebra de
linha, retorno de carro, NUL e tabulação vertical (o que o `trim()` do PHP tira), põe em maiúscula
só as letras ASCII e exige uma das 27 UFs; devolve a sigla num `Optional`, vazio quando o valor não
indica estado (ou é `null`). Assim `" sp "` vale `"SP"`, mas `"S P"`, uma sigla com espaço sem
quebra (U+00A0) e `"ＳＰ"` (letras de largura total) não valem. `holidays` não depende do core e
repete a mesma regra.

Um valor `null` não lança exceção: `validate()` devolve `invalid_format`, como as outras
linguagens fazem com um valor que não é texto.

### Geração repetível

Todo gerador sorteia por `RandomSource.randomInt(min, max)`, na mesma ordem e com os mesmos
intervalos das outras linguagens. Para repetir uma sequência, troque a fonte:

```java
import io.github.capibr.core.RandomSource;
import io.github.capibr.cpf.Cpf;

RandomSource.useSource(RandomSource.fromUnitInterval(new java.util.Random(42)::nextDouble));
Cpf.generate(); // sempre o mesmo CPF para a semente 42
RandomSource.useSource(null); // volta ao SecureRandom

// Ou só durante uma chamada, restaurando a fonte anterior no fim:
var seeded = RandomSource.fromUnitInterval(new java.util.Random(7)::nextDouble);
String cpf = RandomSource.withSource(seeded, () -> Cpf.generate());
```

`fromUnitInterval` faz a mesma conta do `randomInt()` do TypeScript
(`min + floor(x * (max - min + 1))`): alimentado com os mesmos números do `Math.random()`, dá os
mesmos sorteios. A fonte vale para a JVM inteira, como nas outras linguagens: troque-a em testes,
não em código de produção concorrente.

## Decisões da versão Java

- **Coordenadas**: `io.github.capibr:capibr-<nome>`, pacotes Java `io.github.capibr.<nome>`,
  módulo JPMS com o mesmo nome. O groupId `io.github.capibr` é o que o Maven Central deixa
  verificar pela organização `capibr` do GitHub.
- **Java 17** como mínimo (`release 17`), testado também no 21 e no 25. Sem dependência em tempo
  de execução além do `capibr-core`; nos pacotes de documento ela é uma faixa
  (`[0.1.0,0.2)`), o `^0.1` do npm e do Composer.
- **Nomes**: os da API do TypeScript, em camelCase (`isValid`, `allowList`, `validateOrFail`),
  com as constantes do enum em maiúsculas (`ReasonCode.BAD_CHECK_DIGIT`), cujo `code()` é a
  string da spec.
- **Métodos estáticos no lugar das funções soltas**: `Cpf.validate(v)`, `Cpf.isValid(v)`,
  `Cpf.format(v)`, `Cpf.strip(v)` e `Cpf.generate(formatted)`, ao lado dos métodos de instância
  (`new Cpf(v).allowList(...).validate()`). Os métodos de lista devolvem a própria classe
  (`Cpf`, `Cnpj`) para encadear.
- **`null`** faz o papel do "valor que não é texto" das outras linguagens: `invalid_format`.
  `doValidate()` devolve `Optional<ReasonCode>`; `ValidationResult.reason()` e `meta()` são
  `null` quando não se aplicam, como na spec.
- **Unicode**: as mesmas armadilhas do Python. Dígitos e letras são só os ASCII (`0`-`9`,
  `A`-`Z`), sem `Character.isDigit` nem `toUpperCase()`; as máscaras usam correspondência
  completa (`Matcher.matches()`, que não aceita a quebra de linha final que `$` aceitaria); onde
  a spec conta bytes (o tamanho do CNPJ), conta-se em UTF-8, com um surrogate solto valendo 3
  bytes, como o U+FFFD do `TextEncoder`.
- **Gates**: JUnit 6 com cobertura de 100% de linhas, branches e métodos (JaCoCo), testes de
  paridade que leem `spec/` (com Gson, só nos testes), mutação com PIT em 100% de mutantes
  mortos, Error Prone com todo aviso como erro e google-java-format (estilo AOSP: 4 espaços, 100
  colunas) pelo Spotless. Error Prone e google-java-format rodam no JDK 21 ou mais recente.

## Licença

[MIT](LICENSE) · Parte da [Capibr](https://github.com/capibr), ferramentas abertas para o que só
existe no Brasil.
