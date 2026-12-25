<p align="center">
  <a href="https://capibr.github.io/bibliotecas/cep"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="96" alt="Capi, a capivara da Capibr"></a>
</p>

<h1 align="center">capibr/cep</h1>

<p align="center">
  <strong>Validação, formatação e geração de CEP para PHP.</strong><br>
  Offline, sem dependências de terceiros e com a mesma API em TypeScript, Python e Java.
</p>

<p align="center">
  <a href="https://packagist.org/packages/capibr/cep"><img src="https://img.shields.io/packagist/v/capibr/cep?style=flat-square&color=1F9D55&label=packagist" alt="Versão no Packagist"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/capibr/br/ci.yml?branch=main&style=flat-square&label=CI" alt="CI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/badge/cobertura-100%25-1F9D55?style=flat-square" alt="Cobertura 100%"></a>
  <a href="https://www.php.net"><img src="https://img.shields.io/packagist/dependency-v/capibr/cep/php?style=flat-square&color=15402A&label=php" alt="PHP"></a>
  <a href="https://github.com/capibr/br/blob/main/packages/php/cep/LICENSE"><img src="https://img.shields.io/badge/licen%C3%A7a-MIT-0E2A1B?style=flat-square" alt="Licença MIT"></a>
</p>

<p align="center">
  <a href="https://capibr.github.io/bibliotecas/cep"><b>Documentação</b></a> ·
  <a href="https://capibr.github.io/ferramentas/#cep">Testar no navegador</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/js/cep">TypeScript</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/python/cep">Python</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/java/cep">Java</a>
</p>

<br>

Confere só o formato: um CEP é válido quando sobram exatamente 8 dígitos depois de tirar o resto. O
CEP não tem dígito verificador, e a faixa (estado, cidade, logradouro) fica com a sua aplicação,
porque os Correios podem criar faixas novas a qualquer momento.

## Instalação

```sh
composer require capibr/cep
```

PHP 8.3 ou mais recente. Sem dependências além de
[`capibr/core`](https://github.com/capibr/br/tree/main/packages/php/core).

## Uso

Atalhos estáticos, os mesmos helpers do pacote TypeScript com o sufixo `Value`:

```php
use Capibr\Cep\Cep;

Cep::isValidValue('78000-000'); // true
Cep::isValidValue('78000-00');  // false
Cep::formatValue('78000000');   // '78000-000'
Cep::stripValue('78.000-000');  // '78000000'
Cep::generate();                // um CEP válido, sem máscara
Cep::generate(true);            // um CEP válido, com máscara

$result = Cep::validateValue('78000-00');
$result->valid;          // false
$result->reason?->value; // 'wrong_length'
$result->normalized;     // '7800000'
$result->meta;           // null
```

Com o objeto você tem listas de permissão e de bloqueio e a versão que lança exceção:

```php
use Capibr\Cep\Cep;
use Capibr\Core\Exceptions\ValidationException;

(new Cep('78000-000'))->denyList(['78000000'])->validate()->reason; // ReasonCode::Denied
(new Cep('123'))->allowList(['123'])->isValid();                     // true

try {
    (new Cep('78000-00'))->validateOrFail();
} catch (ValidationException $e) {
    $e->reason; // ReasonCode::WrongLength
}
```

As listas comparam sem máscara: `'78000-000'` e `'78000000'` são o mesmo valor. A lista de
permissão vence tudo, inclusive o tamanho.

## API

| PHP                                 | TypeScript    | O que faz                                                                           |
| ----------------------------------- | ------------- | ----------------------------------------------------------------------------------- |
| `Cep::isValidValue($v)`             | `isValid(v)`  | `true` quando é um CEP válido, com ou sem máscara                                   |
| `Cep::validateValue($v)`            | `validate(v)` | `ValidationResult` com `valid`, `reason`, `normalized` e `meta`                     |
| `Cep::formatValue($v)`              | `format(v)`   | Aplica a máscara `00000-000`; o que não cabe na máscara volta só sem os separadores |
| `Cep::stripValue($v)`               | `strip(v)`    | Tira tudo o que não é dígito                                                        |
| `Cep::generate($formatted = false)` | `generate(f)` | Um CEP aleatório de 8 dígitos, para dados de teste                                  |
| `new Cep($v)`                       | `new Cep(v)`  | Mesmo comportamento, com `allowList()`, `denyList()`, `validateOrFail()` e `raw()`  |

### Motivos de rejeição

Os valores de `Capibr\Core\Contracts\ReasonCode`, na ordem em que são verificados (as listas vêm
antes do tamanho):

| `reason`       | Quando                                       |
| -------------- | -------------------------------------------- |
| `denied`       | O valor está na lista de bloqueio            |
| `wrong_length` | Não sobram 8 dígitos depois de tirar o resto |

O CEP não traz `meta`: o resultado sempre tem `meta` nulo. Só os dígitos de `0` a `9` contam;
dígitos de outros alfabetos (como `７` ou `٧`) são descartados como qualquer outro caractere.

`generate()` serve para dados de teste: os números passam na validação, mas são aleatórios e
podem não existir nos Correios.

## Licença

[MIT](https://github.com/capibr/br/blob/main/packages/php/cep/LICENSE) · Parte da
[Capibr](https://github.com/capibr), ferramentas abertas para o que só existe no Brasil.
