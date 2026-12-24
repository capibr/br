<p align="center"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="96" alt="Capibr"></p>

<h1 align="center">Capibr br</h1>

<p align="center">
  Validação, formatação e geração de documentos brasileiros, com a mesma API em TypeScript, PHP,
  Python e Java.
</p>

<p align="center">
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://github.com/capibr/br/actions/workflows/ci.yml/badge.svg?branch=main" alt="CI"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/licen%C3%A7a-MIT-blue" alt="Licença MIT"></a>
  <a href="https://capibr.github.io"><img src="https://img.shields.io/badge/site-capibr.github.io-2f855a" alt="Site"></a>
  <a href="https://www.npmjs.com/org/capibr"><img src="https://img.shields.io/badge/npm-%40capibr-cb3837?logo=npm" alt="npm @capibr"></a>
</p>

Os pacotes de documentos da organização [Capibr](https://github.com/capibr): ferramentas
abertas para resolver coisas do Brasil. Tudo roda offline, sem dependências de produção além dos
próprios pacotes daqui (a base `core` e, em alguns, outro pacote, como o `cpf`), e cada
linguagem dá **a mesma resposta para a mesma entrada**, conferida por um conjunto de casos
compartilhado em [`spec/`](spec/).

**Documentação completa: [capibr.github.io](https://capibr.github.io)** (cada pacote tem a
sua página em [capibr.github.io/bibliotecas](https://capibr.github.io/bibliotecas), como a do
[CPF](https://capibr.github.io/bibliotecas/cpf)).

## Pacotes

| Pacote           | TypeScript / JavaScript                                               | PHP                                                               | Python                                                                | Java                                                              | Status         | O que faz                                                                                        |
| ---------------- | --------------------------------------------------------------------- | ----------------------------------------------------------------- | --------------------------------------------------------------------- | ----------------------------------------------------------------- | -------------- | ------------------------------------------------------------------------------------------------ |
| cpf              | [`@capibr/cpf`](packages/js/cpf) (Node 22+)                           | [`capibr/cpf`](packages/php/cpf) (8.3+)                           | [`capibr-cpf`](packages/python/cpf) (3.10+)                           | [`capibr-cpf`](packages/java/cpf) (17+)                           | pré-lançamento | Valida, formata e gera CPF, e informa a região fiscal                                            |
| cnpj             | [`@capibr/cnpj`](packages/js/cnpj) (Node 22+)                         | [`capibr/cnpj`](packages/php/cnpj) (8.3+)                         | [`capibr-cnpj`](packages/python/cnpj) (3.10+)                         | [`capibr-cnpj`](packages/java/cnpj) (17+)                         | pré-lançamento | Valida, formata e gera CNPJ, numérico e alfanumérico (julho de 2026)                             |
| pix              | [`@capibr/pix`](packages/js/pix) (Node 22+)                           | [`capibr/pix`](packages/php/pix) (8.3+)                           | [`capibr-pix`](packages/python/pix) (3.10+)                           | [`capibr-pix`](packages/java/pix) (17+)                           | pré-lançamento | Valida e gera chaves PIX (CPF, CNPJ, e-mail, telefone, aleatória)                                |
| ie               | [`@capibr/ie`](packages/js/ie) (Node 22+)                             | [`capibr/ie`](packages/php/ie) (8.3+)                             | [`capibr-ie`](packages/python/ie) (3.10+)                             | [`capibr-ie`](packages/java/ie) (17+)                             | pré-lançamento | Valida e gera Inscrição Estadual dos 27 estados                                                  |
| cnh              | [`@capibr/cnh`](packages/js/cnh) (Node 22+)                           | [`capibr/cnh`](packages/php/cnh) (8.3+)                           | [`capibr-cnh`](packages/python/cnh) (3.10+)                           | [`capibr-cnh`](packages/java/cnh) (17+)                           | pré-lançamento | Valida e gera o número de registro da CNH                                                        |
| renavam          | [`@capibr/renavam`](packages/js/renavam) (Node 22+)                   | [`capibr/renavam`](packages/php/renavam) (8.3+)                   | [`capibr-renavam`](packages/python/renavam) (3.10+)                   | [`capibr-renavam`](packages/java/renavam) (17+)                   | pré-lançamento | Valida e gera RENAVAM                                                                            |
| license-plate    | [`@capibr/license-plate`](packages/js/license-plate) (Node 22+)       | [`capibr/license-plate`](packages/php/license-plate) (8.3+)       | [`capibr-license-plate`](packages/python/license-plate) (3.10+)       | [`capibr-license-plate`](packages/java/license-plate) (17+)       | pré-lançamento | Valida, formata e gera placas, no padrão Mercosul e no antigo                                    |
| pis              | [`@capibr/pis`](packages/js/pis) (Node 22+)                           | [`capibr/pis`](packages/php/pis) (8.3+)                           | [`capibr-pis`](packages/python/pis) (3.10+)                           | [`capibr-pis`](packages/java/pis) (17+)                           | pré-lançamento | Valida, formata e gera PIS/PASEP (também NIT e NIS)                                              |
| cns              | [`@capibr/cns`](packages/js/cns) (Node 22+)                           | [`capibr/cns`](packages/php/cns) (8.3+)                           | [`capibr-cns`](packages/python/cns) (3.10+)                           | [`capibr-cns`](packages/java/cns) (17+)                           | pré-lançamento | Valida, formata e gera CNS (cartão do SUS), definitivo e provisório                              |
| titulo-eleitor   | [`@capibr/titulo-eleitor`](packages/js/titulo-eleitor) (Node 22+)     | [`capibr/titulo-eleitor`](packages/php/titulo-eleitor) (8.3+)     | [`capibr-titulo-eleitor`](packages/python/titulo-eleitor) (3.10+)     | [`capibr-titulo-eleitor`](packages/java/titulo-eleitor) (17+)     | pré-lançamento | Valida e gera título de eleitor                                                                  |
| certidao         | [`@capibr/certidao`](packages/js/certidao) (Node 22+)                 | [`capibr/certidao`](packages/php/certidao) (8.3+)                 | [`capibr-certidao`](packages/python/certidao) (3.10+)                 | [`capibr-certidao`](packages/java/certidao) (17+)                 | pré-lançamento | Valida e gera a matrícula das certidões de nascimento, casamento e óbito                         |
| payment-card     | [`@capibr/payment-card`](packages/js/payment-card) (Node 22+)         | [`capibr/payment-card`](packages/php/payment-card) (8.3+)         | [`capibr-payment-card`](packages/python/payment-card) (3.10+)         | [`capibr-payment-card`](packages/java/payment-card) (17+)         | pré-lançamento | Valida, formata e gera número de cartão (Luhn) e detecta a bandeira                              |
| cep              | [`@capibr/cep`](packages/js/cep) (Node 22+)                           | [`capibr/cep`](packages/php/cep) (8.3+)                           | [`capibr-cep`](packages/python/cep) (3.10+)                           | [`capibr-cep`](packages/java/cep) (17+)                           | pré-lançamento | Valida, formata e gera CEP (só o formato, sem consultar faixas)                                  |
| boleto           | [`@capibr/boleto`](packages/js/boleto) (Node 22+)                     | [`capibr/boleto`](packages/php/boleto) (8.3+)                     | [`capibr-boleto`](packages/python/boleto) (3.10+)                     | [`capibr-boleto`](packages/java/boleto) (17+)                     | pré-lançamento | Valida, converte e gera boletos (linha digitável e código de barras), com vencimento e valor     |
| pix-copia-e-cola | [`@capibr/pix-copia-e-cola`](packages/js/pix-copia-e-cola) (Node 22+) | [`capibr/pix-copia-e-cola`](packages/php/pix-copia-e-cola) (8.3+) | [`capibr-pix-copia-e-cola`](packages/python/pix-copia-e-cola) (3.10+) | [`capibr-pix-copia-e-cola`](packages/java/pix-copia-e-cola) (17+) | pré-lançamento | Lê, valida e gera o Pix copia e cola (BR Code), com chave, valor, txid e CRC16                   |
| chave-nfe        | [`@capibr/chave-nfe`](packages/js/chave-nfe) (Node 22+)               | [`capibr/chave-nfe`](packages/php/chave-nfe) (8.3+)               | [`capibr-chave-nfe`](packages/python/chave-nfe) (3.10+)               | [`capibr-chave-nfe`](packages/java/chave-nfe) (17+)               | pré-lançamento | Valida, formata, lê e gera a chave de acesso de 44 posições da NF-e, NFC-e, CT-e e outros        |
| holidays         | [`@capibr/holidays`](packages/js/holidays) (Node 22+)                 | [`capibr/holidays`](packages/php/holidays) (8.3+)                 | [`capibr-holidays`](packages/python/holidays) (3.10+)                 | [`capibr-holidays`](packages/java/holidays) (17+)                 | pré-lançamento | Feriados nacionais e estaduais e pontos facultativos federais, de 1950 em diante                 |
| business-days    | [`@capibr/business-days`](packages/js/business-days) (Node 22+)       | [`capibr/business-days`](packages/php/business-days) (8.3+)       | [`capibr-business-days`](packages/python/business-days) (3.10+)       | [`capibr-business-days`](packages/java/business-days) (17+)       | pré-lançamento | Confere, soma e conta dias úteis, considerando os feriados nacionais e estaduais                 |
| number-to-words  | [`@capibr/number-to-words`](packages/js/number-to-words) (Node 22+)   | [`capibr/number-to-words`](packages/php/number-to-words) (8.3+)   | [`capibr-number-to-words`](packages/python/number-to-words) (3.10+)   | [`capibr-number-to-words`](packages/java/number-to-words) (17+)   | pré-lançamento | Números, valores em reais e ordinais por extenso                                                 |
| ddd              | [`@capibr/ddd`](packages/js/ddd) (Node 22+)                           | [`capibr/ddd`](packages/php/ddd) (8.3+)                           | [`capibr-ddd`](packages/python/ddd) (3.10+)                           | [`capibr-ddd`](packages/java/ddd) (17+)                           | pré-lançamento | Códigos DDD da Anatel, com a UF e as principais cidades de cada um                               |
| phone            | [`@capibr/phone`](packages/js/phone) (Node 22+)                       | [`capibr/phone`](packages/php/phone) (8.3+)                       | [`capibr-phone`](packages/python/phone) (3.10+)                       | [`capibr-phone`](packages/java/phone) (17+)                       | pré-lançamento | Valida, formata e gera telefones (fixo, celular, 0800, utilidade pública) pelas regras da Anatel |
| rg               | [`@capibr/rg`](packages/js/rg) (Node 22+)                             | [`capibr/rg`](packages/php/rg) (8.3+)                             | [`capibr-rg`](packages/python/rg) (3.10+)                             | [`capibr-rg`](packages/java/rg) (17+)                             | pré-lançamento | Valida, formata e gera RG pelo formato e a CIN (Carteira de Identidade Nacional) pelo CPF        |
| bank-account     | [`@capibr/bank-account`](packages/js/bank-account) (Node 22+)         | [`capibr/bank-account`](packages/php/bank-account) (8.3+)         | [`capibr-bank-account`](packages/python/bank-account) (3.10+)         | [`capibr-bank-account`](packages/java/bank-account) (17+)         | pré-lançamento | Valida, formata e gera agência e conta com dígito (BB, Santander, Bradesco, Itaú)                |
| banks            | [`@capibr/banks`](packages/js/banks) (Node 22+)                       | [`capibr/banks`](packages/php/banks) (8.3+)                       | [`capibr-banks`](packages/python/banks) (3.10+)                       | [`capibr-banks`](packages/java/banks) (17+)                       | pré-lançamento | Bancos participantes do STR (lista do Banco Central): busca pelo código COMPE e pelo ISPB        |
| ibge             | [`@capibr/ibge`](packages/js/ibge) (Node 22+)                         | [`capibr/ibge`](packages/php/ibge) (8.3+)                         | [`capibr-ibge`](packages/python/ibge) (3.10+)                         | [`capibr-ibge`](packages/java/ibge) (17+)                         | pré-lançamento | Estados e municípios do IBGE (DTB): códigos, nomes, regiões, busca e dígito verificador          |
| ncm              | [`@capibr/ncm`](packages/js/ncm) (Node 22+)                           | [`capibr/ncm`](packages/php/ncm) (8.3+)                           | [`capibr-ncm`](packages/python/ncm) (3.10+)                           | [`capibr-ncm`](packages/java/ncm) (17+)                           | pré-lançamento | Nomenclatura Comum do Mercosul (NCM): tabela vigente, hierarquia, busca e vigências              |
| cfop             | [`@capibr/cfop`](packages/js/cfop) (Node 22+)                         | [`capibr/cfop`](packages/php/cfop) (8.3+)                         | [`capibr-cfop`](packages/python/cfop) (3.10+)                         | [`capibr-cfop`](packages/java/cfop) (17+)                         | pré-lançamento | Tabela de CFOP da NF-e: consulta, vigência, indicadores, formatação e busca sem acentos          |
| fake-data        | [`@capibr/fake-data`](packages/js/fake-data) (Node 22+)               | [`capibr/fake-data`](packages/php/fake-data) (8.3+)               | [`capibr-fake-data`](packages/python/fake-data) (3.10+)               | [`capibr-fake-data`](packages/java/fake-data) (17+)               | pré-lançamento | Gera dados de teste coerentes (pessoa, empresa, veículo e cartão), reproduzíveis por semente     |
| faker            | [`@capibr/faker`](packages/js/faker) (Node 22+)                       | [`capibr/faker-provider`](packages/php/faker-provider) (8.3+)     | não se aplica                                                         | não se aplica                                                     | pré-lançamento | Plugin do Faker (JS e PHP) com os documentos daqui, reproduzível pela semente do Faker           |
| cli              | [`@capibr/cli`](packages/js/cli) (Node 22+)                           | não se aplica                                                     | não se aplica                                                         | não se aplica                                                     | pré-lançamento | A linha de comando `capibr`: valida, formata e gera documentos, lê boletos e mais                |
| core             | [`@capibr/core`](packages/js/core) (Node 22+)                         | [`capibr/core`](packages/php/core) (8.3+)                         | [`capibr-core`](packages/python/core) (3.10+)                         | [`capibr-core`](packages/java/core) (17+)                         | pré-lançamento | Base comum: códigos de motivo, resultado, classe base, aleatórios                                |

Pré-lançamento quer dizer que a API ainda pode mudar antes da versão 1.0. Os próximos documentos
entram como pacotes novos, em todas as linguagens; hoje as quatro cobrem todos os documentos da
tabela (a `cli` existe só em JavaScript, e o `faker`, só em JavaScript e PHP).

## Início rápido

```sh
npm install @capibr/cpf        # TypeScript / JavaScript
composer require capibr/cpf    # PHP
pip install capibr-cpf         # Python
```

Em Java (Maven), a dependência `io.github.capibr:capibr-cpf`.

**TypeScript**

```ts
import { format, generate, isValid, validate } from '@capibr/cpf';

isValid('529.982.247-25'); // true
format('52998224725'); // '529.982.247-25'
generate(true); // um CPF válido e com máscara, para testes

validate('529.982.247-24');
// { valid: false, reason: 'bad_check_digit', normalized: '52998224724', meta: null }
```

**PHP**

```php
use Capibr\Cpf\Cpf;

Cpf::isValidValue('529.982.247-25'); // true
Cpf::formatValue('52998224725');     // '529.982.247-25'
Cpf::generate(true);                 // um CPF válido e com máscara, para testes

$result = Cpf::validateValue('529.982.247-24');
$result->valid;          // false
$result->reason?->value; // 'bad_check_digit'
```

**Python**

```python
from capibr import cpf

cpf.is_valid("529.982.247-25")  # True
cpf.format("52998224725")  # '529.982.247-25'
cpf.generate(formatted=True)  # um CPF válido e com máscara, para testes

result = cpf.validate("529.982.247-24")
result.valid  # False
result.reason  # ReasonCode.BAD_CHECK_DIGIT, igual a 'bad_check_digit'
```

**Java**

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

**Linha de comando**

```sh
npm install --global @capibr/cli

capibr validar cpf 529.982.247-25   # 529.982.247-25: válido (UF ES-RJ)
capibr gerar pessoa --uf MT --json  # uma pessoa de teste com documentos coerentes
cat cnpjs.txt | capibr validar cnpj # um CNPJ por linha, código de saída 1 se algum for inválido
```

O [`@capibr/cli`](packages/js/cli) traz os comandos `validar`, `formatar`, `limpar`, `gerar`,
`boleto`, `pix`, `nfe`, `feriados`, `dias-uteis`, `extenso`, `ddd` e `telefone`, todos com
`--help` e `--json` (os comandos e as opções da linha de comando ficam em português).

## O resultado de uma validação

`validate()` devolve o mesmo formato em todas as linguagens (em Python, `result.to_dict()` dá
exatamente as chaves do TypeScript; em Java, `result.toMap()`):

| Campo        | O que traz                                                       |
| ------------ | ---------------------------------------------------------------- |
| `valid`      | `true` ou `false`                                                |
| `reason`     | Por que é inválido, num código estável; `null` quando é válido   |
| `normalized` | A entrada sem a máscara (`52998224725`)                          |
| `meta`       | O que dá para saber pelo próprio número (veja abaixo), ou `null` |

Em `meta`, o CPF traz a região fiscal (`uf`), o CNPJ diz se é matriz (`isHeadOffice`) e se é
alfanumérico (`isAlphanumeric`), o PIX traz o tipo da chave (`keyType`), a placa traz o padrão
(`pattern`: `mercosul` ou `old`), o CNS e a certidão trazem o tipo (`type`), o cartão traz a
bandeira (`brand`), o boleto traz o tipo (`type`: `bank` ou `collection`), o Pix copia e
cola traz o tipo do código (`type`) e o da chave (`keyType`), a chave de acesso traz a UF
(`uf`), o modelo (`type`) e se é alfanumérica (`isAlphanumeric`), o telefone traz o tipo
(`type`) e a UF (`uf`) e o RG traz a UF (`uf`) e se é RG ou CIN (`type`). Os outros campos vêm
`null`.

`holidays`, `business-days`, `number-to-words`, `ddd`, `banks`, `ibge`, `ncm`, `cfop`, `fake-data` e
`faker` não validam um documento, então não têm `validate()`: cada um tem a própria API, descrita
no README do pacote.

Os códigos de `reason`, na ordem de [`spec/schema/reasons.json`](spec/schema/reasons.json):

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
falhar. Nem todo documento usa todos os códigos. No CPF, qualquer caractere que não é dígito é
descartado antes da validação, então `invalid_format` só aparece para uma entrada que não é texto
(`null`, número ou objeto no JavaScript, `None` no Python, `null` no Java; no PHP, o parâmetro
`string` já recusa o que não é texto). No CNPJ, no PIX, na placa, no CNS, no boleto, no Pix copia
e cola, na chave de acesso, no telefone e no RG, `invalid_format` também marca caracteres ou
formatos que o documento não aceita.

Os códigos são feitos para o seu código tratar e para servir de chave de tradução: nunca mudam
de nome.

## Como a spec funciona

[`spec/`](spec/) é o contrato entre as linguagens. Cada documento tem um arquivo
(`spec/cpf.json`, `spec/cnpj.json`, `spec/pix.json`) com entradas e o que se espera de cada
uma: se é válida, o motivo, o valor normalizado, o valor formatado e os metadados. O formato do
arquivo é descrito por [`spec/schema/document.schema.json`](spec/schema/document.schema.json).
Os pacotes que respondem mais do que `validate()` (boleto, Pix copia e cola, chave de acesso,
feriados, dias úteis, números por extenso, DDD, telefone, RG, conta bancária, bancos, IBGE, NCM,
CFOP, dados de teste e faker) têm um schema próprio, `spec/schema/<pacote>.schema.json`, apontado pelo `$schema` do
arquivo de casos.

Os testes de paridade de cada linguagem leem o mesmo arquivo
([`parity.test.ts`](packages/js/cpf/tests/parity.test.ts),
[`ParityTest.php`](packages/php/cpf/tests/Unit/ParityTest.php),
[`test_parity.py`](packages/python/cpf/tests/test_parity.py) e
[`ParityTest.java`](packages/java/cpf/src/test/java/io/github/capibr/cpf/ParityTest.java), no caso
do CPF). Um caso novo entra na spec, nunca nos testes de uma linguagem só: assim uma linguagem não
tem como divergir das outras sem o CI acusar.

## Qualidade

- Cobertura de 100% (linhas, branches, funções e statements) em todos os pacotes.
- Testes de mutação: Stryker no TypeScript, Infection no PHP, mutmut no Python e PIT no Java,
  todos em 100% hoje.
- TypeScript `strict` com ESLint; PHPStan nível 9 e php-cs-fixer (PSR-12); mypy `--strict` e
  ruff no Python; Error Prone e google-java-format no Java.
- CI em Node 22, 24 e 26, em PHP 8.3, 8.4 e 8.5, em Python 3.10 a 3.14 e em Java 17, 21 e 25.

## Contribuindo

Contribuições são bem-vindas: correções, documentos novos, outras linguagens. Comece pelo
[CONTRIBUTING.md](CONTRIBUTING.md), que traz o ambiente, os comandos e o passo a passo para um
documento novo. Quem trabalha com um agente de IA encontra as regras do repositório no
[AGENTS.md](AGENTS.md). Participar implica seguir o [Código de Conduta](CODE_OF_CONDUCT.md).

Encontrou uma falha de segurança? Não abra issue pública: veja o [SECURITY.md](SECURITY.md).

Se o projeto te ajuda, considere [apoiar o mantenedor](https://github.com/sponsors/felipesauer).

## Licença

[MIT](LICENSE)
