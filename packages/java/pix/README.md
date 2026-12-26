<p align="center">
  <a href="https://capibr.github.io/bibliotecas/pix"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="96" alt="Capi, a capivara da Capibr"></a>
</p>

<h1 align="center">capibr-pix (Java)</h1>

<p align="center">
  <strong>Validação e geração de chaves PIX para Java.</strong><br>
  Offline, sem dependências de terceiros e com a mesma API em TypeScript, PHP e Python.
</p>

<p align="center">
  <a href="https://central.sonatype.com/artifact/io.github.capibr/capibr-pix"><img src="https://img.shields.io/maven-central/v/io.github.capibr/capibr-pix?style=flat-square&color=1F9D55&label=maven%20central" alt="Versão no Maven Central"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/capibr/br/ci.yml?branch=main&style=flat-square&label=CI" alt="CI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/badge/cobertura-100%25-1F9D55?style=flat-square" alt="Cobertura 100%"></a>
  <a href="https://openjdk.org"><img src="https://img.shields.io/badge/java-17%2B-15402A?style=flat-square" alt="Java 17 ou mais recente"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/licen%C3%A7a-MIT-0E2A1B?style=flat-square" alt="Licença MIT"></a>
</p>

<p align="center">
  <a href="https://capibr.github.io/bibliotecas/pix"><b>Documentação</b></a> ·
  <a href="https://capibr.github.io/ferramentas/#validador-de-chave-pix">Testar no navegador</a> ·
  <a href="../../js/pix">TypeScript</a> ·
  <a href="../../php/pix">PHP</a> ·
  <a href="../../python/pix">Python</a>
</p>

<br>

Cobre os cinco tipos de chave: CPF, CNPJ, e-mail, telefone e chave aleatória (EVP). Descobre o tipo
da chave pelo formato, confere o dígito verificador das chaves CPF e CNPJ e devolve o tipo em
`meta().keyType()`. Não consulta o DICT do Banco Central, então não diz se a chave está cadastrada.

## Instalação

<!-- x-release-please-start-version -->

Maven:

```xml
<dependency>
    <groupId>io.github.capibr</groupId>
    <artifactId>capibr-pix</artifactId>
    <version>0.1.0</version>
</dependency>
```

Gradle:

```kotlin
implementation("io.github.capibr:capibr-pix:0.1.0")
```

<!-- x-release-please-end -->

Java 17 ou mais recente. Depende de [`capibr-core`](../core), [`capibr-cpf`](../cpf) e
[`capibr-cnpj`](../cnpj). O jar é o módulo `io.github.capibr.pix`, que já traz o
`io.github.capibr.core` (`requires transitive`).

## Uso

```java
import io.github.capibr.pix.Pix;
import io.github.capibr.pix.PixKeyType;

Pix.isValid("52998224725");                                            // true (CPF)
Pix.isValid("pix@bcb.gov.br");                                         // true (e-mail)
Pix.isValid("+5511987654321");                                         // true (telefone)
Pix.isValid("529.982.247-25");                                         // false (a chave CPF vai sem máscara)
Pix.strip(" pix@bcb.gov.br ");                                         // "pix@bcb.gov.br"
Pix.generate();                                                        // uma chave aleatória (EVP)
Pix.generate(PixKeyType.PHONE);                                        // um celular brasileiro em E.164
Pix.validate("550e8400-e29b-41d4-a716-446655440000").meta().keyType(); // "evp"
```

Com o objeto você tem listas de permissão e de bloqueio e a versão que lança exceção:

```java
import io.github.capibr.core.ValidationException;

new Pix("pix@bcb.gov.br").denyList(" pix@bcb.gov.br ").validate().reason(); // ReasonCode.DENIED
new Pix("abc").allowList("abc").isValid();                                  // true

try {
    new Pix("52998224724").validateOrFail();
} catch (ValidationException e) {
    e.reason(); // ReasonCode.BAD_CHECK_DIGIT
}
```

As listas comparam a chave sem os espaços em volta. A lista de permissão vence tudo, e um valor
aceito por ela não traz `meta`.

## API

