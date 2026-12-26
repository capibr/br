<p align="center">
  <a href="https://capibr.github.io/bibliotecas/chave-nfe"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="96" alt="Capi, a capivara da Capibr"></a>
</p>

<h1 align="center">capibr-chave-nfe (Java)</h1>

<p align="center">
  <strong>Validação, formatação, leitura e geração da chave de acesso da NF-e e afins para Java.</strong><br>
  Offline, sem dependências de terceiros e com a mesma API em TypeScript, PHP e Python.
</p>

<p align="center">
  <a href="https://central.sonatype.com/artifact/io.github.capibr/capibr-chave-nfe"><img src="https://img.shields.io/maven-central/v/io.github.capibr/capibr-chave-nfe?style=flat-square&color=1F9D55&label=maven%20central" alt="Versão no Maven Central"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/capibr/br/ci.yml?branch=main&style=flat-square&label=CI" alt="CI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/badge/cobertura-100%25-1F9D55?style=flat-square" alt="Cobertura 100%"></a>
  <a href="https://openjdk.org"><img src="https://img.shields.io/badge/java-17%2B-15402A?style=flat-square" alt="Java 17 ou mais recente"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/licen%C3%A7a-MIT-0E2A1B?style=flat-square" alt="Licença MIT"></a>
</p>

<p align="center">
  <a href="https://capibr.github.io/bibliotecas/chave-nfe"><b>Documentação</b></a> ·
  <a href="https://capibr.github.io/ferramentas/#chave-nfe">Testar no navegador</a> ·
  <a href="../../js/chave-nfe">TypeScript</a> ·
  <a href="../../php/chave-nfe">PHP</a> ·
  <a href="../../python/chave-nfe">Python</a>
</p>

<br>

A chave de acesso tem 44 posições e o mesmo formato em todos estes documentos fiscais eletrônicos:
NF-e, NFC-e, CT-e, CT-e OS, MDF-e, BP-e, GTV-e, NF3e, NFCom, NFAg, NFGas e DC-e. Confere o tamanho,
os caracteres (letras só no CNPJ alfanumérico), a UF, o mês, o modelo, o dígito verificador e o CNPJ
ou CPF do emitente, e lê cada campo da chave.

## Instalação

<!-- x-release-please-start-version -->

Maven:

```xml
<dependency>
    <groupId>io.github.capibr</groupId>
    <artifactId>capibr-chave-nfe</artifactId>
    <version>0.1.1</version>
</dependency>
```

Gradle:

```kotlin
implementation("io.github.capibr:capibr-chave-nfe:0.1.1")
```

<!-- x-release-please-end -->

Java 17 ou mais recente. Depende de [`capibr-core`](../core), [`capibr-cpf`](../cpf) e
[`capibr-cnpj`](../cnpj). O jar é o módulo `io.github.capibr.chavenfe`, que já traz o
`io.github.capibr.core` (`requires transitive`).

## Uso

```java
import io.github.capibr.chavenfe.ChaveNfe;
import io.github.capibr.chavenfe.ChaveNfeInfo;

ChaveNfe.isValid("5206 0433 0099 1100 2506 5501 2000 0007 8002 6730 1615"); // true
ChaveNfe.format("52060433009911002506550120000007800267301615");
// "5206 0433 0099 1100 2506 5501 2000 0007 8002 6730 1615"

ChaveNfeInfo info = ChaveNfe.parse("52060433009911002506550120000007800267301615").orElseThrow();
info.uf();        // "GO"
info.year();      // 2006
info.month();     // 4
info.issuer();    // "33009911002506"
info.modelName(); // "NF-e"

ChaveNfe.validate("52060433009911002506550120000007800267301615").meta().type(); // "nfe"
ChaveNfe.generate("55", true);             // uma chave de NF-e, com máscara
ChaveNfe.generateAlphanumeric("65", true); // uma chave de NFC-e com CNPJ alfanumérico
```

## API

