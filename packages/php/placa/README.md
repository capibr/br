<p align="center"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="72" alt="Capibr"></p>

# capibr/placa

Validação e geração de placas de veículos no padrão Mercosul para PHP. Funciona offline: confere
o tamanho (7 caracteres) e o padrão (três letras, um número, uma letra e dois números, como
`BRA1A23`). A mesma API existe em TypeScript, no pacote
[`@capibr/placa`](https://github.com/capibr/br/tree/main/packages/js/placa).

**Documentação completa: [capibr.github.io/bibliotecas/placa](https://capibr.github.io/bibliotecas/placa)**

## Instalação

```sh
composer require capibr/placa
```

PHP 8.3 ou mais recente. Sem dependências além de [`capibr/core`](../core).

## Uso

Atalhos estáticos, os mesmos helpers do pacote TypeScript com o sufixo `Value`:

```php
use Capibr\Placa\Placa;

Placa::isValidValue('BRA1A23');  // true
Placa::isValidValue('bra-1a23'); // true
Placa::isValidValue('BRA1AA3');  // false
Placa::stripValue('bra-1a23');   // 'BRA1A23'
Placa::formatValue('bra-1a23');  // 'BRA1A23' (a placa Mercosul não tem separador)
Placa::generate();               // uma placa Mercosul válida

Placa::validateValue('bra-1a23')->meta?->pattern; // 'mercosul'

$result = Placa::validateValue('BRA1AA3');
$result->valid;          // false
$result->reason?->value; // 'invalid_format'
```

Com o objeto você tem listas de permissão e de bloqueio e a versão que lança exceção:

```php
use Capibr\Core\Exceptions\ValidationException;
use Capibr\Placa\Placa;

(new Placa('BRA1A23'))->denyList(['bra-1a23'])->validate()->reason; // ReasonCode::Denied
(new Placa('BRA1AA3'))->allowList(['BRA1AA3'])->isValid();          // true

try {
    (new Placa('BRA1AA3'))->validateOrFail();
} catch (ValidationException $e) {
    $e->reason; // ReasonCode::InvalidFormat
}
```

As listas comparam o valor normalizado: `'bra-1a23'` e `'BRA1A23'` são o mesmo valor. A lista de
permissão vence tudo, e um valor aceito por ela não traz `meta`.

## API

| PHP                           | TypeScript     | O que faz                                                                          |
| ----------------------------- | -------------- | ---------------------------------------------------------------------------------- |
| `Placa::isValidValue($v)`     | `isValid(v)`   | `true` quando é uma placa válida, com ou sem separadores                           |
| `Placa::validateValue($v)`    | `validate(v)`  | `ValidationResult` com `valid`, `reason`, `normalized` e `meta`                    |
| `Placa::formatValue($v)`      | `format(v)`    | A placa Mercosul não tem separador: devolve o valor normalizado                    |
| `Placa::stripValue($v)`       | `strip(v)`     | Passa as letras para maiúsculas e tira tudo o que não é `A-Z` ou `0-9`             |
| `Placa::generate($formatted)` | `generate(f)`  | Uma placa Mercosul válida e aleatória, para dados de teste                         |
| `new Placa($v)`               | `new Placa(v)` | Mesmo comportamento, com `allowList()`, `denyList()`, `validateOrFail()` e `raw()` |

Motivos de rejeição (`Capibr\Core\Contracts\ReasonCode`), na ordem em que são verificados (as listas vêm antes do padrão):

| `reason`         | Quando                                                |
| ---------------- | ----------------------------------------------------- |
| `denied`         | O valor está na lista de bloqueio                     |
| `wrong_length`   | Não sobram 7 letras e números depois de tirar o resto |
| `invalid_format` | Os 7 caracteres não seguem o padrão                   |

`meta->pattern` traz o padrão da placa válida: `'mercosul'`.

Só as letras sem acento (`a-z`) viram maiúsculas; qualquer outro caractere, inclusive letras com
acento e caracteres fora do ASCII, é descartado, do mesmo jeito em PHP e em TypeScript.

`generate()` serve para dados de teste: as placas passam na validação, mas são aleatórias e
podem coincidir com a placa de um veículo real.

## Licença

[MIT](LICENSE)
