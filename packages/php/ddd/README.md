<p align="center">
  <a href="https://capibr.github.io/bibliotecas/ddd"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="96" alt="Capi, a capivara da Capibr"></a>
</p>

<h1 align="center">capibr/ddd</h1>

<p align="center">
  <strong>Os códigos DDD da Anatel, com a UF e as principais cidades de cada um, para PHP.</strong><br>
  Offline, sem dependências de terceiros e com a mesma API em TypeScript, Python e Java.
</p>

<p align="center">
  <a href="https://packagist.org/packages/capibr/ddd"><img src="https://img.shields.io/packagist/v/capibr/ddd?style=flat-square&color=1F9D55&label=packagist" alt="Versão no Packagist"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/capibr/br/ci.yml?branch=main&style=flat-square&label=CI" alt="CI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/badge/cobertura-100%25-1F9D55?style=flat-square" alt="Cobertura 100%"></a>
  <a href="https://www.php.net"><img src="https://img.shields.io/packagist/dependency-v/capibr/ddd/php?style=flat-square&color=15402A&label=php" alt="PHP"></a>
  <a href="https://github.com/capibr/br/blob/main/packages/php/ddd/LICENSE"><img src="https://img.shields.io/badge/licen%C3%A7a-MIT-0E2A1B?style=flat-square" alt="Licença MIT"></a>
</p>

<p align="center">
  <a href="https://capibr.github.io/bibliotecas/ddd"><b>Documentação</b></a> ·
  <a href="https://capibr.github.io/ferramentas/#ddd">Testar no navegador</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/js/ddd">TypeScript</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/python/ddd">Python</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/java/ddd">Java</a>
</p>

<br>

A tabela segue o plano de numeração da Anatel: os 67 códigos em vigor (os Códigos Nacionais) e, para
cada um, a UF, as UFs que ele alcança e as principais cidades atendidas. A tabela vem embutida no
pacote.

## Instalação

```sh
composer require capibr/ddd
```

PHP 8.3 ou mais recente. Sem dependências além de
[`capibr/core`](https://github.com/capibr/br/tree/main/packages/php/core).

## Uso

```php
use Capibr\Ddd\Ddd;

Ddd::isValid('11');   // true
Ddd::isValid('(61)'); // true
Ddd::isValid('011');  // true, o 0 do prefixo nacional é aceito
Ddd::isValid(52);     // false, 52 não é um código em vigor

$info = Ddd::info('61');
$info?->uf;     // 'DF'
$info?->ufs;    // ['DF', 'GO']
$info?->cities; // ['Brasília', 'Luziânia', 'Valparaíso de Goiás']

Ddd::byUf('SP'); // ['11', '12', '13', '14', '15', '16', '17', '18', '19']
Ddd::byUf('go'); // ['61', '62', '64'], o 61 também atende municípios de Goiás
count(Ddd::all()); // 67
```

## API

| Método               | Devolve         | O que faz                                                                           |
| -------------------- | --------------- | ----------------------------------------------------------------------------------- |
| `Ddd::isValid($ddd)` | `bool`          | `true` quando é um Código Nacional em vigor                                         |
| `Ddd::info($ddd)`    | `?DddInfo`      | `DddInfo` com `ddd`, `uf`, `ufs` e `cities`, ou `null`                              |
| `Ddd::byUf($uf)`     | `list<string>`  | Os códigos usados no estado, em ordem crescente; `[]` para um estado que não existe |
| `Ddd::all()`         | `list<DddInfo>` | Os 67 códigos em vigor, em ordem crescente                                          |

`$ddd` pode ser inteiro (`11`) ou texto com dois dígitos, com espaços e parênteses em volta e
um `0` de prefixo nacional na frente (`' (011) '`). `$uf` é a sigla do estado, pela regra de
UF abaixo; uma sigla que não é UF dá `[]`.

A UF segue a regra de todos os pacotes Capibr (`Uf::normalize()` do `capibr/core`): das pontas saem
só espaço, tabulação, quebra de linha, retorno de carro, NUL e tabulação vertical (o que o `trim()`
do PHP tira), só as letras ASCII mudam de caixa e o resultado precisa ser uma das 27 UFs. Assim
`' sp '` vale `'SP'`, mas `'S P'`, uma sigla com espaço sem quebra (U+00A0) e `'ＳＰ'` (letras de
largura total) não valem.

Em `DddInfo`:

- `uf` é o estado ao qual o código pertence.
- `ufs` lista todos os estados com algum município no código, pela tabela da Anatel. Quase
  sempre é só `uf`; o `61` atende o Distrito Federal e 12 municípios de Goiás do entorno de
  Brasília (Águas Lindas de Goiás, Luziânia, Valparaíso de Goiás e outros).
- `cities` traz municípios do código lidos nas tabelas da Anatel, a capital primeiro quando o
  código a atende, depois sedes regionais. Não é a lista completa de municípios.

## Fontes

- Anatel, [Resolução nº 749, de 15 de março de 2022](https://informacoes.anatel.gov.br/legislacao/resolucoes/2022/1641-resolucao-749)
  (Regulamento de Numeração): arts. 10, III, e 15 (o Código Nacional tem dois dígitos, de 1 a 9
  cada) e a tabela do Plano Geral de Códigos Nacionais (PGCN), de município, UF e código,
  que a página da resolução ainda publica (o anexo foi revogado pela Resolução nº 755 e o
  PGCN passou a sair por despacho da Anatel). É dela que vêm os códigos, os estados e os
  municípios.
- Anatel, [Resolução nº 755, de 11 de outubro de 2022](https://informacoes.anatel.gov.br/legislacao/resolucoes/2022/1745-resolucao-755),
  Anexo II (Áreas Locais por região metropolitana, com o Código Nacional de cada município) e
  art. 8º do Anexo I (cada Área de Numeração tem um Código Nacional e não passa do limite do
  estado, salvo exceções).
- Agência Gov, [implementação das novas áreas locais da telefonia fixa](https://agenciagov.ebc.com.br/noticias/202601/implementacao-das-novas-areas-locais-da-telefonia-fixa-comeca-em-janeiro-com-reducao-de-4-118-para-67-areas)
  (janeiro de 2026): as áreas locais passam a ser as dos 67 códigos DDD, com o cronograma por
  código.

A tabela foi lida em 23/12/2026. A Anatel republica o PGCN por despacho (o vigente é o
Despacho Decisório nº 17/2025/PRRE/SPR); quando um código mudar, a tabela em
`scripts/national-codes.json` é atualizada e `scripts/generate.php` gera de novo
`src/Codes.php`.

## Licença

[MIT](https://github.com/capibr/br/blob/main/packages/php/ddd/LICENSE) · Parte da
[Capibr](https://github.com/capibr), ferramentas abertas para o que só existe no Brasil.
