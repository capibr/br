<p align="center"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="72" alt="Capibr"></p>

# capibr/titulo-eleitor

Validação e geração de título de eleitor (número de inscrição eleitoral) para PHP. Funciona offline:
confere o tamanho, as sequências reservadas (`1111 1111 1111`), o código da UF (de 01 a 28) e os
dois dígitos verificadores (módulo 11), o primeiro sobre o número sequencial e o segundo sobre o
código da UF seguido do primeiro dígito. A mesma API existe em TypeScript
([`@capibr/titulo-eleitor`](https://github.com/capibr/br/tree/main/packages/js/titulo-eleitor)), em
Python
([`capibr-titulo-eleitor`](https://github.com/capibr/br/tree/main/packages/python/titulo-eleitor)) e
em Java
([`capibr-titulo-eleitor`](https://github.com/capibr/br/tree/main/packages/java/titulo-eleitor)).

**Documentação completa: [capibr.github.io/bibliotecas/titulo-eleitor](https://capibr.github.io/bibliotecas/titulo-eleitor)**

## Instalação

```sh
composer require capibr/titulo-eleitor
```

PHP 8.3 ou mais recente. Sem dependências além de
[`capibr/core`](https://github.com/capibr/br/tree/main/packages/php/core).

## Uso

Atalhos estáticos, os mesmos helpers do pacote TypeScript com o sufixo `Value`:

```php
use Capibr\TituloEleitor\TituloEleitor;

TituloEleitor::isValidValue('1234 5678 1295'); // true
TituloEleitor::isValidValue('1234 5678 1294'); // false
TituloEleitor::stripValue('1234 5678 1295');   // '123456781295'
TituloEleitor::formatValue('1234 5678 1295');  // '123456781295' (o título não tem máscara oficial)
TituloEleitor::generate();                     // um título válido

$result = TituloEleitor::validateValue('1234 5678 1294');
$result->valid;          // false
$result->reason?->value; // 'bad_check_digit'
$result->normalized;     // '123456781294'
```

Com o objeto você tem listas de permissão e de bloqueio e a versão que lança exceção:

```php
use Capibr\Core\Exceptions\ValidationException;
use Capibr\TituloEleitor\TituloEleitor;

(new TituloEleitor('1234 5678 1295'))->denyList(['123456781295'])->validate()->reason; // ReasonCode::Denied
(new TituloEleitor('1111 1111 1111'))->allowList(['111111111111'])->isValid();         // true

try {
    (new TituloEleitor('1111 1111 1111'))->validateOrFail();
} catch (ValidationException $e) {
    $e->reason; // ReasonCode::KnownInvalid
}
```

As listas comparam só os dígitos: `'1234 5678 1295'` e `'123456781295'` são o mesmo valor. A
lista de permissão vence tudo, inclusive os dígitos verificadores.

## API

| PHP                                          | TypeScript             | O que faz                                                                                 |
| -------------------------------------------- | ---------------------- | ----------------------------------------------------------------------------------------- |
| `TituloEleitor::isValidValue($v)`            | `isValid(v)`           | `true` quando é um título válido, com ou sem separadores                                  |
| `TituloEleitor::validateValue($v)`           | `validate(v)`          | `ValidationResult` com `valid`, `reason`, `normalized` e `meta` (sempre `null`)           |
| `TituloEleitor::formatValue($v)`             | `format(v)`            | O título não tem máscara oficial: devolve só os dígitos, como `stripValue()`              |
| `TituloEleitor::stripValue($v)`              | `strip(v)`             | Tira tudo o que não é dígito                                                              |
| `TituloEleitor::generate($formatted = null)` | `generate(f)`          | Um título válido e aleatório, para dados de teste (`$formatted` é aceito e não muda nada) |
| `new TituloEleitor($v)`                      | `new TituloEleitor(v)` | Mesmo comportamento, com `allowList()`, `denyList()`, `validateOrFail()` e `raw()`        |

Motivos de rejeição (`Capibr\Core\Contracts\ReasonCode`), na ordem em que são verificados (as listas
vêm antes do cálculo):

| `reason`          | Quando                                              |
| ----------------- | --------------------------------------------------- |
| `denied`          | O valor está na lista de bloqueio                   |
| `wrong_length`    | Não sobram 12 dígitos depois de tirar o resto       |
| `known_invalid`   | Os 12 dígitos são iguais (`0000 0000 0000` e afins) |
| `bad_check_digit` | Os dígitos verificadores não batem                  |
| `unknown_uf`      | O código da UF não vai de 01 a 28                   |

Os 12 dígitos são o número sequencial (8), o código da UF onde o título foi emitido (2, de 01
para São Paulo a 28 para o exterior) e os dois dígitos verificadores, como manda o art. 36 da
Resolução TSE nº 23.659/2021. O primeiro dígito é o resto por 11 da soma dos dígitos do
sequencial com pesos 2 a 9; o segundo é o resto por 11 da soma do código da UF e do primeiro
dígito com pesos 7, 8 e 9. Nos dois, resto 10 vira 0.

`generate()` serve para dados de teste: os números passam na validação, mas são aleatórios e
podem coincidir com o título de uma pessoa real.

## Licença

[MIT](https://github.com/capibr/br/blob/main/packages/php/titulo-eleitor/LICENSE)
