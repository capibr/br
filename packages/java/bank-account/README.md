<p align="center">
  <a href="https://capibr.github.io/bibliotecas/bank-account"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="96" alt="Capi, a capivara da Capibr"></a>
</p>

<h1 align="center">capibr-bank-account (Java)</h1>

<p align="center">
  <strong>Agência e conta com dígito verificador do Banco do Brasil, Santander, Bradesco e Itaú para Java.</strong><br>
  Offline, sem dependências de terceiros e com a mesma API em TypeScript, PHP e Python.
</p>

<p align="center">
  <a href="https://central.sonatype.com/artifact/io.github.capibr/capibr-bank-account"><img src="https://img.shields.io/maven-central/v/io.github.capibr/capibr-bank-account?style=flat-square&color=1F9D55&label=maven%20central" alt="Versão no Maven Central"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/capibr/br/ci.yml?branch=main&style=flat-square&label=CI" alt="CI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/badge/cobertura-100%25-1F9D55?style=flat-square" alt="Cobertura 100%"></a>
  <a href="https://openjdk.org"><img src="https://img.shields.io/badge/java-17%2B-15402A?style=flat-square" alt="Java 17 ou mais recente"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/licen%C3%A7a-MIT-0E2A1B?style=flat-square" alt="Licença MIT"></a>
</p>

<p align="center">
  <a href="https://capibr.github.io/bibliotecas/bank-account"><b>Documentação</b></a> ·
  <a href="https://capibr.github.io/ferramentas/#bank-account">Testar no navegador</a> ·
  <a href="../../js/bank-account">TypeScript</a> ·
  <a href="../../php/bank-account">PHP</a> ·
  <a href="../../python/bank-account">Python</a>
</p>

<br>

Valida, formata e gera agência e conta corrente pelas regras que os próprios bancos publicam: Banco
do Brasil (001), Santander (033), Bradesco (237) e Itaú (341). Um banco cuja regra o pacote não
implementa é `unsupported_bank`, nunca válido.

## Instalação

<!-- x-release-please-start-version -->

Maven:

```xml
<dependency>
    <groupId>io.github.capibr</groupId>
    <artifactId>capibr-bank-account</artifactId>
    <version>0.1.0</version>
</dependency>
```

Gradle:

```kotlin
implementation("io.github.capibr:capibr-bank-account:0.1.0")
```

<!-- x-release-please-end -->

Java 17 ou mais recente. Sem dependências além de [`capibr-core`](../core). O jar é o módulo
`io.github.capibr.bankaccount`, que já traz o `io.github.capibr.core` (`requires transitive`).

## Uso

```java
import io.github.capibr.bankaccount.BankAccount;
import io.github.capibr.bankaccount.BankAccountResult;

BankAccount.isValid("001", "1234-3", "12345678-9"); // true

BankAccountResult result = BankAccount.validate(341, "0057", "72192-1");
result.reason(); // BankAccountReason.BAD_CHECK_DIGIT (code() é "bad_check_digit")
result.field();  // BankAccountField.ACCOUNT (code() é "account")

BankAccount.format("033", "2001", "1038237-7");
// BranchAndAccount[branch=2001, account=01038237-7]
BankAccount.supportedBanks();     // [001, 033, 237, 341]
BankAccount.generate("237", true); // uma agência e uma conta válidas do Bradesco
```

## API

| Java                                          | TypeScript                        | O que faz                                                                                    |
| --------------------------------------------- | --------------------------------- | -------------------------------------------------------------------------------------------- |
| `BankAccount.validate(bank, branch, account)` | `validate(bank, branch, account)` | `BankAccountResult` com `valid()`, `reason()`, `field()`, `bank()`, `branch()` e `account()` |
| `BankAccount.isValid(bank, branch, account)`  | `isValid(bank, branch, account)`  | `true` quando agência e conta são válidas, dígitos incluídos                                 |
| `BankAccount.format(bank, branch, account)`   | `format(bank, branch, account)`   | `BranchAndAccount` no leiaute do banco                                                       |
| `BankAccount.strip(value)`                    | `strip(value)`                    | Tira espaços, pontos e hífens e põe as letras ASCII em maiúscula                             |
| `BankAccount.generate(bank, formatted)`       | `generate(bank, formatted)`       | `BranchAndAccount` válida, para dados de teste (`generate(bank)` vem sem máscara)            |
| `BankAccount.supportedBanks()`                | `supportedBanks()`                | Os códigos COMPE dos bancos suportados                                                       |
| `BankAccount.isSupported(bank)`               | `isSupported(bank)`               | `true` para um banco suportado (`1`, `"001"`, `" 341 "`)                                     |

