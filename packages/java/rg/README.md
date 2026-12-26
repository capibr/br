<p align="center">
  <a href="https://capibr.github.io/bibliotecas/rg"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="96" alt="Capi, a capivara da Capibr"></a>
</p>

<h1 align="center">capibr-rg (Java)</h1>

<p align="center">
  <strong>Validação, formatação e geração de RG e da Carteira de Identidade Nacional (CIN) para Java.</strong><br>
  Offline, sem dependências de terceiros e com a mesma API em TypeScript, PHP e Python.
</p>

<p align="center">
  <a href="https://central.sonatype.com/artifact/io.github.capibr/capibr-rg"><img src="https://img.shields.io/maven-central/v/io.github.capibr/capibr-rg?style=flat-square&color=1F9D55&label=maven%20central" alt="Versão no Maven Central"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/capibr/br/ci.yml?branch=main&style=flat-square&label=CI" alt="CI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/badge/cobertura-100%25-1F9D55?style=flat-square" alt="Cobertura 100%"></a>
  <a href="https://openjdk.org"><img src="https://img.shields.io/badge/java-17%2B-15402A?style=flat-square" alt="Java 17 ou mais recente"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/licen%C3%A7a-MIT-0E2A1B?style=flat-square" alt="Licença MIT"></a>
</p>

<p align="center">
  <a href="https://capibr.github.io/bibliotecas/rg"><b>Documentação</b></a> ·
  <a href="https://capibr.github.io/ferramentas/#rg">Testar no navegador</a> ·
  <a href="../../js/rg">TypeScript</a> ·
  <a href="../../php/rg">PHP</a> ·
  <a href="../../python/rg">Python</a>
</p>

<br>

## Instalação

<!-- x-release-please-start-version -->

Maven:

```xml
<dependency>
    <groupId>io.github.capibr</groupId>
    <artifactId>capibr-rg</artifactId>
    <version>0.1.1</version>
</dependency>
```

Gradle:

```kotlin
implementation("io.github.capibr:capibr-rg:0.1.1")
```

<!-- x-release-please-end -->

Java 17 ou mais recente. Depende de [`capibr-core`](../core) e [`capibr-cpf`](../cpf). O jar é o
módulo `io.github.capibr.rg`, que já traz o `io.github.capibr.core` (`requires transitive`).

## Uso

```java
import io.github.capibr.rg.Rg;
import io.github.capibr.rg.RgOptions;

RgOptions cin = RgOptions.defaults().withCin(true);

Rg.isValid("12.345.678-9"); // true (só o formato)
Rg.validate("12.345.678-9", RgOptions.defaults().withUf("sp")).meta().uf(); // "SP"
Rg.info("529.982.247-25", cin);
// Optional[RgInfo[type=cin, uf=null, checked=true]]
Rg.validate("529.982.247-24", cin).reason(); // ReasonCode.BAD_CHECK_DIGIT
Rg.format("52998224725", cin);               // "529.982.247-25"
Rg.generate();                               // 9 dígitos
Rg.generateCin(true);                        // um CPF com máscara
```

## API

| Java                        | TypeScript                           | O que faz                                                                           |
| --------------------------- | ------------------------------------ | ----------------------------------------------------------------------------------- |
| `Rg.isValid(v, options)`    | `isValid(v, options)`                | `true` quando o RG (ou a CIN, com `withCin(true)`) é válido                         |
| `Rg.validate(v, options)`   | `validate(v, options)`               | `ValidationResult`; `meta()` traz `uf()` e `type()` (`rg` ou `cin`)                 |
| `Rg.info(v, options)`       | `info(v, options)`                   | `Optional<RgInfo>` com `type`, `uf` e `checked`, vazio quando o número não é válido |
| `Rg.format(v, options)`     | `format(v, options)`                 | A CIN ganha a máscara do CPF; o RG volta sem separadores                            |
| `Rg.strip(v, options)`      | `strip(v, options)`                  | Tira os separadores                                                                 |
| `Rg.generate()`             | `generate()`                         | 9 dígitos, para dados de teste                                                      |
| `Rg.generateCin(formatted)` | `generate({ cin: true, formatted })` | Um CPF, para dados de teste (`generateCin()` vem sem máscara)                       |
| `new Rg(v, options)`        | `new Rg(v, options)`                 | Mesmo comportamento, com `allowList()`, `denyList()`, `validateOrFail()` e `raw()`  |

