<p align="center"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="72" alt="Capibr"></p>

# @capibr/certidao

Validação e geração da matrícula das certidões do registro civil (nascimento, casamento e óbito)
para TypeScript e JavaScript. A matrícula é o número nacional de 32 dígitos que o CNJ adotou no
Provimento 63/2017 (hoje consolidado no Provimento 149/2023). Funciona offline: confere o tamanho e
os dois dígitos verificadores, e informa o tipo de certidão pelo dígito do tipo de livro. Não
consulta a CRC Nacional, então não diz se o registro existe. A mesma API existe em PHP
([`capibr/certidao`](https://github.com/capibr/br/tree/main/packages/php/certidao)), em Python
([`capibr-certidao`](https://github.com/capibr/br/tree/main/packages/python/certidao)) e em Java
([`capibr-certidao`](https://github.com/capibr/br/tree/main/packages/java/certidao)).

**Documentação completa: [capibr.github.io/bibliotecas/certidao](https://capibr.github.io/bibliotecas/certidao)**

## Instalação

```sh
npm install @capibr/certidao
```

Node.js 22 ou mais recente. Pacote ESM com tipos incluídos; em CommonJS,
`require('@capibr/certidao')` funciona a partir do Node.js 22.12. Sem dependências além de
[`@capibr/core`](https://github.com/capibr/br/tree/main/packages/js/core).

## Uso

```ts
import { format, generate, isValid, strip, validate } from '@capibr/certidao';

isValid('001883 01 55 1987 1 00018 050 0000566 65'); // true
isValid('00188301551987100018050000056600'); // false
strip('001883 01 55 1987 1 00018 050 0000566 65'); // '00188301551987100018050000056665'
format('001883 01 55 1987 1 00018 050 0000566 65'); // '00188301551987100018050000056665'
generate(); // uma matrícula válida, para dados de teste

validate('00188301551987100018050000056600');
// { valid: false, reason: 'bad_check_digit', normalized: '00188301551987100018050000056600', meta: null }

validate('00188301551987100018050000056665').meta?.type; // 'birth'
```

Com a classe você tem listas de permissão e de bloqueio e a versão que lança exceção:

```ts
import { Certidao, ValidationException } from '@capibr/certidao';

new Certidao('00188301551987100018050000056665')
    .denyList(['001883 01 55 1987 1 00018 050 0000566 65'])
    .validate().reason; // 'denied'

try {
    new Certidao('123').validateOrFail();
} catch (e) {
    if (e instanceof ValidationException) {
        e.reason; // 'wrong_length'
    }
}
```

As listas comparam só os dígitos. A lista de permissão vence tudo, inclusive o dígito
verificador, e um valor aceito por ela não traz `meta`.

## API

| Função ou método      | Devolve            | O que faz                                                                          |
| --------------------- | ------------------ | ---------------------------------------------------------------------------------- |
| `isValid(value)`      | `boolean`          | `true` quando é uma matrícula válida, com ou sem separadores                       |
| `validate(value)`     | `ValidationResult` | `{ valid, reason, normalized, meta }`, com o tipo de certidão em `meta.type`       |
| `format(value)`       | `string`           | Só os dígitos (a matrícula não tem máscara)                                        |
| `strip(value)`        | `string`           | Tira tudo o que não é dígito                                                       |
| `generate()`          | `string`           | Uma matrícula válida e aleatória, para dados de teste                              |
| `new Certidao(value)` | `Certidao`         | Mesmo comportamento, com `allowList()`, `denyList()`, `validateOrFail()` e `raw()` |

## A matrícula

São 32 dígitos, nesta ordem:

| Posições | Campo                                          |
| -------- | ---------------------------------------------- |
| 1 a 6    | Código Nacional da Serventia (CNS) do cartório |
| 7 e 8    | Código do acervo (`01` para o acervo próprio)  |
| 9 e 10   | Tipo de serviço (`55` para o registro civil)   |
| 11 a 14  | Ano do registro                                |
| 15       | Tipo de livro                                  |
| 16 a 20  | Número do livro                                |
| 21 a 23  | Número da folha                                |
| 24 a 30  | Número do termo                                |
| 31 e 32  | Dígitos verificadores                          |

Cada dígito verificador é a soma dos dígitos anteriores com pesos decrescentes (de 31 a 2 para o
primeiro, de 32 a 2 para o segundo), multiplicada por 10, módulo 11; um resto 10 vira 1. A
certidão impressa costuma separar os campos com espaços, mas o pacote não aplica máscara:
`format()` devolve só os dígitos, igual a `strip()`.

`meta.type` traz o tipo de certidão pelo dígito do tipo de livro:

| Dígito | Livro              | `meta.type`  |
| ------ | ------------------ | ------------ |
| 1      | A                  | `birth`      |
| 2      | B                  | `marriage`   |
| 3      | B Auxiliar         | `marriage`   |
| 4      | C                  | `death`      |
| 5      | C Auxiliar         | `stillbirth` |
| 7      | E                  | `other`      |
| outro  | (não identificado) | `null`       |

Motivos de rejeição, na ordem em que são verificados (as listas vêm antes do cálculo):

| `reason`          | Quando                                          |
| ----------------- | ----------------------------------------------- |
| `invalid_format`  | A entrada não é string (`null`, número, objeto) |
| `denied`          | O valor está na lista de bloqueio               |
| `wrong_length`    | Não sobram 32 dígitos depois de tirar o resto   |
| `bad_check_digit` | Os dígitos verificadores não batem              |

Não existe sequência reservada: `00000000000000000000000000000000` passa, porque os dígitos
verificadores de uma base de zeros são zero.

`generate()` serve para dados de teste: um código de cartório aleatório, acervo `01`, serviço `55`,
um ano de 1976 até o ano corrente (pelo relógio, em UTC), um dos tipos de livro da tabela, livro,
folha e termo aleatórios e os dois dígitos verificadores. A matrícula passa na validação, mas não
aponta para um registro real.

## Licença

[MIT](https://github.com/capibr/br/blob/main/packages/js/certidao/LICENSE)
