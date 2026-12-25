<p align="center">
  <a href="https://capibr.github.io/bibliotecas/pix-copia-e-cola"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="96" alt="Capi, a capivara da Capibr"></a>
</p>

<h1 align="center">capibr-pix-copia-e-cola (Java)</h1>

<p align="center">
  <strong>Leitura, validação e geração do Pix copia e cola (BR Code) para Java.</strong><br>
  Offline, sem dependências de terceiros e com a mesma API em TypeScript, PHP e Python.
</p>

<p align="center">
  <a href="https://central.sonatype.com/artifact/io.github.capibr/capibr-pix-copia-e-cola"><img src="https://img.shields.io/maven-central/v/io.github.capibr/capibr-pix-copia-e-cola?style=flat-square&color=1F9D55&label=maven%20central" alt="Versão no Maven Central"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/capibr/br/ci.yml?branch=main&style=flat-square&label=CI" alt="CI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/badge/cobertura-100%25-1F9D55?style=flat-square" alt="Cobertura 100%"></a>
  <a href="https://openjdk.org"><img src="https://img.shields.io/badge/java-17%2B-15402A?style=flat-square" alt="Java 17 ou mais recente"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/licen%C3%A7a-MIT-0E2A1B?style=flat-square" alt="Licença MIT"></a>
</p>

<p align="center">
  <a href="https://capibr.github.io/bibliotecas/pix-copia-e-cola"><b>Documentação</b></a> ·
  <a href="https://capibr.github.io/ferramentas/#pix-copia-e-cola">Testar no navegador</a> ·
  <a href="../../js/pix-copia-e-cola">TypeScript</a> ·
  <a href="../../php/pix-copia-e-cola">PHP</a> ·
  <a href="../../python/pix-copia-e-cola">Python</a>
</p>

<br>

O Pix copia e cola é o texto do BR Code (o mesmo do QR Code do Pix) que a pessoa cola no aplicativo
do banco. Confere a estrutura (ID, tamanho e valor de cada campo), os campos obrigatórios, a chave
PIX (pelo [`capibr-pix`](../pix)) e o CRC16, e devolve os campos lidos: chave, valor, recebedor,
cidade, txid e os demais. Não busca o payload de um código dinâmico nem consulta o DICT.

## Instalação

<!-- x-release-please-start-version -->

Maven:

```xml
<dependency>
    <groupId>io.github.capibr</groupId>
    <artifactId>capibr-pix-copia-e-cola</artifactId>
    <version>0.1.0</version>
</dependency>
```

Gradle:

```kotlin
implementation("io.github.capibr:capibr-pix-copia-e-cola:0.1.0")
```

<!-- x-release-please-end -->

Java 17 ou mais recente. Depende de [`capibr-core`](../core) e [`capibr-pix`](../pix) (que traz
`capibr-cpf` e `capibr-cnpj`). O jar é o módulo `io.github.capibr.pixcopiaecola`, que já traz o
`io.github.capibr.pix` e o `io.github.capibr.core` (`requires transitive`).

## Uso

```java
import io.github.capibr.pix.PixKeyType;
import io.github.capibr.pixcopiaecola.PixCopiaECola;
import io.github.capibr.pixcopiaecola.PixCopiaEColaInfo;
import io.github.capibr.pixcopiaecola.PixCopiaEColaOptions;

String code = PixCopiaECola.build(
        PixCopiaEColaOptions.of("pix@bcb.gov.br", "Fulano de Tal", "BRASILIA")
                .withAmountInCents(10050L)
                .withTxid("abc123"));
PixCopiaECola.isValid(code); // true

PixCopiaEColaInfo info = PixCopiaECola.parse(code).orElseThrow();
info.key();     // "pix@bcb.gov.br"
info.keyType(); // PixKeyType.EMAIL
info.amount();  // "100.50"
info.txid();    // "abc123"

PixCopiaECola.validate(code).meta().type(); // "static"
PixCopiaECola.generate(PixKeyType.CPF);     // um BR Code estático válido com uma chave CPF gerada
```