Cada método tem a versão sem `options`, que é `RgOptions.defaults()`: sem UF e sem CIN. As opções
são o record `RgOptions(uf, cin)`, e `withUf()` e `withCin()` devolvem uma cópia com o campo
trocado; `format()` e `strip()` ignoram a UF, como no TypeScript. `RgInfo` é um record com `type`
(o enum `RgType`, `RG` ou `CIN`, com `code()` igual ao texto do TypeScript), `uf` e `checked`;
`toMap()` dá os nomes e os valores do TypeScript.

A UF segue a regra de todos os pacotes Capibr (`Uf.normalize()` do `capibr-core`): das pontas saem
só espaço, tabulação, quebra de linha, retorno de carro, NUL e tabulação vertical (o que o `trim()`
do PHP tira), só as letras ASCII mudam de caixa e o resultado precisa ser uma das 27 UFs. Assim
`" sp "` vale `"SP"`, mas `"S P"`, uma sigla com espaço sem quebra (U+00A0) e `"ＳＰ"` (letras de
largura total) não valem.

### Motivos de rejeição

Na ordem em que são verificados (as listas vêm antes):

| `reason`          | Quando                                                         |
| ----------------- | -------------------------------------------------------------- |
| `invalid_format`  | O valor é `null`                                               |
| `denied`          | O valor está na lista de bloqueio                              |
| `invalid_format`  | RG com caractere que não é dígito, ou `X` fora do fim          |
| `wrong_length`    | RG com menos de 5 ou mais de 14 caracteres; CIN sem 11 dígitos |
| `known_invalid`   | CIN com os 11 dígitos iguais                                   |
| `bad_check_digit` | CIN com os dígitos verificadores do CPF errados                |
| `unknown_uf`      | `uf` não é sigla de estado                                     |

Os números gerados servem para testes: um RG gerado é só formato (nenhum dígito verificador
de estado é calculado), e uma CIN gerada pode coincidir com o CPF de uma pessoa real.

## O que é conferido, e o que não é

Leia esta parte antes de usar o pacote.

- **RG: só o formato.** Cada estado numera as próprias carteiras (a Lei nº 7.116/1983, art. 3º,
  alínea d, manda a carteira trazer o registro geral no órgão emitente, sem fixar formato nem
  dígito verificador), e nenhum
  estado publica uma regra de dígito verificador que pudéssemos confirmar numa fonte oficial.
  A regra de São Paulo (módulo 11 com `X`) circula em geradores e validadores na internet, mas
  não encontramos documento oficial que a descreva; RJ, MG e os demais estados também não.
  Por isso um RG é aceito quando, sem separadores, tem de 5 a 14 caracteres, todos dígitos,
  com um `X` opcional no fim. Esse intervalo é uma escolha do pacote para barrar o que
  claramente não é RG, não uma regra oficial. Um RG aceito pode não existir, e `checked` vem
  `false`.
- **CIN: o dígito verificador do CPF.** O número da Carteira de Identidade Nacional é o CPF
  (Decreto nº 10.977/2022, art. 3º; Lei nº 7.116/1983, art. 3º, § 1º, na redação da Lei
  nº 14.534/2023). Com `withCin(true)` o número é validado pelo
  [`capibr-cpf`](../cpf), com os dois dígitos verificadores, e `checked` vem `true`.
- **Estado.** A UF emissora é opcional. Quando vem, é devolvida em `meta().uf()`; uma sigla que não
  é de estado torna o número `unknown_uf`. A UF não muda a regra, já que nenhuma foi confirmada.

## Fontes

- [Lei nº 7.116, de 29 de agosto de 1983](https://www.planalto.gov.br/ccivil_03/leis/1980-1988/l7116.htm):
  art. 3º, alínea d (a carteira traz o registro geral no órgão emitente, sem formato fixado em
  lei), alínea h e § 1º, na redação da Lei nº 14.534/2023 (o número de inscrição no CPF é o
  registro geral dos documentos novos).
- [Decreto nº 10.977, de 23 de fevereiro de 2022](https://planalto.gov.br/ccivil_03/_Ato2019-2022/2022/Decreto/D10977.htm):
  art. 3º (o número de inscrição no CPF é o registro geral nacional da Carteira de Identidade),
  art. 11, IV, e art. 25 (as carteiras antigas valem por dez anos da entrada em vigor do
  decreto).
- A validação do CPF segue o [`capibr-cpf`](../cpf), que cita as próprias fontes.

## Licença

[MIT](LICENSE) · Parte da [Capibr](https://github.com/capibr), ferramentas abertas para o que só
existe no Brasil.
