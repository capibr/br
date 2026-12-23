<p align="center"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="96" alt="Capibr"></p>

<h1 align="center">Capibr br</h1>

<p align="center">
  Validação, formatação e geração de documentos brasileiros, com a mesma API em TypeScript e PHP.
</p>

<p align="center">
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://github.com/capibr/br/actions/workflows/ci.yml/badge.svg?branch=main" alt="CI"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/licen%C3%A7a-MIT-blue" alt="Licença MIT"></a>
  <a href="https://capibr.github.io"><img src="https://img.shields.io/badge/site-capibr.github.io-2f855a" alt="Site"></a>
  <a href="https://www.npmjs.com/org/capibr"><img src="https://img.shields.io/badge/npm-%40capibr-cb3837?logo=npm" alt="npm @capibr"></a>
</p>

Os pacotes de documentos da organização [Capibr](https://github.com/capibr): ferramentas
abertas para resolver coisas do Brasil. Tudo roda offline, sem dependências de produção além da
própria base (`core`), e cada linguagem dá **a mesma resposta para a mesma entrada**, conferida
por um conjunto de casos compartilhado em [`spec/`](spec/).

**Documentação completa: [capibr.github.io](https://capibr.github.io)** (cada pacote tem a
sua página: [CPF](https://capibr.github.io/bibliotecas/cpf),
[CNPJ](https://capibr.github.io/bibliotecas/cnpj),
[PIX](https://capibr.github.io/bibliotecas/pix) e
[IE](https://capibr.github.io/bibliotecas/ie)).

## Pacotes

| Pacote         | TypeScript / JavaScript                                           | PHP                                                           | Status         | O que faz                                                                |
| -------------- | ----------------------------------------------------------------- | ------------------------------------------------------------- | -------------- | ------------------------------------------------------------------------ |
| cpf            | [`@capibr/cpf`](packages/js/cpf) (Node 22+)                       | [`capibr/cpf`](packages/php/cpf) (8.3+)                       | pré-lançamento | Valida, formata e gera CPF, e informa a região fiscal                    |
| cnpj           | [`@capibr/cnpj`](packages/js/cnpj) (Node 22+)                     | [`capibr/cnpj`](packages/php/cnpj) (8.3+)                     | pré-lançamento | Valida, formata e gera CNPJ, numérico e alfanumérico (julho de 2026)     |
| pix            | [`@capibr/pix`](packages/js/pix) (Node 22+)                       | [`capibr/pix`](packages/php/pix) (8.3+)                       | pré-lançamento | Valida e gera chaves PIX (CPF, CNPJ, e-mail, telefone, aleatória)        |
| ie             | [`@capibr/ie`](packages/js/ie) (Node 22+)                         | [`capibr/ie`](packages/php/ie) (8.3+)                         | pré-lançamento | Valida e gera Inscrição Estadual dos 27 estados                          |
| cnh            | [`@capibr/cnh`](packages/js/cnh) (Node 22+)                       | [`capibr/cnh`](packages/php/cnh) (8.3+)                       | pré-lançamento | Valida e gera o número de registro da CNH                                |
| renavam        | [`@capibr/renavam`](packages/js/renavam) (Node 22+)               | [`capibr/renavam`](packages/php/renavam) (8.3+)               | pré-lançamento | Valida e gera RENAVAM                                                    |
| placa          | [`@capibr/placa`](packages/js/placa) (Node 22+)                   | [`capibr/placa`](packages/php/placa) (8.3+)                   | pré-lançamento | Valida, formata e gera placas, no padrão Mercosul e no antigo            |
| pis            | [`@capibr/pis`](packages/js/pis) (Node 22+)                       | [`capibr/pis`](packages/php/pis) (8.3+)                       | pré-lançamento | Valida, formata e gera PIS/PASEP (também NIT e NIS)                      |
| cns            | [`@capibr/cns`](packages/js/cns) (Node 22+)                       | [`capibr/cns`](packages/php/cns) (8.3+)                       | pré-lançamento | Valida, formata e gera CNS (cartão do SUS), definitivo e provisório      |
| titulo-eleitor | [`@capibr/titulo-eleitor`](packages/js/titulo-eleitor) (Node 22+) | [`capibr/titulo-eleitor`](packages/php/titulo-eleitor) (8.3+) | pré-lançamento | Valida e gera título de eleitor                                          |
| certidao       | [`@capibr/certidao`](packages/js/certidao) (Node 22+)             | [`capibr/certidao`](packages/php/certidao) (8.3+)             | pré-lançamento | Valida e gera a matrícula das certidões de nascimento, casamento e óbito |
| cartao         | [`@capibr/cartao`](packages/js/cartao) (Node 22+)                 | [`capibr/cartao`](packages/php/cartao) (8.3+)                 | pré-lançamento | Valida, formata e gera número de cartão (Luhn) e detecta a bandeira      |
| cep            | [`@capibr/cep`](packages/js/cep) (Node 22+)                       | [`capibr/cep`](packages/php/cep) (8.3+)                       | pré-lançamento | Valida, formata e gera CEP (só o formato, sem consultar faixas)          |
| core           | [`@capibr/core`](packages/js/core) (Node 22+)                     | [`capibr/core`](packages/php/core) (8.3+)                     | pré-lançamento | Base comum: códigos de motivo, resultado, classe base, aleatórios        |

Pré-lançamento quer dizer que a API ainda pode mudar antes da versão 1.0. Os próximos documentos
entram como pacotes novos, sempre nas duas linguagens.

## Início rápido

```sh
npm install @capibr/cpf        # TypeScript / JavaScript
composer require capibr/cpf    # PHP
```

**TypeScript**

```ts
import { format, generate, isValid, validate } from '@capibr/cpf';

isValid('529.982.247-25'); // true
format('52998224725'); // '529.982.247-25'
generate(true); // um CPF válido e com máscara, para testes

validate('529.982.247-24');
// { valid: false, reason: 'bad_check_digit', normalized: '52998224724', meta: null }
```

**PHP**

```php
use Capibr\Cpf\Cpf;

Cpf::isValidValue('529.982.247-25'); // true
Cpf::formatValue('52998224725');     // '529.982.247-25'
Cpf::generate(true);                 // um CPF válido e com máscara, para testes

$result = Cpf::validateValue('529.982.247-24');
$result->valid;          // false
$result->reason?->value; // 'bad_check_digit'
```

## O resultado de uma validação

`validate()` devolve o mesmo formato nas duas linguagens:

| Campo        | O que traz                                                       |
| ------------ | ---------------------------------------------------------------- |
| `valid`      | `true` ou `false`                                                |
| `reason`     | Por que é inválido, num código estável; `null` quando é válido   |
| `normalized` | A entrada sem a máscara (`52998224725`)                          |
| `meta`       | O que dá para saber pelo próprio número (veja abaixo), ou `null` |

Em `meta`, o CPF traz a região fiscal (`uf`), o CNPJ diz se é matriz (`isMatriz`) e se é
alfanumérico (`isAlphanumeric`), o PIX traz o tipo da chave (`keyType`), a placa traz o padrão
(`pattern`: `mercosul` ou `old`), o CNS e a certidão trazem o tipo (`type`) e o cartão traz a
bandeira (`brand`). Os outros campos vêm `null`.

Os códigos de `reason`, na ordem de [`spec/schema/reasons.json`](spec/schema/reasons.json):

| Código            | Quando                                                                   |
| ----------------- | ------------------------------------------------------------------------ |
| `invalid_format`  | Caracteres ou formato errados (no JavaScript, também entrada não string) |
| `wrong_length`    | Tipo de caractere certo, quantidade errada                               |
| `bad_check_digit` | Os dígitos verificadores não batem                                       |
| `unknown_uf`      | O estado (UF) indicado não existe                                        |
| `known_invalid`   | Sequência reservada que nunca é emitida (`111.111.111-11`)               |
| `denied`          | O valor está numa lista de bloqueio passada por você                     |

Quando mais de um motivo caberia, a resposta é a mesma nas duas linguagens: as listas que você
passa vêm antes de tudo (um valor na lista de permissão é sempre válido, e um na lista de
bloqueio é sempre `denied`), e depois cada documento faz as próprias verificações e devolve a
primeira que falhar. Nem todo documento usa todos os códigos. No CPF, qualquer caractere que não é dígito é
descartado antes da validação, então `invalid_format` só aparece no JavaScript, para uma entrada
que não é string (`null`, número, objeto). No CNPJ, no PIX, na placa e no CNS, `invalid_format`
também marca caracteres ou formatos que o documento não aceita.

Os códigos são feitos para o seu código tratar e para servir de chave de tradução: nunca mudam
de nome.

## Como a spec funciona

[`spec/`](spec/) é o contrato entre as linguagens. Cada documento tem um arquivo
(`spec/cpf.json`, `spec/cnpj.json`, `spec/pix.json`) com entradas e o que se espera de cada
uma: se é válida, o motivo, o valor normalizado, o valor formatado e os metadados. O formato do
arquivo é descrito por [`spec/schema/document.schema.json`](spec/schema/document.schema.json).

Os testes de paridade de cada linguagem leem o mesmo arquivo
([`parity.test.ts`](packages/js/cpf/tests/parity.test.ts) e
[`ParityTest.php`](packages/php/cpf/tests/Unit/ParityTest.php)). Um caso novo entra na spec,
nunca nos testes de uma linguagem só: assim uma linguagem não tem como divergir da outra sem o
CI acusar.

## Qualidade

- Cobertura de 100% (linhas, branches, funções e statements) em todos os pacotes.
- Testes de mutação: Stryker no TypeScript e Infection no PHP, os dois em 100% hoje.
- TypeScript `strict` com ESLint; PHPStan nível 9 e php-cs-fixer (PSR-12).
- CI em Node 22, 24 e 26 e em PHP 8.3, 8.4 e 8.5.

## Contribuindo

Contribuições são bem-vindas: correções, documentos novos, outras linguagens. Comece pelo
[CONTRIBUTING.md](CONTRIBUTING.md), que traz o ambiente, os comandos e o passo a passo para um
documento novo. Quem trabalha com um agente de IA encontra as regras do repositório no
[AGENTS.md](AGENTS.md). Participar implica seguir o [Código de Conduta](CODE_OF_CONDUCT.md).

Encontrou uma falha de segurança? Não abra issue pública: veja o [SECURITY.md](SECURITY.md).

Se o projeto te ajuda, considere [apoiar o mantenedor](https://github.com/sponsors/felipesauer).

## Licença

[MIT](LICENSE)
