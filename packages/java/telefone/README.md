<p align="center"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="72" alt="Capibr"></p>

# capibr-telefone (Java)

Validação, formatação e geração de números de telefone do Brasil para Java pelas regras de
numeração da Anatel: fixo, celular, satélite, 0300, 0303, 0500, 0800, 0900 e os códigos de
utilidade pública e de emergência. Informa o tipo, o DDD e a UF. A mesma API existe em TypeScript
([`@capibr/telefone`](https://github.com/capibr/br/tree/main/packages/js/telefone)), em PHP
([`capibr/telefone`](https://github.com/capibr/br/tree/main/packages/php/telefone)) e em Python
([`capibr-telefone`](https://github.com/capibr/br/tree/main/packages/python/telefone)).

**Documentação completa: [capibr.github.io/bibliotecas/telefone](https://capibr.github.io/bibliotecas/telefone)**

## Instalação

Maven:

```xml
<dependency>
    <groupId>io.github.capibr</groupId>
    <artifactId>capibr-telefone</artifactId>
    <version>0.1.0</version>
</dependency>
```

Gradle:

```kotlin
implementation("io.github.capibr:capibr-telefone:0.1.0")
```

Java 17 ou mais recente. Depende de [`capibr-core`](../core) e [`capibr-ddd`](../ddd). O jar é o
módulo `io.github.capibr.telefone`, que já traz o `io.github.capibr.ddd` e o
`io.github.capibr.core` (`requires transitive`).

## Uso

```java
import io.github.capibr.telefone.Telefone;
import io.github.capibr.telefone.TelefoneType;

Telefone.isValid("+55 (11) 98765-4321"); // true
Telefone.format("11987654321");          // "(11) 98765-4321"
Telefone.formatE164("(11) 2345-6789");   // "+551123456789"
Telefone.info("0800 123 4567");
// Optional[TelefoneInfo[type=toll_free, ddd=null, uf=null]]
Telefone.validate("(52) 3333-4444").reason(); // ReasonCode.UNKNOWN_UF
Telefone.generate(TelefoneType.LANDLINE, "61", true); // um fixo de Brasília, com máscara
```

## API

| Java                                      | TypeScript                       | O que faz                                                                             |
| ----------------------------------------- | -------------------------------- | ------------------------------------------------------------------------------------- |
| `Telefone.isValid(v)`                     | `isValid(v)`                     | `true` quando é um número válido                                                      |
| `Telefone.validate(v)`                    | `validate(v)`                    | `ValidationResult`; `meta()` traz `type()` e `uf()`                                   |
| `Telefone.info(v)`                        | `info(v)`                        | `Optional<TelefoneInfo>` com `type`, `ddd` e `uf`, vazio quando o número não é válido |
| `Telefone.format(v)`                      | `format(v)`                      | `(11) 2345-6789`, `(11) 98765-4321`, `0800 123 4567`                                  |
| `Telefone.formatE164(v)`                  | `formatE164(v)`                  | `+5511987654321` para números com DDD                                                 |
| `Telefone.strip(v)`                       | `strip(v)`                       | A forma nacional sem separadores, código do país e prefixos                           |
| `Telefone.generate(type, ddd, formatted)` | `generate(type, ddd, formatted)` | Um número válido do tipo, para dados de teste                                         |
| `new Telefone(v)`                         | `new Telefone(v)`                | Mesmo comportamento, com `allowList()`, `denyList()`, `validateOrFail()` e `raw()`    |

O tipo é o enum `TelefoneType` (`LANDLINE`, `MOBILE`, `SATELLITE`, `SHARED_COST`, `DONATION`,
`TOLL_FREE`, `PREMIUM_RATE`, `EMERGENCY` e `PUBLIC_UTILITY`, com `code()` igual ao texto do
TypeScript, que é o da tabela abaixo). `generate()` tem as versões `generate()` (celular),
`generate(type)`, `generate(type, formatted)` e `generate(type, ddd, formatted)`, com o DDD como
texto (`null` sorteia um em vigor) ou como `int`. Um DDD fora de vigor lança `ValidationException`
(motivo `unknown_uf`), e um tipo `null` lança `IllegalArgumentException`. `TelefoneInfo` é um
record com `type`, `ddd` e `uf`; `toMap()` dá os nomes e os valores do TypeScript. A lista de
códigos de utilidade pública (`ShortCodes.java`) é gerada de
`packages/js/telefone/scripts/codigos-utilidade-publica.json`, a mesma fonte do TypeScript, do PHP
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

Motivos de rejeição, na ordem em que são verificados (as listas vêm antes):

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
  `packages/js/telefone/scripts/codigos-utilidade-publica.json` e `java scripts/GenerateTables.java`
  gera `ShortCodes.java`.
- Os DDDs vêm de [`capibr-ddd`](../ddd), que cita as próprias fontes.

## Licença

[MIT](LICENSE)
