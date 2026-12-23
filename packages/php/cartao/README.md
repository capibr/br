<p align="center"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="72" alt="Capibr"></p>

# capibr/cartao

Validação, formatação e geração de número de cartão de pagamento para PHP. Funciona offline: confere
o tamanho (8 a 19 dígitos, como na ISO/IEC 7812) e o dígito verificador pelo algoritmo de Luhn, e
tenta identificar a bandeira pelo BIN (Visa, Mastercard, American Express, Elo e Hipercard). Não diz
se o cartão existe, está ativo ou tem limite. A mesma API existe em TypeScript
([`@capibr/cartao`](https://github.com/capibr/br/tree/main/packages/js/cartao)), em Python
([`capibr-cartao`](https://github.com/capibr/br/tree/main/packages/python/cartao)) e em Java
([`capibr-cartao`](https://github.com/capibr/br/tree/main/packages/java/cartao)).

**Documentação completa: [capibr.github.io/bibliotecas/cartao](https://capibr.github.io/bibliotecas/cartao)**

## Instalação

```sh
composer require capibr/cartao
```

PHP 8.3 ou mais recente. Sem dependências além de [`capibr/core`](../core).

## Uso

Atalhos estáticos, os mesmos helpers do pacote TypeScript com o sufixo `Value`:

```php
use Capibr\Cartao\Cartao;

Cartao::isValidValue('4111 1111 1111 1111'); // true
Cartao::isValidValue('4111 1111 1111 1112'); // false
Cartao::formatValue('4111111111111111');     // '4111 1111 1111 1111'
Cartao::formatValue('378282246310005');      // '3782 822463 10005' (Amex)
Cartao::stripValue('4111-1111-1111-1111');   // '4111111111111111'
Cartao::generate();                          // um número Visa de teste, sem espaços
Cartao::generate('elo');                     // um número Elo de teste
Cartao::generate('amex', true);              // um número Amex de teste, agrupado

$result = Cartao::validateValue('4111111111111112');
$result->valid;          // false
$result->reason?->value; // 'bad_check_digit'

Cartao::validateValue('6362970000457013')->meta?->brand; // 'elo'
```

Com o objeto você tem listas de permissão e de bloqueio e a versão que lança exceção:

```php
use Capibr\Cartao\Cartao;
use Capibr\Core\Exceptions\ValidationException;

(new Cartao('4111111111111111'))->denyList(['4111 1111 1111 1111'])->validate()->reason; // ReasonCode::Denied

try {
    (new Cartao('0000 0000 0000 0000'))->validateOrFail();
} catch (ValidationException $e) {
    $e->reason; // ReasonCode::KnownInvalid
}
```

As listas comparam só os dígitos. A lista de permissão vence tudo, inclusive o dígito
verificador, e um valor aceito por ela não traz `meta`.

## Bandeira

`meta->brand` vem do começo do número (o BIN), testado nesta ordem: Elo e Hipercard antes,
porque alguns dos seus BINs começam com 4, 5 ou 6 e seriam lidos como Visa ou Mastercard.

| `meta->brand` | BINs                                                                                                        |
| ------------- | ----------------------------------------------------------------------------------------------------------- |
| `elo`         | BINs e faixas da Elo, como `401178`, `504175`, `506699` a `506778`, `509xxx`, `636368`, `6500xx` a `6550xx` |
| `hipercard`   | `384100`, `384140`, `384160`, `606282`, `637095`, `637568`, `637599`, `637609`, `637612`                    |
| `amex`        | Começa com `34` ou `37`                                                                                     |
| `visa`        | Começa com `4`                                                                                              |
| `mastercard`  | De `51` a `55` e de `2221` a `2720`                                                                         |
| `null`        | Nenhuma das anteriores (Diners, Discover, JCB e outras)                                                     |

A bandeira é uma estimativa: as faixas mudam quando os emissores mudam, então não use
`meta->brand` para autorizar um pagamento.

## Formato

`formatValue()` agrupa os dígitos como no cartão impresso: `4-6-5` para American Express (15
dígitos, `34` ou `37`), `4-6-4` para Diners Club (14 dígitos, `30`, `36` ou `38`) e grupos de
quatro para os demais de 12 a 19 dígitos. Com menos de 12 ou mais de 19 dígitos, devolve só os
dígitos.

Motivos de rejeição (`Capibr\Core\Contracts\ReasonCode`), na ordem em que são verificados (as
listas vêm antes do cálculo):

| `reason`          | Quando                                                           |
| ----------------- | ---------------------------------------------------------------- |
| `denied`          | O valor está na lista de bloqueio                                |
| `wrong_length`    | Sobram menos de 8 ou mais de 19 dígitos depois de tirar o resto  |
| `known_invalid`   | Todos os dígitos são iguais (`0000 0000 0000 0000`, por exemplo) |
| `bad_check_digit` | O número não passa no algoritmo de Luhn                          |

`Cartao::generate($brand = 'visa', $formatted = false)` gera números de teste da bandeira pedida
(`visa`, `mastercard`, `amex`, `elo` ou `hipercard`), que passam no Luhn e são reconhecidos como
dessa bandeira, mas não são cartões reais. Uma bandeira desconhecida lança
`InvalidArgumentException`.

## API

| PHP                                             | TypeScript                   | O que faz                                                                            |
| ----------------------------------------------- | ---------------------------- | ------------------------------------------------------------------------------------ |
| `Cartao::isValidValue($v)`                      | `isValid(v)`                 | `true` quando tem de 8 a 19 dígitos e passa no Luhn, com ou sem separadores          |
| `Cartao::validateValue($v)`                     | `validate(v)`                | `ValidationResult` com `valid`, `reason`, `normalized` e `meta`                      |
| `Cartao::formatValue($v)`                       | `format(v)`                  | Agrupa os dígitos como no cartão; o que não tem de 12 a 19 dígitos volta sem espaços |
| `Cartao::stripValue($v)`                        | `strip(v)`                   | Tira tudo o que não é dígito                                                         |
| `Cartao::generate($brand = 'visa', $f = false)` | `generate(brand, formatted)` | Um número de teste da bandeira pedida                                                |
| `new Cartao($v)`                                | `new Cartao(v)`              | Mesmo comportamento, com `allowList()`, `denyList()`, `validateOrFail()` e `raw()`   |

## Licença

[MIT](LICENSE)
