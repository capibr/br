<p align="center">
  <a href="https://capibr.github.io/bibliotecas/rg"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="96" alt="Capi, a capivara da Capibr"></a>
</p>

<h1 align="center">@capibr/rg</h1>

<p align="center">
  <strong>Validação, formatação e geração de RG e da Carteira de Identidade Nacional (CIN) para TypeScript e JavaScript.</strong><br>
  Offline, sem dependências de terceiros e com a mesma API em PHP, Python e Java.
</p>

<p align="center">
  <a href="https://www.npmjs.com/package/@capibr/rg"><img src="https://img.shields.io/npm/v/@capibr/rg?style=flat-square&color=1F9D55&label=npm" alt="Versão no npm"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/capibr/br/ci.yml?branch=main&style=flat-square&label=CI" alt="CI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/badge/cobertura-100%25-1F9D55?style=flat-square" alt="Cobertura 100%"></a>
  <a href="https://nodejs.org"><img src="https://img.shields.io/node/v/@capibr/rg?style=flat-square&color=15402A" alt="Node.js"></a>
  <a href="https://github.com/capibr/br/blob/main/packages/js/rg/LICENSE"><img src="https://img.shields.io/badge/licen%C3%A7a-MIT-0E2A1B?style=flat-square" alt="Licença MIT"></a>
</p>

<p align="center">
  <a href="https://capibr.github.io/bibliotecas/rg"><b>Documentação</b></a> ·
  <a href="https://capibr.github.io/ferramentas/#rg">Testar no navegador</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/php/rg">PHP</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/python/rg">Python</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/java/rg">Java</a>
</p>

<br>

## Instalação

```sh
npm install @capibr/rg
```