| Java                                              | TypeScript                         | O que faz                                                                                       |
| ------------------------------------------------- | ---------------------------------- | ----------------------------------------------------------------------------------------------- |
| `ChaveNfe.isValid(v)`                             | `isValid(v)`                       | `true` quando a chave é válida, com ou sem separadores                                          |
| `ChaveNfe.validate(v)`                            | `validate(v)`                      | `ValidationResult`; `meta()` traz `uf()`, `type()` (o modelo) e `isAlphanumeric()`              |
| `ChaveNfe.format(v)`                              | `format(v)`                        | Blocos de 4 caracteres; o resto volta sem separadores                                           |
| `ChaveNfe.strip(v)`                               | `strip(v)`                         | Tira espaços, pontos, barras e hífens e põe as letras ASCII em maiúscula                        |
| `ChaveNfe.parse(v)`                               | `parse(v)`                         | `Optional<ChaveNfeInfo>` com os campos da chave, vazio quando ela não é válida                  |
| `ChaveNfe.generate(model, formatted)`             | `generate(model, formatted)`       | Uma chave válida do modelo, para dados de teste (`generate()` é NF-e, modelo `55`, sem máscara) |
| `ChaveNfe.generateAlphanumeric(model, formatted)` | `generate(model, formatted, true)` | O mesmo, com o emitente num CNPJ alfanumérico                                                   |
| `new ChaveNfe(v)`                                 | `new ChaveNfe(v)`                  | Mesmo comportamento, com `allowList()`, `denyList()`, `validateOrFail()` e `raw()`              |

`ChaveNfeInfo` é um record com os componentes do TypeScript (`uf`, `ufCode`, `year`, `month`,
`issuer`, `issuerType`, `model`, `modelName`, `modelType`, `series`, `number`, `emissionType`,
`site`, `issuerKind`, `numericCode` e `checkDigit`); o tipo do emitente é o enum `IssuerType`
(`CNPJ` e `CPF`, com `code()` igual ao texto do TypeScript), e `toMap()` dá os nomes e os valores
do TypeScript. Um modelo fora da tabela abaixo, ou `null`, em `generate()` lança
`IllegalArgumentException`.

### Motivos de rejeição

Na ordem em que são verificados (as listas vêm antes do cálculo):

| `reason`          | Quando                                                                                |
| ----------------- | ------------------------------------------------------------------------------------- |
| `invalid_format`  | O valor é `null`                                                                      |
| `denied`          | O valor está na lista de bloqueio                                                     |
| `wrong_length`    | Não sobram 44 caracteres depois de tirar os separadores                               |
| `invalid_format`  | Uma letra fora das posições 7 a 18 ou um caractere fora de `0-9A-Z`                   |
| `unknown_uf`      | O `cUF` não é o código IBGE de uma das 27 UFs                                         |
| `invalid_format`  | O mês não vai de `01` a `12` ou o modelo não está na tabela abaixo                    |
| `bad_check_digit` | O dígito verificador da chave não bate, ou o emitente não é um CNPJ nem um CPF válido |

`generate()` serve para dados de teste: as chaves passam na validação, mas são aleatórias (sem
fonte criptográfica) e não correspondem a documento nenhum.

## A chave de acesso

| Posições | Campo                        | Tamanho |
| -------- | ---------------------------- | ------- |
| 1 a 2    | `cUF`, código IBGE da UF     | 2       |
| 3 a 6    | `AAMM`, ano e mês de emissão | 4       |
| 7 a 20   | CNPJ ou CPF do emitente      | 14      |
| 21 a 22  | `mod`, modelo                | 2       |
| 23 a 25  | `serie`                      | 3       |
| 26 a 34  | número do documento          | 9       |
| 35       | `tpEmis`, forma de emissão   | 1       |
| 36 a 43  | código numérico              | 8       |
| 44       | `cDV`, dígito verificador    | 1       |

Na NFCom, NF3e, NFAg e NFGas, a posição 36 é o `nSiteAutoriz` e o código numérico tem 7 dígitos.
Na DC-e, a posição 36 é o `tpEmit`, a 37 é o `nSiteAutoriz` e o código numérico tem 6 dígitos.

