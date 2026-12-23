# Capibr br

Ferramentas abertas para resolver coisas do Brasil, com a mesma API em várias linguagens.
Este repositório reúne os pacotes de documentos brasileiros da organização
[Capibr](https://github.com/capibr), em TypeScript e PHP.

Tudo funciona offline, sem dependências de produção além da própria base (`core`), e cada
linguagem dá a mesma resposta para a mesma entrada: os casos de teste compartilhados ficam em
[`spec/`](spec/).

## Pacotes

| Pacote | JavaScript / TypeScript                       | PHP                                       | O que faz                                                         |
| ------ | --------------------------------------------- | ----------------------------------------- | ----------------------------------------------------------------- |
| core   | [`@capibr/core`](packages/js/core) (Node 22+) | [`capibr/core`](packages/php/core) (8.3+) | Base comum: códigos de motivo, resultado, classe base, aleatórios |
| cpf    | [`@capibr/cpf`](packages/js/cpf) (Node 22+)   | [`capibr/cpf`](packages/php/cpf) (8.3+)   | Valida, formata e gera CPF                                        |

## Instalação

```sh
# JavaScript / TypeScript
npm install @capibr/cpf

# PHP
composer require capibr/cpf
```

O pacote `core` vem junto como dependência; instale-o sozinho só para escrever um validador
novo.

## Exemplo rápido

```ts
import { isValid, format } from '@capibr/cpf';

isValid('529.982.247-25'); // true
format('52998224725'); // '529.982.247-25'
```

```php
use Capibr\Cpf\Cpf;

Cpf::isValidValue('529.982.247-25'); // true
Cpf::formatValue('52998224725');     // '529.982.247-25'
```

Cada validação devolve um resultado com `valid`, `reason` (um código estável como
`bad_check_digit`), `normalized` e `meta`. Os códigos de motivo e a ordem em que são
verificados estão em [`spec/schema/reasons.json`](spec/schema/reasons.json).

## Casos de teste compartilhados (`spec/`)

[`spec/cpf.json`](spec/cpf.json) lista entradas, se cada uma é válida e, para as inválidas, o
motivo. Os testes de paridade das duas linguagens leem esse mesmo arquivo; um caso novo entra
ali, nunca nos testes de uma linguagem só. O formato segue
[`spec/schema/document.schema.json`](spec/schema/document.schema.json).

## Regras do repositório

- **Mesmo comportamento nas duas linguagens.** Uma mudança em `packages/js/<pacote>` vai para
  `packages/php/<pacote>` no mesmo pull request, com os casos em `spec/`.
- **Cobertura de 100%** (linhas, branches, funções e statements) em todos os pacotes.
- **Testes de mutação**: Stryker com limite mínimo de 90 no JavaScript e Infection com MSI
  100 no PHP.
- **Tipos e estilo**: TypeScript `strict` com ESLint; PHPStan nível 9 (bleeding edge) e
  php-cs-fixer (PSR-12); Prettier em todo o repositório (4 espaços, aspas simples, 100
  colunas).
- **Commits e títulos de PR** em Conventional Commits, com escopo `core`, `cpf`, `js`, `php`,
  `ci`, `deps`, `docs` ou `spec`.

Os detalhes, com os comandos de cada verificação, estão em [`AGENTS.md`](AGENTS.md).
Vulnerabilidades: veja [`SECURITY.md`](SECURITY.md).

## Licença

[MIT](LICENSE)
