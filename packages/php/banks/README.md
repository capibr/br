<p align="center">
  <a href="https://capibr.github.io/bibliotecas/banks"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="96" alt="Capi, a capivara da Capibr"></a>
</p>

<h1 align="center">capibr/banks</h1>

<p align="center">
  <strong>Os participantes do STR, com busca pelo código COMPE e pelo ISPB, para PHP.</strong><br>
  Offline, sem dependências de terceiros e com a mesma API em TypeScript, Python e Java.
</p>

<p align="center">
  <a href="https://packagist.org/packages/capibr/banks"><img src="https://img.shields.io/packagist/v/capibr/banks?style=flat-square&color=1F9D55&label=packagist" alt="Versão no Packagist"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/capibr/br/ci.yml?branch=main&style=flat-square&label=CI" alt="CI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/badge/cobertura-100%25-1F9D55?style=flat-square" alt="Cobertura 100%"></a>
  <a href="https://www.php.net"><img src="https://img.shields.io/packagist/dependency-v/capibr/banks/php?style=flat-square&color=15402A&label=php" alt="PHP"></a>
  <a href="https://github.com/capibr/br/blob/main/packages/php/banks/LICENSE"><img src="https://img.shields.io/badge/licen%C3%A7a-MIT-0E2A1B?style=flat-square" alt="Licença MIT"></a>
</p>

<p align="center">
  <a href="https://capibr.github.io/bibliotecas/banks"><b>Documentação</b></a> ·
  <a href="https://capibr.github.io/ferramentas/#banks">Testar no navegador</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/js/banks">TypeScript</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/python/banks">Python</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/java/banks">Java</a>
</p>

<br>

A lista é a dos bancos e demais instituições participantes do STR (Sistema de Transferência de
Reservas), publicada pelo Banco Central, e a busca é pelo código de três dígitos (o código COMPE dos
boletos e das transferências) ou pelo ISPB. A lista vem embutida no pacote.

## Instalação

```sh
composer require capibr/banks
```

PHP 8.3 ou mais recente. Sem dependências.

## Uso

```php
use Capibr\Banks\Banks;

$bank = Banks::findByCode('001');
$bank?->ispb;       // '00000000'
$bank?->shortName;  // 'BCO DO BRASIL S.A.'
$bank?->fullName;   // 'Banco do Brasil S.A.'
$bank?->compe;      // true
$bank?->mainAccess; // 'RSFN'
$bank?->startDate;  // '2002-04-22'

Banks::findByCode(341)?->shortName; // 'ITAÚ UNIBANCO S.A.'
Banks::findByCode(' 1 ')?->ispb;    // '00000000', espaços saem e zeros completam à esquerda
Banks::findByCode('999');           // null, nenhum participante tem esse código

Banks::findByIspb('60701190')?->code;   // '341'
Banks::findByIspb(208)?->shortName;     // 'BRB - BCO DE BRASILIA S.A.'
Banks::findByIspb('00038121')?->code;   // null, o Selic não tem código de três dígitos

count(Banks::all()); // 473
```

## API

| Método                     | Devolve      | O que faz                                                 |
| -------------------------- | ------------ | --------------------------------------------------------- |
| `Banks::findByCode($code)` | `?Bank`      | O participante com o código de três dígitos, ou `null`    |
| `Banks::findByIspb($ispb)` | `?Bank`      | O participante com o ISPB, ou `null`                      |
| `Banks::all()`             | `list<Bank>` | Os 473 participantes da lista, em ordem crescente de ISPB |

`$code` pode ser inteiro (`1`) ou texto de 1 a 3 dígitos ASCII; `$ispb`, inteiro ou texto de 1 a
8 dígitos ASCII. Nos dois, os espaços em branco ASCII (espaço, tabulação, quebra de linha,
retorno de carro, avanço de página e tabulação vertical) saem de qualquer posição e o valor é
completado com zeros à esquerda (`1` é `'001'`, `208` é `'00000208'`). Qualquer outro caractere
(ponto, hífen, sinal, espaço sem quebra, dígitos de largura total) faz a busca devolver `null`.

`Bank` é imutável (`readonly`) e `toArray()` dá as chaves do TypeScript:

- `ispb`: o ISPB de 8 dígitos, o identificador do participante no Sistema de Pagamentos
  Brasileiro.
- `shortName` e `fullName`: o nome reduzido e o nome extenso, como a lista os traz (caixa,
  acentos e espaços repetidos incluídos).
- `code`: o código de três dígitos (`Número_Código`), ou `null` para os 10 participantes que não
  têm um: os sistemas do Banco Central (Selic e Bacen) e as câmaras e infraestruturas de mercado
  (CIP, CERC, CSD BR e as câmaras da B3), que a lista marca com `n/a` ou `0`. Esses só são
  achados por `findByIspb()`; `findByCode('0')` e `findByCode('000')` dão `null`.
- `compe`: `true` quando o participante está na Compe (`Participa_da_Compe` é `Sim`).
- `mainAccess`: o acesso principal ao STR, `'RSFN'` ou `'Internet'`.
- `startDate`: o início da operação, como `Y-m-d`.

## Fonte

Banco Central do Brasil, Lista de Participantes do STR (`ParticipantesSTR.csv`), em
[dadosabertos.bcb.gov.br/dataset/lista-de-participantes-do-str](https://dadosabertos.bcb.gov.br/dataset/lista-de-participantes-do-str).
A lista não traz número de versão nem ato; a data de referência é 24/12/2026, o dia em que o
arquivo foi baixado (a entrada mais recente começou a operar em 14/12/2026). São 473
participantes, 463 com código de três dígitos.

O Banco Central atualiza a lista quando entra ou sai um participante. Para atualizar, troque
`scripts/data/banks/ParticipantesSTR.csv` na raiz do repositório, rode
`node scripts/data/banks.mjs --date=AAAA-MM-DD`, que gera a tabela das quatro linguagens, e depois
`mvn spotless:apply -pl banks` em `packages/java`.

## Licença

[MIT](https://github.com/capibr/br/blob/main/packages/php/banks/LICENSE) · Parte da
[Capibr](https://github.com/capibr), ferramentas abertas para o que só existe no Brasil.
