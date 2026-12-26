<p align="center">
  <a href="https://capibr.github.io/bibliotecas/phone"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="96" alt="Capi, a capivara da Capibr"></a>
</p>

<h1 align="center">capibr-phone (Java)</h1>

<p align="center">
  <strong>Validação, formatação e geração de telefones, pelas regras da Anatel, para Java.</strong><br>
  Offline, sem dependências de terceiros e com a mesma API em TypeScript, PHP e Python.
</p>

<p align="center">
  <a href="https://central.sonatype.com/artifact/io.github.capibr/capibr-phone"><img src="https://img.shields.io/maven-central/v/io.github.capibr/capibr-phone?style=flat-square&color=1F9D55&label=maven%20central" alt="Versão no Maven Central"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/capibr/br/ci.yml?branch=main&style=flat-square&label=CI" alt="CI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/badge/cobertura-100%25-1F9D55?style=flat-square" alt="Cobertura 100%"></a>
  <a href="https://openjdk.org"><img src="https://img.shields.io/badge/java-17%2B-15402A?style=flat-square" alt="Java 17 ou mais recente"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/licen%C3%A7a-MIT-0E2A1B?style=flat-square" alt="Licença MIT"></a>
</p>

<p align="center">
  <a href="https://capibr.github.io/bibliotecas/phone"><b>Documentação</b></a> ·
  <a href="https://capibr.github.io/ferramentas/#phone">Testar no navegador</a> ·
  <a href="../../js/phone">TypeScript</a> ·
  <a href="../../php/phone">PHP</a> ·
  <a href="../../python/phone">Python</a>
</p>

<br>

Cobre fixo, celular, satélite, os números não geográficos (0300, 0303, 0500, 0800 e 0900) e os
códigos de serviços de utilidade pública e de emergência (190, 192, 193 e outros), pelo plano de
numeração da Anatel. Informa o tipo, o DDD e a UF.

## Instalação

<!-- x-release-please-start-version -->

Maven:

```xml
<dependency>
    <groupId>io.github.capibr</groupId>
    <artifactId>capibr-phone</artifactId>
    <version>0.1.1</version>
</dependency>
```

Gradle:

```kotlin
implementation("io.github.capibr:capibr-phone:0.1.1")
```

<!-- x-release-please-end -->

Java 17 ou mais recente. Depende de [`capibr-core`](../core) e [`capibr-ddd`](../ddd). O jar é o
módulo `io.github.capibr.phone`, que já traz o `io.github.capibr.ddd` e o
`io.github.capibr.core` (`requires transitive`).

## Uso

```java
import io.github.capibr.phone.Phone;
import io.github.capibr.phone.PhoneType;

Phone.isValid("+55 (11) 98765-4321"); // true
Phone.format("11987654321");          // "(11) 98765-4321"
Phone.formatE164("(11) 2345-6789");   // "+551123456789"
Phone.info("0800 123 4567");
// Optional[PhoneInfo[type=toll_free, ddd=null, uf=null]]
Phone.validate("(52) 3333-4444").reason(); // ReasonCode.UNKNOWN_UF
Phone.generate(PhoneType.LANDLINE, "61", true); // um fixo de Brasília, com máscara
```

## API

| Java                                   | TypeScript                       | O que faz                                                                          |
| -------------------------------------- | -------------------------------- | ---------------------------------------------------------------------------------- |
| `Phone.isValid(v)`                     | `isValid(v)`                     | `true` quando é um número válido                                                   |
| `Phone.validate(v)`                    | `validate(v)`                    | `ValidationResult`; `meta()` traz `type()` e `uf()`                                |
| `Phone.info(v)`                        | `info(v)`                        | `Optional<PhoneInfo>` com `type`, `ddd` e `uf`, vazio quando o número não é válido |
| `Phone.format(v)`                      | `format(v)`                      | `(11) 2345-6789`, `(11) 98765-4321`, `0800 123 4567`                               |
| `Phone.formatE164(v)`                  | `formatE164(v)`                  | `+5511987654321` para números com DDD                                              |
| `Phone.strip(v)`                       | `strip(v)`                       | A forma nacional sem separadores, código do país e prefixos                        |
| `Phone.generate(type, ddd, formatted)` | `generate(type, ddd, formatted)` | Um número válido do tipo, para dados de teste                                      |
| `new Phone(v)`                         | `new Phone(v)`                   | Mesmo comportamento, com `allowList()`, `denyList()`, `validateOrFail()` e `raw()` |

O tipo é o enum `PhoneType` (`LANDLINE`, `MOBILE`, `SATELLITE`, `SHARED_COST`, `DONATION`,
`TOLL_FREE`, `PREMIUM_RATE`, `EMERGENCY` e `PUBLIC_UTILITY`, com `code()` igual ao texto do
TypeScript, que é o da tabela abaixo). `generate()` tem as versões `generate()` (celular),
`generate(type)`, `generate(type, formatted)` e `generate(type, ddd, formatted)`, com o DDD como
texto (`null` sorteia um em vigor) ou como `int`. Um DDD fora de vigor lança `ValidationException`
(motivo `unknown_uf`), e um tipo `null` lança `IllegalArgumentException`. `PhoneInfo` é um
record com `type`, `ddd` e `uf`; `toMap()` dá os nomes e os valores do TypeScript. A lista de
códigos de utilidade pública (`ShortCodes.java`) é gerada de
`packages/js/phone/scripts/public-utility-codes.json`, a mesma fonte do TypeScript, do PHP
e do Python, por `java scripts/GenerateTables.java` (rodado em `packages/java`), e um teste confere
que as duas estão iguais.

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
  `packages/js/phone/scripts/public-utility-codes.json` e `java scripts/GenerateTables.java`
  gera `ShortCodes.java`.
- Os DDDs vêm de [`capibr-ddd`](../ddd), que cita as próprias fontes.

## Licença

[MIT](LICENSE) · Parte da [Capibr](https://github.com/capibr), ferramentas abertas para o que só
existe no Brasil.