| Java                 | TypeScript    | O que faz                                                                                              |
| -------------------- | ------------- | ------------------------------------------------------------------------------------------------------ |
| `Pix.isValid(v)`     | `isValid(v)`  | `true` quando é uma chave PIX válida de qualquer um dos cinco tipos                                    |
| `Pix.validate(v)`    | `validate(v)` | `ValidationResult` com `valid()`, `reason()`, `normalized()` e `meta()` (o tipo em `meta().keyType()`) |
| `Pix.format(v)`      | `format(v)`   | A chave não tem máscara: devolve a chave sem os espaços em volta                                       |
| `Pix.strip(v)`       | `strip(v)`    | Tira os espaços em volta; a chave fica como foi digitada                                               |
| `Pix.generate(type)` | `generate(t)` | Uma chave válida do tipo pedido, para dados de teste (`Pix.generate()` é uma EVP)                      |
| `PixKeyType`         | `PixKeyType`  | Os cinco tipos de chave; `code()` dá o texto (`"email"`)                                               |
| `new Pix(v)`         | `new Pix(v)`  | Mesmo comportamento, com `allowList()`, `denyList()`, `validateOrFail()` e `raw()`                     |

### Motivos de rejeição

Os valores de `ReasonCode`, na ordem em que são verificados (as listas vêm antes do formato):

| `reason`          | Quando                                                   |
| ----------------- | -------------------------------------------------------- |
| `invalid_format`  | O valor é `null`                                         |
| `denied`          | O valor está na lista de bloqueio                        |
| `invalid_format`  | O formato não é de nenhum dos cinco tipos                |
| `bad_check_digit` | Tem 11 ou 14 dígitos, mas não é um CPF ou um CNPJ válido |

Algumas decisões de formato, iguais em todas as linguagens:

- CPF e CNPJ entram só com dígitos, como o DICT guarda: `"529.982.247-25"` é `invalid_format`. Um
  CPF ou CNPJ com todos os dígitos iguais é `bad_check_digit`.
- O CNPJ alfanumérico ainda não é aceito como chave: só 14 dígitos contam como CNPJ.
- O telefone segue o E.164 em geral, sem exigir o `+55`.
- A chave e-mail, depois de aparadas as pontas (o que o `trim()` do PHP tira), tem de 5 a 77 bytes
  em UTF-8 (`"é"` conta como 2) e a forma `local@domínio`: a parte local tem ao menos um caractere,
  há um único `@`, e o domínio tem ao menos um ponto com algum caractere antes e depois dele.
  Nenhuma parte pode ter outro `@` nem espaço em branco ASCII (espaço, tabulação, quebra de linha,
  tabulação vertical, avanço de página, retorno de carro); qualquer outro caractere passa, inclusive
  letras acentuadas, aspas, pontos seguidos e o espaço sem quebra (U+00A0): `"ã@b.c"`, `"a..b@c.d"`
  e `"a@.b.c"` são aceitos, `"a@b."` e `"a@b@c.d"` não. A caixa das letras fica como veio, e nenhum
  DNS é consultado: é um formato prático, não a RFC 5322.

`Pix.generate(type)` gera chaves para dados de teste, que passam na validação mas não estão
cadastradas no DICT: CPF e CNPJ sem máscara, e-mail no domínio reservado `example.com`, telefone
celular brasileiro (`+55`, um DDD que existe e 9 dígitos começando por 9) e UUID versão 4 em
minúsculas. Um tipo `null` lança `IllegalArgumentException`. Para uma sequência repetível, passe uma
fonte com semente:
`RandomSource.useSource(RandomSource.fromUnitInterval(new java.util.Random(42)::nextDouble))` (veja
o [`capibr-core`](../core)).

## Tipos de chave

O tipo vem do formato, nesta ordem:

| `meta().keyType()` | Formato aceito                                                                                     |
| ------------------ | -------------------------------------------------------------------------------------------------- |
| `phone`            | Começa com `+`: formato E.164, `+` e de 3 a 15 dígitos, o primeiro diferente de zero               |
| `email`            | Tem `@`: `algo@algo.algo`, sem outro `@` nem espaço, com até 77 bytes                              |
| `evp`              | Chave aleatória: um UUID `8-4-4-4-12` em hexadecimal, maiúsculas ou minúsculas, de qualquer versão |
| `cpf`              | Exatamente 11 dígitos, sem máscara, com dígito verificador válido                                  |
| `cnpj`             | Exatamente 14 dígitos, sem máscara, com dígito verificador válido                                  |

A chave é comparada como foi digitada, sem os espaços em volta: tiram-se do começo e do fim o
espaço, a tabulação, a quebra de linha (`\n` e `\r`), o NUL e a tabulação vertical, os mesmos
caracteres que o `trim()` do PHP tira (o `strip()` e o `trim()` de `String` tiram outros). A chave
não tem máscara, então `format()` devolve o mesmo que `strip()`.

## Licença

[MIT](LICENSE) · Parte da [Capibr](https://github.com/capibr), ferramentas abertas para o que só
existe no Brasil.
