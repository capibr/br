<p align="center">
  <a href="https://capibr.github.io/bibliotecas/cpf"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="96" alt="Capi, a capivara da Capibr"></a>
</p>

<h1 align="center">capibr/cpf</h1>

<p align="center">
  <strong>Validação, formatação e geração de CPF para PHP.</strong><br>
  Offline, sem dependências de terceiros e com a mesma API em TypeScript, Python e Java.
</p>

<p align="center">
  <a href="https://packagist.org/packages/capibr/cpf"><img src="https://img.shields.io/packagist/v/capibr/cpf?style=flat-square&color=1F9D55&label=packagist" alt="Versão no Packagist"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/capibr/br/ci.yml?branch=main&style=flat-square&label=CI" alt="CI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/badge/cobertura-100%25-1F9D55?style=flat-square" alt="Cobertura 100%"></a>
  <a href="https://www.php.net"><img src="https://img.shields.io/packagist/dependency-v/capibr/cpf/php?style=flat-square&color=15402A&label=php" alt="PHP"></a>
  <a href="https://github.com/capibr/br/blob/main/packages/php/cpf/LICENSE"><img src="https://img.shields.io/badge/licen%C3%A7a-MIT-0E2A1B?style=flat-square" alt="Licença MIT"></a>
</p>

<p align="center">
  <a href="https://capibr.github.io/bibliotecas/cpf"><b>Documentação</b></a> ·
  <a href="https://capibr.github.io/ferramentas/#validador-de-cpf">Testar no navegador</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/js/cpf">TypeScript</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/python/cpf">Python</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/java/cpf">Java</a>
</p>

<br>

Confere o tamanho, as sequências reservadas (`111.111.111-11`) e os dois dígitos verificadores
(módulo 11), e informa a região fiscal pelo nono dígito.

## Instalação

```sh
composer require capibr/cpf
```

PHP 8.3 ou mais recente. Sem dependências além de
[`capibr/core`](https://github.com/capibr/br/tree/main/packages/php/core).

## Uso

Atalhos estáticos, os mesmos helpers do pacote TypeScript com o sufixo `Value`:

```php
use Capibr\Cpf\Cpf;

Cpf::isValidValue('529.982.247-25'); // true
Cpf::isValidValue('529.982.247-24'); // false
Cpf::formatValue('52998224725');     // '529.982.247-25'
Cpf::stripValue('529.982.247-25');   // '52998224725'
Cpf::generate();                     // um CPF válido, sem máscara
Cpf::generate(true);                 // um CPF válido, com máscara

$result = Cpf::validateValue('529.982.247-24');
$result->valid;          // false
$result->reason?->value; // 'bad_check_digit'
$result->normalized;     // '52998224724'

Cpf::validateValue('529.982.247-25')->meta?->uf; // 'ES-RJ' (região fiscal)
```

Com o objeto você tem listas de permissão e de bloqueio e a versão que lança exceção:

```php
use Capibr\Core\Exceptions\ValidationException;
use Capibr\Cpf\Cpf;

(new Cpf('529.982.247-25'))->denyList(['52998224725'])->validate()->reason; // ReasonCode::Denied
(new Cpf('111.111.111-11'))->allowList(['111.111.111-11'])->isValid();      // true

try {
    (new Cpf('111.111.111-11'))->validateOrFail();
} catch (ValidationException $e) {
    $e->reason; // ReasonCode::KnownInvalid
}
```

As listas comparam sem máscara: `'529.982.247-25'` e `'52998224725'` são o mesmo valor. A lista
de permissão vence tudo, inclusive o dígito verificador, e um valor aceito por ela não traz
`meta`.

## API

| PHP                                 | TypeScript    | O que faz                                                                                |
| ----------------------------------- | ------------- | ---------------------------------------------------------------------------------------- |
| `Cpf::isValidValue($v)`             | `isValid(v)`  | `true` quando é um CPF válido, com ou sem máscara                                        |
| `Cpf::validateValue($v)`            | `validate(v)` | `ValidationResult` com `valid`, `reason`, `normalized` e `meta`                          |
| `Cpf::formatValue($v)`              | `format(v)`   | Aplica a máscara `000.000.000-00`; o que não cabe na máscara volta só sem os separadores |
| `Cpf::stripValue($v)`               | `strip(v)`    | Tira tudo o que não é dígito                                                             |
| `Cpf::generate($formatted = false)` | `generate(f)` | Um CPF válido e aleatório, para dados de teste                                           |
| `new Cpf($v)`                       | `new Cpf(v)`  | Mesmo comportamento, com `allowList()`, `denyList()`, `validateOrFail()` e `raw()`       |

### Motivos de rejeição

Os valores de `Capibr\Core\Contracts\ReasonCode`, na ordem em que são verificados (as listas vêm
antes do cálculo):

| `reason`          | Quando                                                         |
| ----------------- | -------------------------------------------------------------- |
| `denied`          | O valor está na lista de bloqueio                              |
| `wrong_length`    | Não sobram 11 dígitos depois de tirar o resto                  |
| `known_invalid`   | Os 11 dígitos são iguais (`000.000.000-00` a `999.999.999-99`) |
| `bad_check_digit` | Os dígitos verificadores não batem                             |

### Região fiscal

`meta->uf` traz a região fiscal do nono dígito, que é um grupo de estados e não um estado só:

| 9º dígito | `meta->uf`          | 9º dígito | `meta->uf` |
| --------- | ------------------- | --------- | ---------- |
| 0         | `RS`                | 5         | `BA-SE`    |
| 1         | `DF-GO-MS-MT-TO`    | 6         | `MG`       |
| 2         | `AC-AM-AP-PA-RO-RR` | 7         | `ES-RJ`    |
| 3         | `CE-MA-PI`          | 8         | `SP`       |
| 4         | `AL-PB-PE-RN`       | 9         | `PR-SC`    |

`generate()` serve para dados de teste: os números passam na validação, mas são aleatórios e
podem coincidir com o CPF de uma pessoa real.

## Licença

[MIT](https://github.com/capibr/br/blob/main/packages/php/cpf/LICENSE) · Parte da
[Capibr](https://github.com/capibr), ferramentas abertas para o que só existe no Brasil.
