<p align="center">
  <a href="https://capibr.github.io/bibliotecas/cnpj"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="96" alt="Capi, a capivara da Capibr"></a>
</p>

<h1 align="center">capibr/cnpj</h1>

<p align="center">
  <strong>Validação, formatação e geração de CNPJ, numérico e alfanumérico, para PHP.</strong><br>
  Offline, sem dependências de terceiros e com a mesma API em TypeScript, Python e Java.
</p>

<p align="center">
  <a href="https://packagist.org/packages/capibr/cnpj"><img src="https://img.shields.io/packagist/v/capibr/cnpj?style=flat-square&color=1F9D55&label=packagist" alt="Versão no Packagist"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/capibr/br/ci.yml?branch=main&style=flat-square&label=CI" alt="CI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/badge/cobertura-100%25-1F9D55?style=flat-square" alt="Cobertura 100%"></a>
  <a href="https://www.php.net"><img src="https://img.shields.io/packagist/dependency-v/capibr/cnpj/php?style=flat-square&color=15402A&label=php" alt="PHP"></a>
  <a href="https://github.com/capibr/br/blob/main/packages/php/cnpj/LICENSE"><img src="https://img.shields.io/badge/licen%C3%A7a-MIT-0E2A1B?style=flat-square" alt="Licença MIT"></a>
</p>

<p align="center">
  <a href="https://capibr.github.io/bibliotecas/cnpj"><b>Documentação</b></a> ·
  <a href="https://capibr.github.io/ferramentas/#validador-de-cnpj">Testar no navegador</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/js/cnpj">TypeScript</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/python/cnpj">Python</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/java/cnpj">Java</a>
</p>

<br>

Aceita o formato numérico e o **CNPJ alfanumérico**, que a Receita Federal emite a partir de julho
de 2026. Confere o tamanho, os caracteres, as sequências reservadas (`00.000.000/0000-00`) e os dois
dígitos verificadores (módulo 11), e informa se é matriz e se é alfanumérico.

## Instalação

```sh
composer require capibr/cnpj
```

