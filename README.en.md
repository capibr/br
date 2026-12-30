<p align="center">
  <a href="README.md">Português</a> · <b>English</b>
</p>

<p align="center">
  <a href="https://capibr.github.io"><picture><source media="(prefers-color-scheme: dark)" srcset="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/wordmark-dark.svg"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/wordmark.svg" width="380" alt="Capibr"></picture></a>
</p>

<p align="center">
  <strong>Brazilian documents with the same API in TypeScript, PHP, Python, and Java.</strong><br>
  CPF, alphanumeric CNPJ, PIX, boleto, NF-e access key, holidays, and more: offline and zero third-party dependencies.
</p>

<p align="center">
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/capibr/br/ci.yml?branch=main&style=flat-square&label=CI" alt="CI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/badge/coverage-100%25-1F9D55?style=flat-square" alt="Coverage 100%"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/badge/mutation-100%25-1F9D55?style=flat-square" alt="Mutation 100%"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-MIT-0E2A1B?style=flat-square" alt="MIT License"></a>
</p>

<p align="center">
  <a href="https://www.npmjs.com/org/capibr"><img src="https://img.shields.io/badge/npm-%40capibr-CB3837?style=flat-square&logo=npm" alt="npm @capibr"></a>
  <a href="https://packagist.org/packages/capibr/"><img src="https://img.shields.io/badge/packagist-capibr-F28D1A?style=flat-square&logo=packagist&logoColor=white" alt="Packagist capibr"></a>
  <a href="https://pypi.org/search/?q=capibr"><img src="https://img.shields.io/badge/pypi-capibr--*-3775A9?style=flat-square&logo=pypi&logoColor=white" alt="PyPI capibr-*"></a>
  <a href="https://central.sonatype.com/namespace/io.github.capibr"><img src="https://img.shields.io/badge/maven%20central-io.github.capibr-C71A36?style=flat-square&logo=apachemaven" alt="Maven Central io.github.capibr"></a>
</p>

<p align="center">
  <a href="https://capibr.github.io/guia/comecar"><b>Get started</b></a> ·
  <a href="https://capibr.github.io/bibliotecas/">Libraries</a> ·
  <a href="https://capibr.github.io/ferramentas/">Online tools</a> ·
  <a href="https://capibr.github.io/spec">Spec</a> ·
  <a href="packages/js/cli">Command line</a>
</p>

<br>

## Why Capibr

Every system operating in Brazil needs to check a CPF, build a PIX key, or parse a boleto, and that
almost always turns into a function copied from a forum, untested and different in every language.
Capibr puts those rules in one place, with an official source for each one.

- **Same answer in every language.** All four implementations run the same test cases from
  [`spec/`](spec/), so TypeScript, PHP, Python, and Java never diverge.
- **Offline and zero third-party dependencies.** Only the `core` package and, when needed, another
  Capibr package. No network calls.
- **Errors your code understands.** Every `validate()` explains why a value is invalid with a
  stable code such as `bad_check_digit`.
- **Truly tested.** 100% coverage and 100% mutation testing across all four languages.
- **Official source.** Every rule cites the law, resolution, or manual it comes from.