`reason()` é o enum `BankAccountReason` (`INVALID_FORMAT`, `WRONG_LENGTH`, `BAD_CHECK_DIGIT` ou
`UNSUPPORTED_BANK`) e `field()` o enum `BankAccountField` (`BANK`, `BRANCH` ou `ACCOUNT`), os dois
`null` quando o resultado é válido e com `code()` igual ao texto do TypeScript. `toMap()`, em
`BankAccountResult` e em `BranchAndAccount`, dá os nomes e os valores do TypeScript. Um banco não
suportado em `generate()` lança `IllegalArgumentException`.

`bank` é o código COMPE, como `int` (`1`, `341`) ou texto (`"001"`, `" 341 "`), em todos os
métodos. A agência tem 4 dígitos, mais o dígito verificador (DV) no Banco do Brasil e no Bradesco.
A conta vai com o dígito verificador e pode vir sem os zeros à esquerda.

Motivos (`reason`), na ordem em que são verificados: `unsupported_bank` (o banco não está na
lista ou o código não tem a forma de um), depois a agência e a conta, cada uma com
`invalid_format` (caractere que não cabe), `wrong_length` (quantidade de dígitos errada) e
`bad_check_digit`. `field()` diz a qual entrada o motivo se refere: `bank`, `branch` ou `account`.

| Banco               | Agência        | Conta                    | Letra no dígito |
| ------------------- | -------------- | ------------------------ | --------------- |
| 001 Banco do Brasil | 4 dígitos + DV | até 8 dígitos + DV       | `X`             |
| 033 Santander       | 4 dígitos      | até 8 dígitos + DV       | não             |
| 237 Bradesco        | 4 dígitos + DV | até 7 dígitos + DV       | `P`             |
| 341 Itaú            | 4 dígitos      | até 5 dígitos + DV (DAC) | não             |

A validação confere a forma e os dígitos, não se a conta existe.

## Fontes

Só entram bancos cuja regra está escrita num documento do próprio banco.

- **Banco do Brasil**: _Especificações Técnicas para Confecção de Bloqueto de Cobrança do Banco
  do Brasil_, versão 1, 30/05/2007, Anexo 9 (módulo 11, usado para o "código do cedente", que é
  a conta, e para o prefixo da agência; pesos de 9 a 2 da direita para a esquerda, o dígito é o
  resto da divisão por 11 e o resto 10 vira `X`). Lido na
  [cópia publicada pela TOTVS](https://tdn.totvs.com/download/attachments/271857827/Doc5175Bloqueto.pdf?api=v2).
- **Bradesco**: [_Manual de Procedimentos Pag-For Bradesco_](https://banco.bradesco/assets/pessoajuridica/pdf/4008-523-0096-MP-Pag-For-Bradesco-Pagamento-Escritural-a-Fornecedores.pdf),
  nº 4008-523-0096, versão 15, 16/06/2017, "Cálculo do dígito de controle da agência e C/C
  Bradesco" (módulo 11 com pesos de 2 a 7; resto 0 dá 0 e resto 1 dá 0 ou `P`; exemplo da
  agência 9999-6).
- **Itaú**: [_Cobrança Bancária, Layout de Arquivos CNAB 400_](https://download.itau.com.br/bankline/layout_cobranca_400bytes_cnab_itau.pdf),
  janeiro de 2017: o campo "DAC [Agência/Conta Corrente]" do código de barras, pelo módulo 10
  do manual (nota 23: pesos 2 e 1 da direita para a esquerda, soma dos algarismos dos produtos,
  10 menos o resto da divisão por 10).
- **Santander**: [_Layout de Arquivo, Débito Automático 150 posições_](https://cms.santander.com.br/sites/WPS/documentos/arq-layout-de-arquivos-download-debito-v5/26-05-19_191016_layout+_+debito-automatico-150-santander-febraban-%28versao-05-de-04-2026%29.pdf),
  versão 05, abril de 2026, "Cálculo do dígito verificador (DV) da conta corrente" (agência,
  `00` e conta pelos pesos 9,7,3,1,0,0,9,7,1,3,1,9,7,3; exemplo 2001 / 01038237-7).

A Caixa (104) ficou de fora: não encontramos a regra do dígito da conta num documento da
própria Caixa.

## Licença

[MIT](LICENSE) · Parte da [Capibr](https://github.com/capibr), ferramentas abertas para o que só
existe no Brasil.