PHP 8.3 ou mais recente. Sem dependências além de
[`capibr/core`](https://github.com/capibr/br/tree/main/packages/php/core).

## Uso

Atalhos estáticos, os mesmos helpers do pacote TypeScript com o sufixo `Value`:

```php
use Capibr\Cnpj\Cnpj;

Cnpj::isValidValue('84.773.274/0001-03'); // true
Cnpj::isValidValue('12.ABC.345/01DE-35'); // true (alfanumérico)
Cnpj::isValidValue('84.773.274/0001-04'); // false
Cnpj::formatValue('12abc34501de35');      // '12.ABC.345/01DE-35'
Cnpj::stripValue('12.abc.345/01de-35');   // '12ABC34501DE35'
Cnpj::generate();                         // um CNPJ numérico válido, sem máscara
Cnpj::generate(true);                     // um CNPJ numérico válido, com máscara
Cnpj::generate(false, true);              // um CNPJ alfanumérico válido, sem máscara

$result = Cnpj::validateValue('84.773.274/0001-04');
$result->valid;          // false
$result->reason?->value; // 'bad_check_digit'
$result->normalized;     // '84773274000104'

$meta = Cnpj::validateValue('12.ABC.345/01DE-35')->meta;
$meta?->isHeadOffice;    // false
$meta?->isAlphanumeric;  // true
```

Com o objeto você tem listas de permissão e de bloqueio e a versão que lança exceção:

```php
use Capibr\Cnpj\Cnpj;
use Capibr\Core\Exceptions\ValidationException;

(new Cnpj('84.773.274/0001-03'))->denyList(['84773274000103'])->validate()->reason; // ReasonCode::Denied
(new Cnpj('11.111.111/1111-11'))->allowList(['11111111111111'])->isValid();         // true

try {
    (new Cnpj('11.111.111/1111-11'))->validateOrFail();
} catch (ValidationException $e) {
    $e->reason; // ReasonCode::KnownInvalid
}
```

As listas comparam o valor sem máscara e em maiúsculas: `'12.abc.345/01de-35'` e
`'12ABC34501DE35'` são o mesmo valor. A lista de permissão vence tudo, inclusive o dígito
verificador, e um valor aceito por ela não traz `meta`.

## API

| PHP                                                         | TypeScript       | O que faz                                                                                    |
| ----------------------------------------------------------- | ---------------- | -------------------------------------------------------------------------------------------- |
| `Cnpj::isValidValue($v)`                                    | `isValid(v)`     | `true` quando é um CNPJ válido (numérico ou alfanumérico), com ou sem máscara                |
| `Cnpj::validateValue($v)`                                   | `validate(v)`    | `ValidationResult` com `valid`, `reason`, `normalized` e `meta`                              |
| `Cnpj::formatValue($v)`                                     | `format(v)`      | Aplica a máscara `00.000.000/0000-00`; o que não cabe na máscara volta só sem os separadores |
| `Cnpj::stripValue($v)`                                      | `strip(v)`       | Tira os separadores (espaços, `.`, `/` e `-`) e passa as letras para maiúsculas              |
| `Cnpj::generate($formatted = false, $alphanumeric = false)` | `generate(f, a)` | Um CNPJ válido e aleatório, para dados de teste                                              |
| `new Cnpj($v)`                                              | `new Cnpj(v)`    | Mesmo comportamento, com `allowList()`, `denyList()`, `validateOrFail()` e `raw()`           |

### Motivos de rejeição

Os valores de `Capibr\Core\Contracts\ReasonCode`, na ordem em que são verificados (as listas vêm
antes do cálculo):

| `reason`          | Quando                                                                              |
| ----------------- | ----------------------------------------------------------------------------------- |
| `denied`          | O valor está na lista de bloqueio                                                   |
| `wrong_length`    | Não sobram 14 caracteres depois de tirar os separadores                             |
| `invalid_format`  | Sobra um caractere fora de `0-9A-Z` no corpo ou uma letra nos dígitos verificadores |
| `known_invalid`   | Os 14 dígitos são iguais (`00.000.000/0000-00` a `99.999.999/9999-99`)              |
| `bad_check_digit` | Os dígitos verificadores não batem                                                  |

O tamanho conta bytes (`strlen()`), e as outras linguagens contam do mesmo jeito (bytes UTF-8), para
que todas deem o mesmo motivo quando a entrada tem acentos: `'é'` conta como 2.

`meta` traz dois campos:

| Campo                  | O que diz                                                          |
| ---------------------- | ------------------------------------------------------------------ |
| `meta->isHeadOffice`   | `true` quando a ordem (posições 9 a 12) é `0001`, isto é, a matriz |
| `meta->isAlphanumeric` | `true` quando o CNPJ tem alguma letra                              |

`generate()` serve para dados de teste: os números passam na validação, mas são aleatórios e
podem coincidir com o CNPJ de uma empresa real. Com `$alphanumeric = true`, o corpo tem pelo
menos uma letra.

## O CNPJ alfanumérico

A partir de julho de 2026 a Receita Federal passa a emitir CNPJs com letras: as 12 primeiras
posições (raiz e ordem) aceitam `0-9` e `A-Z`, e as 2 últimas (os dígitos verificadores)
continuam sendo números. Os CNPJs numéricos já emitidos continuam valendo. O cálculo do dígito
verificador é o mesmo módulo 11 de sempre, com cada caractere valendo o seu código ASCII menos
48: `0` a `9` valem 0 a 9 e `A` a `Z` valem 17 a 42.

Letras minúsculas são aceitas e convertidas para maiúsculas (`stripValue()` e `normalized` já
vêm em maiúsculas).

## Licença

[MIT](https://github.com/capibr/br/blob/main/packages/php/cnpj/LICENSE) · Parte da
[Capibr](https://github.com/capibr), ferramentas abertas para o que só existe no Brasil.
