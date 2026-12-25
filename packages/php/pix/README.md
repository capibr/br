<p align="center"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="72" alt="Capibr"></p>

# capibr/pix

Validação e geração de chaves PIX para PHP: CPF, CNPJ, e-mail, telefone e chave aleatória (EVP).
Funciona offline: descobre o tipo da chave pelo formato, confere o dígito verificador das chaves CPF
e CNPJ e devolve o tipo em `meta->keyType`. Não consulta o DICT do Banco Central, então não diz se a
chave está cadastrada. A mesma API existe em TypeScript
([`@capibr/pix`](https://github.com/capibr/br/tree/main/packages/js/pix)), em Python
([`capibr-pix`](https://github.com/capibr/br/tree/main/packages/python/pix)) e em Java
([`capibr-pix`](https://github.com/capibr/br/tree/main/packages/java/pix)).

**Documentação completa: [capibr.github.io/bibliotecas/pix](https://capibr.github.io/bibliotecas/pix)**

## Instalação

```sh
composer require capibr/pix
```

PHP 8.3 ou mais recente. Depende de
[`capibr/core`](https://github.com/capibr/br/tree/main/packages/php/core),
[`capibr/cpf`](https://github.com/capibr/br/tree/main/packages/php/cpf) e
[`capibr/cnpj`](https://github.com/capibr/br/tree/main/packages/php/cnpj), que validam as chaves CPF
e CNPJ.

## Uso

Atalhos estáticos, os mesmos helpers do pacote TypeScript com o sufixo `Value`:

```php
use Capibr\Pix\Pix;

Pix::isValidValue('pix@bcb.gov.br');    // true
Pix::isValidValue('52998224725');       // true (CPF)
Pix::isValidValue('52998224724');       // false (dígito verificador errado)
Pix::stripValue('  pix@bcb.gov.br ');   // 'pix@bcb.gov.br'

Pix::validateValue('+5511987654321')->meta?->keyType;                       // 'phone'
Pix::validateValue('550e8400-e29b-41d4-a716-446655440000')->meta?->keyType; // 'evp'

$result = Pix::validateValue('529.982.247-25');
$result->valid;          // false
$result->reason?->value; // 'invalid_format'

Pix::generate();        // uma chave aleatória (EVP)
Pix::generate('email'); // como 'pix12345678@example.com'
Pix::generate('phone'); // '+55' . DDD . celular
```

Com o objeto você tem listas de permissão e de bloqueio e a versão que lança exceção:

```php
use Capibr\Core\Exceptions\ValidationException;
use Capibr\Pix\Pix;

(new Pix('pix@bcb.gov.br'))->denyList(['pix@bcb.gov.br'])->validate()->reason; // ReasonCode::Denied

try {
    (new Pix('abc'))->validateOrFail();
} catch (ValidationException $e) {
    $e->reason; // ReasonCode::InvalidFormat
}
```

## API

| PHP                            | TypeScript       | O que faz                                                                          |
| ------------------------------ | ---------------- | ---------------------------------------------------------------------------------- |
| `Pix::isValidValue($v)`        | `isValid(v)`     | `true` quando é uma chave PIX válida de algum dos cinco tipos                      |
| `Pix::validateValue($v)`       | `validate(v)`    | `ValidationResult` com `valid`, `reason`, `normalized` e `meta->keyType`           |
| `Pix::formatValue($v)`         | `format(v)`      | A chave sem os espaços em volta (não há máscara)                                   |
| `Pix::stripValue($v)`          | `strip(v)`       | A chave sem os espaços em volta                                                    |
| `Pix::generate($type = 'evp')` | `generate(type)` | Uma chave válida do tipo pedido (`cpf`, `cnpj`, `email`, `phone` ou `evp`)         |
| `new Pix($v)`                  | `new Pix(v)`     | Mesmo comportamento, com `allowList()`, `denyList()`, `validateOrFail()` e `raw()` |

## Tipos de chave

O tipo vem do formato, nesta ordem:

| `meta->keyType` | Formato aceito                                                                                     |
| --------------- | -------------------------------------------------------------------------------------------------- |
| `phone`         | Começa com `+`: formato E.164, `+` e de 3 a 15 dígitos, o primeiro diferente de zero               |
| `email`         | Tem `@`: `algo@algo.algo`, sem outro `@` nem espaço, com até 77 bytes                              |
| `evp`           | Chave aleatória: um UUID `8-4-4-4-12` em hexadecimal, maiúsculas ou minúsculas, de qualquer versão |
| `cpf`           | Exatamente 11 dígitos, sem máscara, com dígito verificador válido                                  |
| `cnpj`          | Exatamente 14 dígitos, sem máscara, com dígito verificador válido                                  |

A chave é comparada como foi digitada, depois do `trim()`: tiram-se do começo e do fim o espaço,
a tabulação, a quebra de linha (`\n` e `\r`), o NUL e a tabulação vertical. O pacote TypeScript
tira os mesmos caracteres. A chave não tem máscara, então `formatValue()` devolve o mesmo que
`stripValue()`.

Motivos de rejeição (`Capibr\Core\Contracts\ReasonCode`), na ordem em que são verificados (as
listas vêm antes do formato):

| `reason`          | Quando                                                   |
| ----------------- | -------------------------------------------------------- |
| `denied`          | O valor está na lista de bloqueio                        |
| `invalid_format`  | O formato não é de nenhum dos cinco tipos                |
| `bad_check_digit` | Tem 11 ou 14 dígitos, mas não é um CPF ou um CNPJ válido |

Algumas decisões de formato, iguais em todas as linguagens:

- CPF e CNPJ entram só com dígitos, como o DICT guarda: `'529.982.247-25'` é `invalid_format`. Um
  CPF ou CNPJ com todos os dígitos iguais é `bad_check_digit`.
- O CNPJ alfanumérico ainda não é aceito como chave: só 14 dígitos contam como CNPJ.
- O telefone segue o E.164 em geral, sem exigir o `+55`.
- A chave e-mail, depois de aparadas as pontas (o que o `trim()` do PHP tira), tem de 5 a 77 bytes
  em UTF-8 (`'é'` conta como 2) e a forma `local@domínio`: a parte local tem ao menos um caractere,
  há um único `@`, e o domínio tem ao menos um ponto com algum caractere antes e depois dele.
  Nenhuma parte pode ter outro `@` nem espaço em branco ASCII (espaço, tabulação, quebra de linha,
  tabulação vertical, avanço de página, retorno de carro); qualquer outro caractere passa, inclusive
  letras acentuadas, aspas, pontos seguidos e o espaço sem quebra (U+00A0): `'ã@b.c'`, `'a..b@c.d'`
  e `'a@.b.c'` são aceitos, `'a@b.'` e `'a@b@c.d'` não. A caixa das letras fica como veio, e nenhum
  DNS é consultado: é um formato prático, não a RFC 5322.

`Pix::generate($type = 'evp')` gera chaves para dados de teste, que passam na validação mas não
estão cadastradas no DICT: CPF e CNPJ sem máscara, e-mail no domínio reservado `example.com`,
telefone celular brasileiro (`+55`, um DDD que existe e 9 dígitos começando por 9) e UUID versão
4 em minúsculas. Um tipo desconhecido lança `InvalidArgumentException`.

## Licença

[MIT](https://github.com/capibr/br/blob/main/packages/php/pix/LICENSE)