`build()` recebe um `PixCopiaEColaOptions`: `of(key, merchantName, merchantCity)` traz os campos
obrigatórios, e os métodos `withAmountInCents`, `withTxid` (`***` quando `null`),
`withAdditionalInfo`, `withPostalCode`, `withMerchantCategoryCode` (`0000` quando `null`) e
`withUnique` devolvem uma cópia com o campo trocado. O record também pode ser montado direto pelo
construtor, com os nove componentes na ordem do TypeScript. `build()` lança
`IllegalArgumentException` quando um campo não cabe no BR Code.

## API

| Java                           | TypeScript             | O que faz                                                                                        |
| ------------------------------ | ---------------------- | ------------------------------------------------------------------------------------------------ |
| `PixCopiaECola.isValid(v)`     | `isValid(v)`           | `true` quando é um BR Code válido                                                                |
| `PixCopiaECola.validate(v)`    | `validate(v)`          | `ValidationResult`; `meta().type()` é `static` ou `dynamic` e `meta().keyType()` o tipo da chave |
| `PixCopiaECola.format(v)`      | `format(v)`            | O código sem os espaços em volta (o BR Code não tem máscara); `strip(v)` faz o mesmo             |
| `PixCopiaECola.parse(v)`       | `parse(v)`             | `Optional<PixCopiaEColaInfo>` com os campos, vazio quando o código não é válido                  |
| `PixCopiaECola.build(options)` | `build(options)`       | Monta um BR Code estático a partir de um `PixCopiaEColaOptions`                                  |
| `PixCopiaECola.generate(type)` | `generate(type)`       | Um BR Code estático válido, para dados de teste (`generate()` usa uma chave aleatória, EVP)      |
| `new PixCopiaECola(v)`         | `new PixCopiaECola(v)` | Mesmo comportamento, com `allowList()`, `denyList()`, `validateOrFail()` e `raw()`               |

`PixCopiaEColaInfo` é um record com os componentes do TypeScript (`type`,
`pointOfInitiationMethod`, `key`, `keyType`, `url`, `additionalInfo`, `fss` e assim por diante); o
tipo é o enum `BrCodeType` (`STATIC` e `DYNAMIC`) e o tipo da chave é o `PixKeyType` do
[`capibr-pix`](../pix), os dois com `code()` igual ao texto do TypeScript. `toMap()` dá os nomes e
os valores do TypeScript. `generate(null)` lança `IllegalArgumentException`.

### Motivos de rejeição

Na ordem em que são verificados (as listas vêm antes):

| `reason`          | Quando                                                                                                                                                                                                                                                           |
| ----------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `invalid_format`  | O valor é `null`                                                                                                                                                                                                                                                 |
| `denied`          | O valor está na lista de bloqueio                                                                                                                                                                                                                                |
| `invalid_format`  | A estrutura não fecha: texto que não é Unicode, campo cortado, ID ou tamanho que não são dígitos, tamanho `00`, `00` que não vem primeiro, `63` que não vem por último, campo repetido, campo obrigatório faltando, template sem estrutura ou sem o campo do Pix |
| `wrong_length`    | Um campo com tamanho fora do permitido                                                                                                                                                                                                                           |
| `invalid_format`  | Um valor fora do permitido, sem chave nem URL, URL com protocolo ou chave Pix inválida                                                                                                                                                                           |
| `bad_check_digit` | A chave é um CPF ou CNPJ com dígito verificador errado, ou o CRC não bate                                                                                                                                                                                        |

`generate()` serve para dados de teste: a chave é gerada pelo `@capibr/pix` e não está no DICT, e o
recebedor é fictício.

## O que é conferido

