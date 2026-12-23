# capibr/cpf

Validação, formatação e geração de CPF (Cadastro de Pessoas Físicas) para PHP. Funciona
offline: confere o tamanho, as sequências reservadas (`111.111.111-11`) e os dois dígitos
verificadores (módulo 11), e informa a região fiscal pelo nono dígito.

## Instalação

```sh
composer require capibr/cpf
```

PHP 8.3 ou mais recente.

## Uso

Atalhos estáticos (os mesmos helpers do pacote JavaScript, com o sufixo `Value`):

```php
use Capibr\Cpf\Cpf;

Cpf::isValidValue('529.982.247-25'); // true
Cpf::formatValue('52998224725');     // '529.982.247-25'
Cpf::stripValue('529.982.247-25');   // '52998224725'
Cpf::generate();                     // um CPF válido, sem máscara
Cpf::generate(true);                 // um CPF válido, com máscara

$result = Cpf::validateValue('529.982.247-24');
$result->valid;          // false
$result->reason?->value; // 'bad_check_digit'

Cpf::validateValue('529.982.247-25')->meta?->uf; // 'ES-RJ' (região fiscal)
```

Com o objeto você tem listas de permissão e bloqueio e a versão que lança exceção:

```php
use Capibr\Core\Exceptions\ValidationException;
use Capibr\Cpf\Cpf;

(new Cpf('529.982.247-25'))->denyList(['52998224725'])->validate()->reason; // ReasonCode::Denied

try {
    (new Cpf('111.111.111-11'))->validateOrFail();
} catch (ValidationException $e) {
    $e->reason; // ReasonCode::KnownInvalid
}
```

| PHP                         | JavaScript    |
| --------------------------- | ------------- |
| `Cpf::validateValue($v)`    | `validate(v)` |
| `Cpf::isValidValue($v)`     | `isValid(v)`  |
| `Cpf::formatValue($v)`      | `format(v)`   |
| `Cpf::stripValue($v)`       | `strip(v)`    |
| `Cpf::generate($formatted)` | `generate(f)` |

`generate()` serve para dados de teste: os números passam na validação, mas são aleatórios e
podem coincidir com o CPF de uma pessoa real.

## Licença

MIT
