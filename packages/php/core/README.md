<p align="center"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="72" alt="Capibr"></p>

# capibr/core

Base compartilhada dos pacotes Capibr para PHP. Você só precisa dela diretamente para escrever um
validador novo; os pacotes de documento (como [`capibr/cpf`](../cpf)) já a instalam como
dependência. A mesma base existe em TypeScript
([`@capibr/core`](https://github.com/capibr/br/tree/main/packages/js/core)), em Python
([`capibr-core`](https://github.com/capibr/br/tree/main/packages/python/core)) e em Java
([`capibr-core`](https://github.com/capibr/br/tree/main/packages/java/core)).

**Documentação completa: [capibr.github.io/bibliotecas/core](https://capibr.github.io/bibliotecas/core)**

## Instalação

```sh
composer require capibr/core
```

PHP 8.3 ou mais recente, sem dependências.

## Uso

Um validador estende `AbstractValidatableDocument` e implementa `doValidate()`, que devolve
`null` quando o valor é válido ou o `ReasonCode` que se aplica:

```php
use Capibr\Core\Contracts\AbstractValidatableDocument;
use Capibr\Core\Contracts\ReasonCode;

final class LicensePlate extends AbstractValidatableDocument
{
    protected function documentName(): string
    {
        return 'license-plate';
    }

    protected function doValidate(): ?ReasonCode
    {
        return strlen($this->strip()) === 7 ? null : ReasonCode::WrongLength;
    }
}

(new LicensePlate('ABC-1234'))->validate()->reason; // ReasonCode::WrongLength
```

A classe base cuida das listas de permissão e de bloqueio, de `isValid()`, de
`validateOrFail()` e da montagem do resultado.

## API

Tudo no namespace `Capibr\Core`:

| Classe                                  | O que é                                                                                                                          |
| --------------------------------------- | -------------------------------------------------------------------------------------------------------------------------------- |
| `Contracts\AbstractValidatableDocument` | Base dos validadores: `validate()`, `isValid()`, `validateOrFail()`, `allowList()`, `denyList()`, `raw()`, `strip()`, `format()` |
| `Contracts\ValidatableDocument`         | O contrato que a classe base implementa                                                                                          |
| `Contracts\ReasonCode`                  | Enum dos códigos de motivo: `invalid_format`, `wrong_length`, `bad_check_digit`, `unknown_uf`, `known_invalid`, `denied`         |
| `Contracts\ValidationResult`            | `valid`, `reason`, `normalized` e `meta`, somente leitura                                                                        |
| `Contracts\DocumentMeta`                | Os metadados (`uf`, `type`, `brand`, `keyType`, `isHeadOffice`, `isAlphanumeric`, `pattern`)                                     |
| `Exceptions\ValidationException`        | Lançada por `validateOrFail()`, com `document`, `reason` e `normalized`                                                          |
| `Support\Random`                        | `randomInt()` e `randomDigits()` para os geradores de documentos de teste (usa `random_int()`)                                   |

O que uma subclasse pode sobrescrever: `doValidate()` e `documentName()` (obrigatórios),
`extractMeta()`, `sanitize()` (por padrão tira tudo o que não é dígito) e `mask()` (por padrão
não aplica máscara).

## Licença

[MIT](LICENSE)
