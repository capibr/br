<p align="center"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="72" alt="Capibr"></p>

# capibr/cnpj

Validação, formatação e geração de CNPJ (Cadastro Nacional da Pessoa Jurídica) para PHP, no formato
numérico e no **CNPJ alfanumérico** que a Receita Federal emite a partir de julho de 2026. Funciona
offline: confere o tamanho, os caracteres, as sequências reservadas (`00.000.000/0000-00`) e os dois
dígitos verificadores (módulo 11), e informa se é matriz e se é alfanumérico. A mesma API existe em
TypeScript ([`@capibr/cnpj`](https://github.com/capibr/br/tree/main/packages/js/cnpj)), em Python
([`capibr-cnpj`](https://github.com/capibr/br/tree/main/packages/python/cnpj)) e em Java
([`capibr-cnpj`](https://github.com/capibr/br/tree/main/packages/java/cnpj)).

**Documentação completa: [capibr.github.io/bibliotecas/cnpj](https://capibr.github.io/bibliotecas/cnpj)**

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

Motivos de rejeição (`Capibr\Core\Contracts\ReasonCode`), na ordem em que são verificados (as
listas vêm antes do cálculo):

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

[MIT](https://github.com/capibr/br/blob/main/packages/php/cnpj/LICENSE)