> [!TIP]
> Want to try it before installing? The [online tools](https://capibr.github.io/ferramentas/) run
> this exact same code in the browser.

## Installation

| Language                | Requires     | Command                                        |
| ----------------------- | ------------ | ---------------------------------------------- |
| TypeScript / JavaScript | Node.js 22+  | `npm install @capibr/cpf`                      |
| PHP                     | PHP 8.3+     | `composer require capibr/cpf`                  |
| Python                  | Python 3.10+ | `pip install capibr-cpf`                       |
| Java                    | Java 17+     | `io.github.capibr:capibr-cpf` on Maven Central |
| Command line            | Node.js 22+  | `npm install --global @capibr/cli`             |

Replace `cpf` with the package you need. Each package uses the same name on every registry:
`@capibr/<name>` on npm, `capibr/<name>` on Packagist, `capibr-<name>` on PyPI, and
`io.github.capibr:capibr-<name>` on Maven Central.

## Usage

```ts
import { format, generate, isValid, validate } from '@capibr/cpf';

isValid('529.982.247-25'); // true
format('52998224725'); // '529.982.247-25'
generate(true); // a valid masked CPF for testing

validate('529.982.247-24');
// { valid: false, reason: 'bad_check_digit', normalized: '52998224724', meta: null }
```

<details>
<summary><b>PHP</b></summary>

```php
use Capibr\Cpf\Cpf;

Cpf::isValidValue('529.982.247-25'); // true
Cpf::formatValue('52998224725');     // '529.982.247-25'
Cpf::generate(true);                 // a valid masked CPF for testing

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
cpf.generate(formatted=True)  # a valid masked CPF for testing

result = cpf.validate("529.982.247-24")
result.valid  # False
result.reason  # ReasonCode.BAD_CHECK_DIGIT, equal to 'bad_check_digit'
```

</details>

<details>
<summary><b>Java</b></summary>

```java
import io.github.capibr.core.ValidationResult;
import io.github.capibr.cpf.Cpf;

Cpf.isValid("529.982.247-25"); // true
Cpf.format("52998224725");     // "529.982.247-25"
Cpf.generate(true);            // a valid masked CPF for testing

ValidationResult result = Cpf.validate("529.982.247-24");
result.valid();                // false
result.reason().code();        // "bad_check_digit"
```

</details>

<details>
<summary><b>Command line</b></summary>

```sh
npm install --global @capibr/cli

capibr validar cpf 529.982.247-25   # 529.982.247-25: válido (UF ES-RJ)
capibr gerar pessoa --uf MT --json  # a test person with consistent documents
cat cnpjs.txt | capibr validar cnpj # one CNPJ per line, exit code 1 if any is invalid
```

</details>

## Packages

| Package                                                                     | What it does                                                        | Languages                                                                                                                                                       |
| --------------------------------------------------------------------------- | ------------------------------------------------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| [CPF](https://capibr.github.io/bibliotecas/cpf)                             | Validates, formats, and generates CPF, and returns the tax region   | [TS](packages/js/cpf) · [PHP](packages/php/cpf) · [Python](packages/python/cpf) · [Java](packages/java/cpf)                                                     |
| [CNPJ](https://capibr.github.io/bibliotecas/cnpj)                           | Validates, formats, and generates numeric and alphanumeric CNPJ     | [TS](packages/js/cnpj) · [PHP](packages/php/cnpj) · [Python](packages/python/cnpj) · [Java](packages/java/cnpj)                                                 |
| [IE](https://capibr.github.io/bibliotecas/ie)                               | Validates and generates State Registration (IE) for all 27 states   | [TS](packages/js/ie) · [PHP](packages/php/ie) · [Python](packages/python/ie) · [Java](packages/java/ie)                                                         |
| [RG and CIN](https://capibr.github.io/bibliotecas/rg)                       | Validates, formats, and generates RG by format and CIN by CPF       | [TS](packages/js/rg) · [PHP](packages/php/rg) · [Python](packages/python/rg) · [Java](packages/java/rg)                                                         |
| [Voter ID](https://capibr.github.io/bibliotecas/titulo-eleitor)             | Validates and generates Brazilian voter ID (Título de eleitor)      | [TS](packages/js/titulo-eleitor) · [PHP](packages/php/titulo-eleitor) · [Python](packages/python/titulo-eleitor) · [Java](packages/java/titulo-eleitor)         |
| [Certificate](https://capibr.github.io/bibliotecas/certidao)                | Birth, marriage, and death certificate registration numbers         | [TS](packages/js/certidao) · [PHP](packages/php/certidao) · [Python](packages/python/certidao) · [Java](packages/java/certidao)                                 |
| [CNH](https://capibr.github.io/bibliotecas/cnh)                             | Validates and generates driver's license (CNH) registration numbers | [TS](packages/js/cnh) · [PHP](packages/php/cnh) · [Python](packages/python/cnh) · [Java](packages/java/cnh)                                                     |
| [RENAVAM](https://capibr.github.io/bibliotecas/renavam)                     | Validates and generates RENAVAM vehicle numbers                     | [TS](packages/js/renavam) · [PHP](packages/php/renavam) · [Python](packages/python/renavam) · [Java](packages/java/renavam)                                     |
| [License plate](https://capibr.github.io/bibliotecas/license-plate)         | Validates, formats, and generates Mercosul and legacy plates        | [TS](packages/js/license-plate) · [PHP](packages/php/license-plate) · [Python](packages/python/license-plate) · [Java](packages/java/license-plate)             |
| [PIS/PASEP](https://capibr.github.io/bibliotecas/pis)                       | Validates, formats, and generates PIS/PASEP (also NIT and NIS)      | [TS](packages/js/pis) · [PHP](packages/php/pis) · [Python](packages/python/pis) · [Java](packages/java/pis)                                                     |
| [CNS](https://capibr.github.io/bibliotecas/cns)                             | Validates, formats, and generates SUS health cards (final & temp)   | [TS](packages/js/cns) · [PHP](packages/php/cns) · [Python](packages/python/cns) · [Java](packages/java/cns)                                                     |
| [PIX key](https://capibr.github.io/bibliotecas/pix)                         | Validates and generates PIX keys (CPF, CNPJ, email, phone, random)  | [TS](packages/js/pix) · [PHP](packages/php/pix) · [Python](packages/python/pix) · [Java](packages/java/pix)                                                     |
| [Pix copy and paste](https://capibr.github.io/bibliotecas/pix-copia-e-cola) | Parses, validates, and builds BR Code (key, amount, txid, CRC16)    | [TS](packages/js/pix-copia-e-cola) · [PHP](packages/php/pix-copia-e-cola) · [Python](packages/python/pix-copia-e-cola) · [Java](packages/java/pix-copia-e-cola) |
| [Boleto](https://capibr.github.io/bibliotecas/boleto)                       | Digitable line and barcode, with due date and amount                | [TS](packages/js/boleto) · [PHP](packages/php/boleto) · [Python](packages/python/boleto) · [Java](packages/java/boleto)                                         |
| [Bank account](https://capibr.github.io/bibliotecas/bank-account)           | Branch and account check digits (BB, Santander, Bradesco, Itaú)     | [TS](packages/js/bank-account) · [PHP](packages/php/bank-account) · [Python](packages/python/bank-account) · [Java](packages/java/bank-account)                 |
| [Payment card](https://capibr.github.io/bibliotecas/payment-card)           | Card number (Luhn) and card brand                                   | [TS](packages/js/payment-card) · [PHP](packages/php/payment-card) · [Python](packages/python/payment-card) · [Java](packages/java/payment-card)                 |
| [Banks](https://capibr.github.io/bibliotecas/banks)                         | STR participants: lookup by COMPE code and ISPB                     | [TS](packages/js/banks) · [PHP](packages/php/banks) · [Python](packages/python/banks) · [Java](packages/java/banks)                                             |
| [NF-e key](https://capibr.github.io/bibliotecas/chave-nfe)                  | 44-digit access key for NF-e, NFC-e, CT-e, and more                 | [TS](packages/js/chave-nfe) · [PHP](packages/php/chave-nfe) · [Python](packages/python/chave-nfe) · [Java](packages/java/chave-nfe)                             |
| [NCM](https://capibr.github.io/bibliotecas/ncm)                             | Current NCM table: hierarchy, search, and validity dates            | [TS](packages/js/ncm) · [PHP](packages/php/ncm) · [Python](packages/python/ncm) · [Java](packages/java/ncm)                                                     |
| [CFOP](https://capibr.github.io/bibliotecas/cfop)                           | NF-e CFOP table: lookup, validity, and accent-insensitive search    | [TS](packages/js/cfop) · [PHP](packages/php/cfop) · [Python](packages/python/cfop) · [Java](packages/java/cfop)                                                 |
| [CEP](https://capibr.github.io/bibliotecas/cep)                             | Validates, formats, and generates CEP postal codes (format only)    | [TS](packages/js/cep) · [PHP](packages/php/cep) · [Python](packages/python/cep) · [Java](packages/java/cep)                                                     |
| [Phone](https://capibr.github.io/bibliotecas/phone)                         | Landline, mobile, 0800, and public utility numbers (Anatel rules)   | [TS](packages/js/phone) · [PHP](packages/php/phone) · [Python](packages/python/phone) · [Java](packages/java/phone)                                             |
| [DDD](https://capibr.github.io/bibliotecas/ddd)                             | Anatel area codes (DDD), with state and main cities                 | [TS](packages/js/ddd) · [PHP](packages/php/ddd) · [Python](packages/python/ddd) · [Java](packages/java/ddd)                                                     |
| [IBGE](https://capibr.github.io/bibliotecas/ibge)                           | DTB states and municipalities: codes, names, regions, and search    | [TS](packages/js/ibge) · [PHP](packages/php/ibge) · [Python](packages/python/ibge) · [Java](packages/java/ibge)                                                 |
| [Holidays](https://capibr.github.io/bibliotecas/holidays)                   | National, state, and optional holidays from 1950 onward             | [TS](packages/js/holidays) · [PHP](packages/php/holidays) · [Python](packages/python/holidays) · [Java](packages/java/holidays)                                 |
| [Business days](https://capibr.github.io/bibliotecas/business-days)         | Checks, adds, and counts business days using holidays               | [TS](packages/js/business-days) · [PHP](packages/php/business-days) · [Python](packages/python/business-days) · [Java](packages/java/business-days)             |
| [Number to words](https://capibr.github.io/bibliotecas/number-to-words)     | Numbers, BRL currency amounts, and ordinals in Portuguese words     | [TS](packages/js/number-to-words) · [PHP](packages/php/number-to-words) · [Python](packages/python/number-to-words) · [Java](packages/java/number-to-words)     |
| [Fake data](https://capibr.github.io/bibliotecas/fake-data)                 | Consistent seeded person, company, vehicle, and card test data      | [TS](packages/js/fake-data) · [PHP](packages/php/fake-data) · [Python](packages/python/fake-data) · [Java](packages/java/fake-data)                             |
| [Faker](https://capibr.github.io/bibliotecas/faker)                         | Faker plugin (JS and PHP) with Brazilian documents                  | [TS](packages/js/faker) · [PHP](packages/php/faker-provider)                                                                                                    |
| [CLI](https://capibr.github.io/bibliotecas/cli)                             | The `capibr` command-line tool                                      | [TS](packages/js/cli)                                                                                                                                           |
| [core](https://capibr.github.io/bibliotecas/core)                           | Shared base: reason codes, validation result, and base class        | [TS](packages/js/core) · [PHP](packages/php/core) · [Python](packages/python/core) · [Java](packages/java/core)                                                 |

Packages are in the `0.x` series: the API may still change before version `1.0`.

## Validation result

`validate()` returns the same shape in every language (in Python, `result.to_dict()` produces the
exact TypeScript keys; in Java, `result.toMap()`):

| Field        | Meaning                                                                    |
| ------------ | -------------------------------------------------------------------------- |
| `valid`      | `true` or `false`                                                          |
| `reason`     | Why it is invalid as a stable code; `null` when valid                      |
| `normalized` | The input without formatting (`52998224725`)                               |
| `meta`       | Extra data derived from the number (CPF tax region, card brand), or `null` |

`holidays`, `business-days`, `number-to-words`, `ddd`, `banks`, `ibge`, `ncm`, `cfop`, `fake-data`,
and `faker` do not validate a document, so they do not have `validate()`: each has its own API,
described in its package README.

<details>
<summary><b>The <code>reason</code> codes</b></summary>

<br>

| Code              | When                                                                   |
| ----------------- | ---------------------------------------------------------------------- |
| `invalid_format`  | Wrong characters or format (including non-string input such as `null`) |
| `wrong_length`    | Right character type, wrong length                                     |
| `bad_check_digit` | Check digits do not match                                              |
| `unknown_uf`      | The indicated state (UF) does not exist                                |
| `known_invalid`   | Reserved sequence that is never issued (`111.111.111-11`)              |
| `denied`          | The value is in a denylist you provided                                |

When more than one reason would apply, the answer is the same across all languages: the lists you
pass are checked first (a value on the allowlist is always valid, and one on the denylist is always
`denied`), and then each document runs its own checks and returns the first failure. Not every
document uses every code; the canonical list lives in
[`spec/schema/reasons.json`](spec/schema/reasons.json).

These codes are meant for your code to handle and for translation keys: their names never change.

</details>

<details>
<summary><b>How the spec works</b></summary>

<br>

[`spec/`](spec/) is the contract across languages: each document has a case file (`spec/cpf.json`,
`spec/cnpj.json`) with inputs and expected outputs, and each language's parity tests read that same
file. A new case is added to the spec, never to a single language's tests, so no language can drift
without CI catching it.

The case file format is described by
[`spec/schema/document.schema.json`](spec/schema/document.schema.json), and packages that return
more than `validate()` have their own schema, `spec/schema/<package>.schema.json`. For CPF, the
parity tests are [`parity.test.ts`](packages/js/cpf/tests/parity.test.ts),
[`ParityTest.php`](packages/php/cpf/tests/Unit/ParityTest.php),
[`test_parity.py`](packages/python/cpf/tests/test_parity.py), and
[`ParityTest.java`](packages/java/cpf/src/test/java/io/github/capibr/cpf/ParityTest.java).

</details>

## Quality

- 100% coverage (lines, branches, functions, and statements) across all packages.
- 100% mutation testing: Stryker in TypeScript, Infection in PHP, mutmut in Python, and PIT in
  Java.
- TypeScript `strict` with ESLint; PHPStan level 9; mypy `--strict` and ruff; Error Prone and
  google-java-format.
- CI on Node 22, 24, and 26, PHP 8.3 to 8.5, Python 3.10 to 3.14, and Java 17, 21, and 25.

## Contributing

Fixes, new documents, and additional languages are welcome. For a first contribution, issues labeled
[good first issue](https://github.com/capibr/br/labels/good%20first%20issue) are a good starting
point. For everything else, start with [CONTRIBUTING.md](CONTRIBUTING.md), which covers setup,
commands, and the walkthrough for adding a new document; if you work with an AI agent, see the rules
in [AGENTS.md](AGENTS.md). Participating means following the [Code of
Conduct](CODE_OF_CONDUCT.md), and security issues should be reported privately via
[SECURITY.md](SECURITY.md).

If this project helps you, consider [sponsoring the maintainer](https://github.com/sponsors/felipesauer).

## License

[MIT](LICENSE)

<br>

<p align="center">
  <a href="https://capibr.github.io"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="56" alt="Capi, Capibr's capybara"></a><br>
  <sub>Made in Brazil, with Capi in sunglasses keeping an eye on everything.</sub>
</p>
