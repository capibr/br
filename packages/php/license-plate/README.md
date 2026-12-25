<p align="center"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="72" alt="Capibr"></p>

# capibr/license-plate

Validação, formatação e geração de placas de veículos, no padrão Mercosul e no padrão antigo, para
PHP. Funciona offline: confere o tamanho (7 caracteres) e o padrão, Mercosul (três letras, um
número, uma letra e dois números, como `BRA1A23`) ou antigo (três letras e quatro números, como
`ABC-1234`), e informa qual dos dois a placa usa. A mesma API existe em TypeScript
([`@capibr/license-plate`](https://github.com/capibr/br/tree/main/packages/js/license-plate)), em
Python
([`capibr-license-plate`](https://github.com/capibr/br/tree/main/packages/python/license-plate)) e
em Java
([`capibr-license-plate`](https://github.com/capibr/br/tree/main/packages/java/license-plate)).

**Documentação completa:
[capibr.github.io/bibliotecas/license-plate](https://capibr.github.io/bibliotecas/license-plate)**

## Instalação

```sh
composer require capibr/license-plate
```

PHP 8.3 ou mais recente. Sem dependências além de
[`capibr/core`](https://github.com/capibr/br/tree/main/packages/php/core).

## Uso

Atalhos estáticos, os mesmos helpers do pacote TypeScript com o sufixo `Value`:

```php
use Capibr\LicensePlate\LicensePlate;

LicensePlate::isValidValue('BRA1A23');  // true
LicensePlate::isValidValue('bra-1a23'); // true
LicensePlate::isValidValue('ABC-1234'); // true (padrão antigo)
LicensePlate::isValidValue('BRA1AA3');  // false
LicensePlate::stripValue('abc-1234');   // 'ABC1234'
LicensePlate::formatValue('abc1234');   // 'ABC-1234' (a placa antiga leva hífen)
LicensePlate::formatValue('bra-1a23');  // 'BRA1A23' (a placa Mercosul não tem separador)
LicensePlate::generate();               // uma placa Mercosul válida
LicensePlate::generate(true, true);     // uma placa antiga válida, com hífen

LicensePlate::validateValue('bra-1a23')->meta?->pattern; // 'mercosul'
LicensePlate::validateValue('ABC-1234')->meta?->pattern; // 'old'

$result = LicensePlate::validateValue('BRA1AA3');
$result->valid;          // false
$result->reason?->value; // 'invalid_format'
```

Com o objeto você tem listas de permissão e de bloqueio e a versão que lança exceção:

```php
use Capibr\Core\Exceptions\ValidationException;
use Capibr\LicensePlate\LicensePlate;

(new LicensePlate('BRA1A23'))->denyList(['bra-1a23'])->validate()->reason; // ReasonCode::Denied
(new LicensePlate('BRA1AA3'))->allowList(['BRA1AA3'])->isValid();          // true

try {
    (new LicensePlate('BRA1AA3'))->validateOrFail();
} catch (ValidationException $e) {
    $e->reason; // ReasonCode::InvalidFormat
}
```

As listas comparam o valor normalizado: `'bra-1a23'` e `'BRA1A23'` são o mesmo valor. A lista de
permissão vence tudo, e um valor aceito por ela não traz `meta`.

## API

| PHP                                | TypeScript            | O que faz                                                                                |
| ---------------------------------- | --------------------- | ---------------------------------------------------------------------------------------- |
| `LicensePlate::isValidValue($v)`   | `isValid(v)`          | `true` quando é uma placa válida, com ou sem separadores                                 |
| `LicensePlate::validateValue($v)`  | `validate(v)`         | `ValidationResult` com `valid`, `reason`, `normalized` e `meta`                          |
| `LicensePlate::formatValue($v)`    | `format(v)`           | Põe o hífen na placa antiga (`ABC-1234`); o resto, Mercosul inclusive, volta normalizado |
| `LicensePlate::stripValue($v)`     | `strip(v)`            | Passa as letras para maiúsculas e tira tudo o que não é `A-Z` ou `0-9`                   |
| `LicensePlate::generate($f, $old)` | `generate(f, o)`      | Uma placa válida para teste: Mercosul, ou antiga com `$old`; `$f` põe o hífen            |
| `new LicensePlate($v)`             | `new LicensePlate(v)` | Mesmo comportamento, com `allowList()`, `denyList()`, `validateOrFail()` e `raw()`       |

Motivos de rejeição (`Capibr\Core\Contracts\ReasonCode`), na ordem em que são verificados (as listas
vêm antes do padrão):

| `reason`         | Quando                                                |
| ---------------- | ----------------------------------------------------- |
| `denied`         | O valor está na lista de bloqueio                     |
| `wrong_length`   | Não sobram 7 letras e números depois de tirar o resto |
| `invalid_format` | Os 7 caracteres não seguem nenhum dos dois padrões    |

`meta->pattern` traz o padrão da placa válida: `'mercosul'` ou `'old'` (padrão antigo).

Só as letras sem acento (`a-z`) viram maiúsculas; qualquer outro caractere, inclusive letras com
acento e caracteres fora do ASCII, é descartado, do mesmo jeito em todas as linguagens.

`generate()` serve para dados de teste: as placas passam na validação, mas são aleatórias e
podem coincidir com a placa de um veículo real.

O padrão antigo segue valendo: a Resolução CONTRAN nº 969/2022 descreve a placa anterior como três
letras e quatro números no formato `AAA-1111` e deixa os veículos circularem com ela até trocarem de
placa.

## Licença

[MIT](https://github.com/capibr/br/blob/main/packages/php/license-plate/LICENSE)