Node.js 22 ou mais recente. Pacote ESM com tipos incluídos; em CommonJS, `require('@capibr/rg')`
funciona a partir do Node.js 22.12. Depende de
[`@capibr/core`](https://github.com/capibr/br/tree/main/packages/js/core) e de
[`@capibr/cpf`](https://github.com/capibr/br/tree/main/packages/js/cpf), usado para a CIN.

## Uso

```ts
import { format, generate, info, isValid, strip, validate } from '@capibr/rg';

isValid('12.345.678-9'); // true (formato)
isValid('12.345.678-X', { uf: 'SP' }); // true
isValid('12.345.678-9', { uf: 'XX' }); // false, unknown_uf
isValid('1234'); // false, wrong_length

info('12.345.678-9', { uf: 'sp' }); // { type: 'rg', uf: 'SP', checked: false }

isValid('529.982.247-25', { cin: true }); // true (CPF válido)
isValid('529.982.247-24', { cin: true }); // false, bad_check_digit
info('52998224725', { cin: true }); // { type: 'cin', uf: null, checked: true }
format('52998224725', { cin: true }); // '529.982.247-25'

strip('12.345.678-x'); // '12345678X'
format('12.345.678-9'); // '123456789' (RG não tem máscara nacional)

generate(); // 9 dígitos aleatórios, para dados de teste
generate({ cin: true, formatted: true }); // um CPF válido, com máscara
```

Com a classe você tem listas de permissão e de bloqueio e a versão que lança exceção:

```ts
import { Rg, ValidationException } from '@capibr/rg';

new Rg('12.345.678-x').denyList(['12345678X']).validate().reason; // 'denied'

try {
    new Rg('529.982.247-24', { cin: true }).validateOrFail();
} catch (e) {
    if (e instanceof ValidationException) {
        e.reason; // 'bad_check_digit'
    }
}
```

## API

| Função ou método            | Devolve            | O que faz                                                                            |
| --------------------------- | ------------------ | ------------------------------------------------------------------------------------ |
| `isValid(value, options?)`  | `boolean`          | `true` quando o RG tem formato válido (ou a CIN é um CPF válido)                     |
| `validate(value, options?)` | `ValidationResult` | `{ valid, reason, normalized, meta }`; `meta` traz `uf` e `type` (`'rg'` ou `'cin'`) |
| `info(value, options?)`     | `RgInfo \| null`   | `{ type, uf, checked }` de um número válido                                          |
| `format(value, options?)`   | `string`           | CIN com a máscara do CPF; RG sem separadores                                         |
| `strip(value, options?)`    | `string`           | Tira os separadores (na CIN, tudo o que não é dígito)                                |
| `generate(options?)`        | `string`           | 9 dígitos aleatórios, ou um CPF com `{ cin: true }` (com máscara em `formatted`)     |
| `new Rg(value, options?)`   | `Rg`               | Mesmo comportamento, com `allowList()`, `denyList()`, `validateOrFail()` e `info()`  |

`options` é `{ uf?: string | null; cin?: boolean }`. No RG, espaços, pontos, hífens e barras
são tirados e as letras viram maiúsculas; qualquer outro caractere fica e torna o número
`invalid_format`. Letras de UF antes do número (`MG-12.345.678`) não são aceitas: passe a UF em
`uf`.

A UF segue a regra de todos os pacotes Capibr (`normalizeUf()` do `@capibr/core`): das pontas saem
só espaço, tabulação, quebra de linha, retorno de carro, NUL e tabulação vertical (o que o `trim()`
do PHP tira), só as letras ASCII mudam de caixa e o resultado precisa ser uma das 27 UFs. Assim
`' sp '` vale `'SP'`, mas `'S P'`, uma sigla com espaço sem quebra (U+00A0) e `'ＳＰ'` (letras de
largura total) não valem.

### Motivos de rejeição

Na ordem em que são verificados (as listas vêm antes):

| `reason`          | Quando                                                         |
| ----------------- | -------------------------------------------------------------- |
| `invalid_format`  | A entrada não é string (`null`, número, objeto)                |
| `denied`          | O valor está na lista de bloqueio                              |
| `invalid_format`  | RG com caractere que não é dígito, ou `X` fora do fim          |
| `wrong_length`    | RG com menos de 5 ou mais de 14 caracteres; CIN sem 11 dígitos |
| `known_invalid`   | CIN com os 11 dígitos iguais                                   |
| `bad_check_digit` | CIN com os dígitos verificadores do CPF errados                |
| `unknown_uf`      | `uf` não é sigla de estado                                     |

Os números gerados servem para testes: um RG gerado é só formato (nenhum dígito verificador
de estado é calculado), e uma CIN gerada pode coincidir com o CPF de uma pessoa real.

## O que é conferido, e o que não é

Leia esta parte antes de usar o pacote.

- **RG: só o formato.** Cada estado numera as próprias carteiras (a Lei nº 7.116/1983, art. 3º,
  alínea d, manda a carteira trazer o registro geral no órgão emitente, sem fixar formato nem
  dígito verificador), e nenhum
  estado publica uma regra de dígito verificador que pudéssemos confirmar numa fonte oficial.
  A regra de São Paulo (módulo 11 com `X`) circula em geradores e validadores na internet, mas
  não encontramos documento oficial que a descreva; RJ, MG e os demais estados também não.
  Por isso um RG é aceito quando, sem separadores, tem de 5 a 14 caracteres, todos dígitos,
  com um `X` opcional no fim. Esse intervalo é uma escolha do pacote para barrar o que
  claramente não é RG, não uma regra oficial. Um RG aceito pode não existir, e `checked` vem
  `false`.
- **CIN: o dígito verificador do CPF.** O número da Carteira de Identidade Nacional é o CPF
  (Decreto nº 10.977/2022, art. 3º; Lei nº 7.116/1983, art. 3º, § 1º, na redação da Lei
  nº 14.534/2023). Com `cin: true` o número é validado pelo
  [`@capibr/cpf`](https://github.com/capibr/br/tree/main/packages/js/cpf), com os dois dígitos
  verificadores, e `checked` vem `true`.
- **Estado.** A UF emissora é opcional. Quando vem, é devolvida em `meta.uf`; uma sigla que não
  é de estado torna o número `unknown_uf`. A UF não muda a regra, já que nenhuma foi confirmada.

## Fontes

- [Lei nº 7.116, de 29 de agosto de 1983](https://www.planalto.gov.br/ccivil_03/leis/1980-1988/l7116.htm):
  art. 3º, alínea d (a carteira traz o registro geral no órgão emitente, sem formato fixado em
  lei), alínea h e § 1º, na redação da Lei nº 14.534/2023 (o número de inscrição no CPF é o
  registro geral dos documentos novos).
- [Decreto nº 10.977, de 23 de fevereiro de 2022](https://planalto.gov.br/ccivil_03/_Ato2019-2022/2022/Decreto/D10977.htm):
  art. 3º (o número de inscrição no CPF é o registro geral nacional da Carteira de Identidade),
  art. 11, IV, e art. 25 (as carteiras antigas valem por dez anos da entrada em vigor do
  decreto).
- A validação do CPF segue o
  [`@capibr/cpf`](https://github.com/capibr/br/tree/main/packages/js/cpf), que cita as próprias
  fontes.

## Licença

[MIT](https://github.com/capibr/br/blob/main/packages/js/rg/LICENSE) · Parte da
[Capibr](https://github.com/capibr), ferramentas abertas para o que só existe no Brasil.