O BR Code segue o padrão EMV de QR Code apresentado pelo recebedor, como o Banco Central o adota
para o Pix. Cada campo é um ID de 2 dígitos, um tamanho de 2 dígitos (de 01 a 99, contado em
caracteres) e o valor. Templates como o 26 e o 62 trazem outros campos dentro do valor.

- O campo `00` vem primeiro, com o valor `01`, e o `63` (CRC) vem por último. Nenhum campo se
  repete. Os campos `52`, `53`, `58`, `59`, `60` e `62` são obrigatórios.
- O campo do Pix é o primeiro template entre `26` e `51` com o GUI `br.gov.bcb.pix` (maiúsculas
  e minúsculas valem). Ele traz a chave (`01`, BR Code estático) ou a URL do payload (`25`, BR
  Code dinâmico), sem `http://` nem `https://`. Outros templates nessa faixa, de outros arranjos,
  são aceitos desde que tenham a estrutura de campos.
- Tamanhos: `00`, `01`, `52`, `53`, `58` e `63` têm tamanho fixo (2, 2, 4, 3, 2 e 4); `54` vai até
  13 caracteres, `59` (nome) até 25, `60` (cidade) até 15, o `fss` (`26-03`) tem 8 dígitos e o
  txid (`62-05`) vai até 25. Os limites da chave (77), do `additionalInfo` (72) e da URL (77) já
  decorrem do template de 99 caracteres com o GUI.
- Valores: `01` é `11` ou `12`; `52` tem 4 dígitos; `53` é `986` (real); `54` tem só dígitos e no
  máximo um ponto decimal e não é zero; `58` é `BR`; o CRC tem 4 dígitos hexadecimais; o txid é
  `***` (sem identificador) ou letras e dígitos; a chave é uma chave Pix válida, sem espaços em
  volta.
- O CRC é o CRC16-CCITT-FALSE (polinômio `0x1021`, valor inicial `0xFFFF`) sobre os bytes UTF-8 do
  código inteiro até `6304`, inclusive. O CRC escrito em minúsculas também é aceito.

Os tamanhos contam caracteres (pontos de código Unicode), como manda o padrão EMV: `SÃO PAULO`
tem 9. O código que não é texto Unicode válido é `invalid_format`. A validação não busca o payload
de um código dinâmico nem consulta a chave no DICT.

## Fontes

- Banco Central do Brasil, [Manual de Padrões para Iniciação do Pix](https://www.bcb.gov.br/content/estabilidadefinanceira/pix/Regulamento_Pix/II_ManualdePadroesparaIniciacaodoPix.pdf)
  (versão 2.11.0): o campo do Pix (`br.gov.bcb.pix`, GUI sem diferença entre maiúsculas e
  minúsculas, faixa `26` a `51`), chave, `additionalInfo`, `fss`, URL sem protocolo, txid de até 25
  letras e dígitos ou `***`, o CRC com `6304` incluído e os exemplos de BR Code estático e
  dinâmico usados nos testes.
- Banco Central do Brasil, [Manual BR Code, versão 2.0.1](https://www.bcb.gov.br/content/estabilidadefinanceira/spb_docs/ManualBRCode.pdf):
  a tabela de campos do BR Code (obrigatórios, tamanhos, `986` e `BR`) e o CRC16 com polinômio
  `1021` e valor inicial `FFFF`.
- EMVCo, EMV QR Code Specification for Payment Systems, Merchant-Presented Mode, versão 1.0:
  formato ID, tamanho e valor, tamanho contado em caracteres, `00` primeiro e `63` por último,
  `01` com `11` ou `12`, formato do valor (`54`) e cobertura do CRC. Lida na
  [cópia pública](https://mvallim.github.io/emv-qrcode/docs/EMVCo-Merchant-Presented-QR-Specification-v1-1.pdf);
  o original fica no site da EMVCo.

## Licença

[MIT](LICENSE) · Parte da [Capibr](https://github.com/capibr), ferramentas abertas para o que só
existe no Brasil.