O emitente pessoa física entra com o CPF precedido de zeros até 14 posições. Quando as 14 posições
são um CNPJ válido, a chave é lida como CNPJ, mesmo que comece com `000`.

O **CNPJ alfanumérico** põe letras de `A` a `Z` nas 12 primeiras posições do CNPJ (posições 7 a 18
da chave); as demais posições continuam só com dígitos. O dígito verificador da chave usa o mesmo
módulo 11 de sempre, com cada caractere valendo o seu código ASCII menos 48 (`0` a `9` valem 0 a
9 e `A` a `Z` valem 17 a 42), pesos de 2 a 9 da direita para a esquerda, e `0` quando o resto é 0
ou 1. Letras minúsculas são aceitas e convertidas para maiúsculas.

Modelos aceitos:

| `mod` | Documento | `meta().type()` |
| ----- | --------- | --------------- |
| `55`  | NF-e      | `nfe`           |
| `57`  | CT-e      | `cte`           |
| `58`  | MDF-e     | `mdfe`          |
| `62`  | NFCom     | `nfcom`         |
| `63`  | BP-e      | `bpe`           |
| `64`  | GTV-e     | `gtve`          |
| `65`  | NFC-e     | `nfce`          |
| `66`  | NF3e      | `nf3e`          |
| `67`  | CT-e OS   | `cteos`         |
| `75`  | NFAg      | `nfag`          |
| `76`  | NFGas     | `nfgas`         |
| `99`  | DC-e      | `dce`           |

A forma de emissão (`tpEmis`) não é conferida: os valores mudam de um documento para outro.

## Fontes

- Portal de Manuais Online da SEFAZ do Paraná, [MOC da NF-e e da NFC-e](https://moc.sped.fazenda.pr.gov.br/NFe_NFCe/VisaoGeral.html),
  seção 2.2.6: composição da chave, CPF precedido de zeros, cálculo do dígito verificador e o
  exemplo `5206 0433 0099 1100 2506 5501 2000 0007 8002 6730 1615`.
- Os MOCs dos outros documentos no mesmo portal, com o modelo e a composição da chave de cada um:
  [CT-e, CT-e OS e GTV-e](https://moc.sped.fazenda.pr.gov.br/CTe/index.html),
  [MDF-e](https://moc.sped.fazenda.pr.gov.br/MDFe/VisaoGeral.html),
  [BP-e](https://moc.sped.fazenda.pr.gov.br/BPe/VisaoGeral.html),
  [NF3e](https://moc.sped.fazenda.pr.gov.br/NF3e/VisaoGeral.html),
  [NFCom](https://moc.sped.fazenda.pr.gov.br/NFCom/VisaoGeral.html),
  [NFAg](https://moc.sped.fazenda.pr.gov.br/NFAG/VisaoGeral.html),
  [NFGas](https://moc.sped.fazenda.pr.gov.br/NFGAS/VisaoGeral.html) e
  [DC-e](https://moc.sped.fazenda.pr.gov.br/DCe/index.html).
- [Nota Técnica Conjunta 2025.001, CNPJ Alfanumérico, versão 1.00](https://www.nfe.fazenda.gov.br/portal/exibirArquivo.aspx?conteudo=5ZkvIZt10mQ%3D)
  (Portal da NF-e): letras nas 12 primeiras posições do CNPJ na chave, o padrão
  `[0-9]{6}[A-Z0-9]{12}[0-9]{26}` e o dígito verificador com o código ASCII menos 48.
- [Nota Técnica 2025.001 do MDF-e, versão 1.03](https://www.cte.fazenda.gov.br/portal/exibirArquivo.aspx?conteudo=Dnq7ypJaNN4%3D):
  o mesmo padrão da chave com CNPJ alfanumérico.
- IBGE, [Códigos dos municípios](https://www.ibge.gov.br/explica/codigos-dos-municipios.php): os
  códigos das 27 UFs.

## Licença

[MIT](LICENSE) · Parte da [Capibr](https://github.com/capibr), ferramentas abertas para o que só
existe no Brasil.
