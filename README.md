<p align="center">
  <b>Português</b> · <a href="README.en.md">English</a>
</p>

<p align="center">
  <a href="https://capibr.github.io"><picture><source media="(prefers-color-scheme: dark)" srcset="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/wordmark-dark.svg"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/wordmark.svg" width="380" alt="Capibr"></picture></a>
</p>

<p align="center">
  <strong>Documentos brasileiros com a mesma API em TypeScript, PHP, Python e Java.</strong><br>
  CPF, CNPJ alfanumérico, PIX, boleto, chave de NF-e, feriados e mais: offline e sem dependências de terceiros.
</p>

<p align="center">
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/capibr/br/ci.yml?branch=main&style=flat-square&label=CI" alt="CI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/badge/cobertura-100%25-1F9D55?style=flat-square" alt="Cobertura 100%"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/badge/muta%C3%A7%C3%A3o-100%25-1F9D55?style=flat-square" alt="Mutação 100%"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/licen%C3%A7a-MIT-0E2A1B?style=flat-square" alt="Licença MIT"></a>
</p>

<p align="center">
  <a href="https://www.npmjs.com/org/capibr"><img src="https://img.shields.io/badge/npm-%40capibr-CB3837?style=flat-square&logo=npm" alt="npm @capibr"></a>
  <a href="https://packagist.org/packages/capibr/"><img src="https://img.shields.io/badge/packagist-capibr-F28D1A?style=flat-square&logo=packagist&logoColor=white" alt="Packagist capibr"></a>
  <a href="https://pypi.org/search/?q=capibr"><img src="https://img.shields.io/badge/pypi-capibr--*-3775A9?style=flat-square&logo=pypi&logoColor=white" alt="PyPI capibr-*"></a>
  <a href="https://central.sonatype.com/namespace/io.github.capibr"><img src="https://img.shields.io/badge/maven%20central-io.github.capibr-C71A36?style=flat-square&logo=apachemaven" alt="Maven Central io.github.capibr"></a>
</p>

<p align="center">
  <a href="https://capibr.github.io/guia/comecar"><b>Começar</b></a> ·
  <a href="https://capibr.github.io/bibliotecas/">Bibliotecas</a> ·
  <a href="https://capibr.github.io/ferramentas/">Ferramentas online</a> ·
  <a href="https://capibr.github.io/spec">Spec</a> ·
  <a href="packages/js/cli">Linha de comando</a>
</p>

<br>

## Por que Capibr

Todo sistema brasileiro precisa conferir um CPF, montar uma chave PIX ou ler um boleto, e quase
sempre isso vira uma função copiada de fórum, sem teste e diferente em cada linguagem. A Capibr
junta essas regras num lugar só, com fonte oficial para cada uma.

- **Mesma resposta em toda linguagem.** As quatro implementações rodam os mesmos casos de
  [`spec/`](spec/), então TypeScript, PHP, Python e Java não divergem.
- **Offline e sem dependências de terceiros.** Só a base `core` e, quando precisa, outro pacote
  Capibr. Nada de rede.
- **Erros que o seu código entende.** Todo `validate()` diz por que o valor é inválido, com um
  código estável como `bad_check_digit`.
- **Testado de verdade.** 100% de cobertura e 100% nos testes de mutação, nas quatro linguagens.
- **Fonte oficial.** Cada regra cita a lei, a resolução ou o manual de onde veio.

> [!TIP]
> Quer testar antes de instalar? As [ferramentas online](https://capibr.github.io/ferramentas/)
> rodam este mesmo código no navegador.

## Instalação

| Linguagem               | Requer       | Comando                                        |
| ----------------------- | ------------ | ---------------------------------------------- |
| TypeScript / JavaScript | Node.js 22+  | `npm install @capibr/cpf`                      |
| PHP                     | PHP 8.3+     | `composer require capibr/cpf`                  |
| Python                  | Python 3.10+ | `pip install capibr-cpf`                       |
| Java                    | Java 17+     | `io.github.capibr:capibr-cpf` no Maven Central |
| Linha de comando        | Node.js 22+  | `npm install --global @capibr/cli`             |

Troque `cpf` pelo pacote que você precisa. Cada pacote tem o mesmo nome em todo registro:
`@capibr/<nome>` no npm, `capibr/<nome>` no Packagist, `capibr-<nome>` no PyPI e
`io.github.capibr:capibr-<nome>` no Maven Central.

## Uso

```ts
import { format, generate, isValid, validate } from '@capibr/cpf';

isValid('529.982.247-25'); // true
format('52998224725'); // '529.982.247-25'
generate(true); // um CPF válido e com máscara, para testes

validate('529.982.247-24');
// { valid: false, reason: 'bad_check_digit', normalized: '52998224724', meta: null }
```

<details>
<summary><b>PHP</b></summary>

```php
use Capibr\Cpf\Cpf;

Cpf::isValidValue('529.982.247-25'); // true
Cpf::formatValue('52998224725');     // '529.982.247-25'
Cpf::generate(true);                 // um CPF válido e com máscara, para testes

$result = Cpf::validateValue('529.982.247-24');
$result->valid;          // false
$result->reason?->value; // 'bad_check_digit'
```

</details>

<details>
<summary><b>Python</b></summary>

```python
from capibr import cpf

cpf.is_valid("529.982.247-25")  # True
cpf.format("52998224725")  # '529.982.247-25'
cpf.generate(formatted=True)  # um CPF válido e com máscara, para testes

result = cpf.validate("529.982.247-24")
result.valid  # False
result.reason  # ReasonCode.BAD_CHECK_DIGIT, igual a 'bad_check_digit'
```

</details>

<details>
<summary><b>Java</b></summary>

```java
import io.github.capibr.core.ValidationResult;
import io.github.capibr.cpf.Cpf;

Cpf.isValid("529.982.247-25"); // true
Cpf.format("52998224725");     // "529.982.247-25"
Cpf.generate(true);            // um CPF válido e com máscara, para testes

ValidationResult result = Cpf.validate("529.982.247-24");
result.valid();                // false
result.reason().code();        // "bad_check_digit"
```

</details>

<details>
<summary><b>Linha de comando</b></summary>

```sh
npm install --global @capibr/cli

capibr validar cpf 529.982.247-25   # 529.982.247-25: válido (UF ES-RJ)
capibr gerar pessoa --uf MT --json  # uma pessoa de teste com documentos coerentes
cat cnpjs.txt | capibr validar cnpj # um CNPJ por linha, código de saída 1 se algum for inválido
```

</details>

## Pacotes

| Pacote                                                                    | O que faz                                                            | Linguagens                                                                                                                                                      |
| ------------------------------------------------------------------------- | -------------------------------------------------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| [CPF](https://capibr.github.io/bibliotecas/cpf)                           | Valida, formata e gera CPF, e informa a região fiscal                | [TS](packages/js/cpf) · [PHP](packages/php/cpf) · [Python](packages/python/cpf) · [Java](packages/java/cpf)                                                     |
| [CNPJ](https://capibr.github.io/bibliotecas/cnpj)                         | Valida, formata e gera CNPJ, numérico e alfanumérico (julho de 2026) | [TS](packages/js/cnpj) · [PHP](packages/php/cnpj) · [Python](packages/python/cnpj) · [Java](packages/java/cnpj)                                                 |
| [IE](https://capibr.github.io/bibliotecas/ie)                             | Valida e gera Inscrição Estadual dos 27 estados                      | [TS](packages/js/ie) · [PHP](packages/php/ie) · [Python](packages/python/ie) · [Java](packages/java/ie)                                                         |
| [RG e CIN](https://capibr.github.io/bibliotecas/rg)                       | Valida, formata e gera RG pelo formato e a CIN pelo CPF              | [TS](packages/js/rg) · [PHP](packages/php/rg) · [Python](packages/python/rg) · [Java](packages/java/rg)                                                         |
| [Título de eleitor](https://capibr.github.io/bibliotecas/titulo-eleitor)  | Valida e gera título de eleitor                                      | [TS](packages/js/titulo-eleitor) · [PHP](packages/php/titulo-eleitor) · [Python](packages/python/titulo-eleitor) · [Java](packages/java/titulo-eleitor)         |
| [Certidão](https://capibr.github.io/bibliotecas/certidao)                 | Matrícula das certidões de nascimento, casamento e óbito             | [TS](packages/js/certidao) · [PHP](packages/php/certidao) · [Python](packages/python/certidao) · [Java](packages/java/certidao)                                 |
| [CNH](https://capibr.github.io/bibliotecas/cnh)                           | Valida e gera o número de registro da CNH                            | [TS](packages/js/cnh) · [PHP](packages/php/cnh) · [Python](packages/python/cnh) · [Java](packages/java/cnh)                                                     |
| [RENAVAM](https://capibr.github.io/bibliotecas/renavam)                   | Valida e gera RENAVAM                                                | [TS](packages/js/renavam) · [PHP](packages/php/renavam) · [Python](packages/python/renavam) · [Java](packages/java/renavam)                                     |
| [Placa](https://capibr.github.io/bibliotecas/license-plate)               | Valida, formata e gera placas, no padrão Mercosul e no antigo        | [TS](packages/js/license-plate) · [PHP](packages/php/license-plate) · [Python](packages/python/license-plate) · [Java](packages/java/license-plate)             |
| [PIS/PASEP](https://capibr.github.io/bibliotecas/pis)                     | Valida, formata e gera PIS/PASEP (também NIT e NIS)                  | [TS](packages/js/pis) · [PHP](packages/php/pis) · [Python](packages/python/pis) · [Java](packages/java/pis)                                                     |
| [CNS](https://capibr.github.io/bibliotecas/cns)                           | Valida, formata e gera o cartão do SUS, definitivo e provisório      | [TS](packages/js/cns) · [PHP](packages/php/cns) · [Python](packages/python/cns) · [Java](packages/java/cns)                                                     |
| [Chave PIX](https://capibr.github.io/bibliotecas/pix)                     | Valida e gera chaves PIX (CPF, CNPJ, e-mail, telefone, aleatória)    | [TS](packages/js/pix) · [PHP](packages/php/pix) · [Python](packages/python/pix) · [Java](packages/java/pix)                                                     |
| [Pix copia e cola](https://capibr.github.io/bibliotecas/pix-copia-e-cola) | Lê, valida e gera o BR Code, com chave, valor, txid e CRC16          | [TS](packages/js/pix-copia-e-cola) · [PHP](packages/php/pix-copia-e-cola) · [Python](packages/python/pix-copia-e-cola) · [Java](packages/java/pix-copia-e-cola) |
| [Boleto](https://capibr.github.io/bibliotecas/boleto)                     | Linha digitável e código de barras, com vencimento e valor           | [TS](packages/js/boleto) · [PHP](packages/php/boleto) · [Python](packages/python/boleto) · [Java](packages/java/boleto)                                         |
| [Agência e conta](https://capibr.github.io/bibliotecas/bank-account)      | Dígito de agência e conta (BB, Santander, Bradesco, Itaú)            | [TS](packages/js/bank-account) · [PHP](packages/php/bank-account) · [Python](packages/python/bank-account) · [Java](packages/java/bank-account)                 |
| [Cartão](https://capibr.github.io/bibliotecas/payment-card)               | Número de cartão (Luhn) e bandeira                                   | [TS](packages/js/payment-card) · [PHP](packages/php/payment-card) · [Python](packages/python/payment-card) · [Java](packages/java/payment-card)                 |
| [Bancos](https://capibr.github.io/bibliotecas/banks)                      | Participantes do STR: busca pelo código COMPE e pelo ISPB            | [TS](packages/js/banks) · [PHP](packages/php/banks) · [Python](packages/python/banks) · [Java](packages/java/banks)                                             |
| [Chave de NF-e](https://capibr.github.io/bibliotecas/chave-nfe)           | Chave de acesso de 44 posições da NF-e, NFC-e, CT-e e outros         | [TS](packages/js/chave-nfe) · [PHP](packages/php/chave-nfe) · [Python](packages/python/chave-nfe) · [Java](packages/java/chave-nfe)                             |
| [NCM](https://capibr.github.io/bibliotecas/ncm)                           | Tabela NCM vigente: hierarquia, busca e vigências                    | [TS](packages/js/ncm) · [PHP](packages/php/ncm) · [Python](packages/python/ncm) · [Java](packages/java/ncm)                                                     |
| [CFOP](https://capibr.github.io/bibliotecas/cfop)                         | Tabela de CFOP da NF-e: consulta, vigência e busca sem acentos       | [TS](packages/js/cfop) · [PHP](packages/php/cfop) · [Python](packages/python/cfop) · [Java](packages/java/cfop)                                                 |
| [CEP](https://capibr.github.io/bibliotecas/cep)                           | Valida, formata e gera CEP (só o formato)                            | [TS](packages/js/cep) · [PHP](packages/php/cep) · [Python](packages/python/cep) · [Java](packages/java/cep)                                                     |
| [Telefone](https://capibr.github.io/bibliotecas/phone)                    | Fixo, celular, 0800 e utilidade pública, pelas regras da Anatel      | [TS](packages/js/phone) · [PHP](packages/php/phone) · [Python](packages/python/phone) · [Java](packages/java/phone)                                             |
| [DDD](https://capibr.github.io/bibliotecas/ddd)                           | Códigos DDD da Anatel, com a UF e as principais cidades              | [TS](packages/js/ddd) · [PHP](packages/php/ddd) · [Python](packages/python/ddd) · [Java](packages/java/ddd)                                                     |
| [IBGE](https://capibr.github.io/bibliotecas/ibge)                         | Estados e municípios da DTB: códigos, nomes, regiões e busca         | [TS](packages/js/ibge) · [PHP](packages/php/ibge) · [Python](packages/python/ibge) · [Java](packages/java/ibge)                                                 |
| [Feriados](https://capibr.github.io/bibliotecas/holidays)                 | Nacionais, estaduais e pontos facultativos, de 1950 em diante        | [TS](packages/js/holidays) · [PHP](packages/php/holidays) · [Python](packages/python/holidays) · [Java](packages/java/holidays)                                 |
| [Dias úteis](https://capibr.github.io/bibliotecas/business-days)          | Confere, soma e conta dias úteis com os feriados                     | [TS](packages/js/business-days) · [PHP](packages/php/business-days) · [Python](packages/python/business-days) · [Java](packages/java/business-days)             |
| [Por extenso](https://capibr.github.io/bibliotecas/number-to-words)       | Números, valores em reais e ordinais por extenso                     | [TS](packages/js/number-to-words) · [PHP](packages/php/number-to-words) · [Python](packages/python/number-to-words) · [Java](packages/java/number-to-words)     |
| [Dados de teste](https://capibr.github.io/bibliotecas/fake-data)          | Pessoa, empresa, veículo e cartão coerentes, por semente             | [TS](packages/js/fake-data) · [PHP](packages/php/fake-data) · [Python](packages/python/fake-data) · [Java](packages/java/fake-data)                             |
| [Faker](https://capibr.github.io/bibliotecas/faker)                       | Plugin do Faker (JS e PHP) com os documentos daqui                   | [TS](packages/js/faker) · [PHP](packages/php/faker-provider)                                                                                                    |
| [CLI](https://capibr.github.io/bibliotecas/cli)                           | A linha de comando `capibr`                                          | [TS](packages/js/cli)                                                                                                                                           |
| [core](https://capibr.github.io/bibliotecas/core)                         | Base comum: códigos de motivo, resultado e classe base               | [TS](packages/js/core) · [PHP](packages/php/core) · [Python](packages/python/core) · [Java](packages/java/core)                                                 |

Os pacotes estão na série 0.x: a API ainda pode mudar antes da versão 1.0.

## O resultado de uma validação

`validate()` devolve o mesmo formato em todas as linguagens (em Python, `result.to_dict()` dá
exatamente as chaves do TypeScript; em Java, `result.toMap()`):

| Campo        | O que traz                                                                             |
| ------------ | -------------------------------------------------------------------------------------- |
| `valid`      | `true` ou `false`                                                                      |
| `reason`     | Por que é inválido, num código estável; `null` quando é válido                         |
| `normalized` | A entrada sem a máscara (`52998224725`)                                                |
| `meta`       | O que dá para saber pelo próprio número (a UF do CPF, a bandeira do cartão), ou `null` |

`holidays`, `business-days`, `number-to-words`, `ddd`, `banks`, `ibge`, `ncm`, `cfop`, `fake-data` e
`faker` não validam um documento, então não têm `validate()`: cada um tem a própria API, descrita
no README do pacote.

<details>
<summary><b>Os códigos de <code>reason</code></b></summary>

<br>

| Código            | Quando                                                                          |
| ----------------- | ------------------------------------------------------------------------------- |
| `invalid_format`  | Caracteres ou formato errados (também uma entrada que não é texto, como `null`) |
| `wrong_length`    | Tipo de caractere certo, quantidade errada                                      |
| `bad_check_digit` | Os dígitos verificadores não batem                                              |
| `unknown_uf`      | O estado (UF) indicado não existe                                               |
| `known_invalid`   | Sequência reservada que nunca é emitida (`111.111.111-11`)                      |
| `denied`          | O valor está numa lista de bloqueio passada por você                            |

Quando mais de um motivo caberia, a resposta é a mesma em todas as linguagens: as listas que você
passa vêm antes de tudo (um valor na lista de permissão é sempre válido, e um na lista de bloqueio é
sempre `denied`), e depois cada documento faz as próprias verificações e devolve a primeira que
falhar. Nem todo documento usa todos os códigos, e a lista oficial deles está em
[`spec/schema/reasons.json`](spec/schema/reasons.json).

Os códigos são feitos para o seu código tratar e para servir de chave de tradução: nunca mudam
de nome.

</details>

<details>
<summary><b>Como a spec funciona</b></summary>

<br>

[`spec/`](spec/) é o contrato entre as linguagens: cada documento tem um arquivo de casos
(`spec/cpf.json`, `spec/cnpj.json`) com a entrada e a resposta esperada, e os testes de paridade de
cada linguagem leem esse mesmo arquivo. Um caso novo entra na spec, nunca nos testes de uma
linguagem só, então nenhuma linguagem diverge das outras sem o CI acusar.

O formato dos arquivos de casos é descrito por
[`spec/schema/document.schema.json`](spec/schema/document.schema.json), e os pacotes que respondem
mais do que `validate()` têm um schema próprio, `spec/schema/<pacote>.schema.json`. No CPF, os
testes de paridade são o [`parity.test.ts`](packages/js/cpf/tests/parity.test.ts), o
[`ParityTest.php`](packages/php/cpf/tests/Unit/ParityTest.php), o
[`test_parity.py`](packages/python/cpf/tests/test_parity.py) e o
[`ParityTest.java`](packages/java/cpf/src/test/java/io/github/capibr/cpf/ParityTest.java).

</details>

## Qualidade

- Cobertura de 100% (linhas, branches, funções e statements) em todos os pacotes.
- Testes de mutação em 100%: Stryker no TypeScript, Infection no PHP, mutmut no Python e PIT no
  Java.
- TypeScript `strict` com ESLint; PHPStan nível 9; mypy `--strict` e ruff; Error Prone e
  google-java-format.
- CI em Node 22, 24 e 26, PHP 8.3 a 8.5, Python 3.10 a 3.14 e Java 17, 21 e 25.

## Contribuindo

Correções, documentos novos e outras linguagens são bem-vindos. Para a primeira contribuição, as
issues marcadas como [good first issue](https://github.com/capibr/br/labels/good%20first%20issue)
são um bom começo. Para o resto, comece pelo [CONTRIBUTING.md](CONTRIBUTING.md), que traz o
ambiente, os comandos e o passo a passo para um documento novo; quem trabalha com um agente de IA
encontra as regras no [AGENTS.md](AGENTS.md). Participar implica seguir o [Código de
Conduta](CODE_OF_CONDUCT.md), e falhas de segurança vão por um canal privado: veja o
[SECURITY.md](SECURITY.md).

Se o projeto te ajuda, considere [apoiar o mantenedor](https://github.com/sponsors/felipesauer).

## Licença

[MIT](LICENSE)

<br>

<p align="center">
  <a href="https://capibr.github.io"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="56" alt="Capi, a capivara da Capibr"></a><br>
  <sub>Feito no Brasil, com a Capi de óculos escuros cuidando de tudo.</sub>
</p>
