<p align="center"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="72" alt="Capibr"></p>

# @capibr/chave-nfe

Validação, formatação, leitura e geração da **chave de acesso** de 44 posições dos documentos
fiscais eletrônicos para TypeScript e JavaScript: NF-e, NFC-e, CT-e, CT-e OS, MDF-e, BP-e, GTV-e,
NF3e, NFCom, NFAg, NFGas e DC-e. Funciona offline: confere o tamanho, os caracteres (com o **CNPJ
alfanumérico** do emitente), a UF, o mês, o modelo, o dígito verificador (módulo 11) e o CNPJ ou o
CPF do emitente, e devolve cada campo da chave já separado. A mesma API existe em PHP
([`capibr/chave-nfe`](https://github.com/capibr/br/tree/main/packages/php/chave-nfe)), em Python
([`capibr-chave-nfe`](https://github.com/capibr/br/tree/main/packages/python/chave-nfe)) e em Java
([`capibr-chave-nfe`](https://github.com/capibr/br/tree/main/packages/java/chave-nfe)).

**Documentação completa: [capibr.github.io/bibliotecas/chave-nfe](https://capibr.github.io/bibliotecas/chave-nfe)**

## Instalação

```sh
npm install @capibr/chave-nfe
```

Node.js 22 ou mais recente. Pacote ESM com tipos incluídos; em CommonJS,
`require('@capibr/chave-nfe')` funciona a partir do Node.js 22.12. Depende de
[`@capibr/core`](https://github.com/capibr/br/tree/main/packages/js/core),
[`@capibr/cpf`](https://github.com/capibr/br/tree/main/packages/js/cpf) e
[`@capibr/cnpj`](https://github.com/capibr/br/tree/main/packages/js/cnpj), que conferem o
emitente.

## Uso

```ts
import { format, generate, isValid, parse, strip, validate } from '@capibr/chave-nfe';

isValid('52060433009911002506550120000007800267301615'); // true
isValid('5206 0433 0099 1100 2506 5501 2000 0007 8002 6730 1615'); // true
isValid('52060433009911002506550120000007800267301616'); // false
format('52060433009911002506550120000007800267301615');
// '5206 0433 0099 1100 2506 5501 2000 0007 8002 6730 1615'
strip('5206 0433 0099 1100 2506 5501 2000 0007 8002 6730 1615');
// '52060433009911002506550120000007800267301615'
generate(); // uma chave de NF-e válida, sem máscara
generate('57', true); // uma chave de CT-e válida, em blocos de 4
generate('55', false, true); // uma chave de NF-e com CNPJ alfanumérico

validate('52060433009911002506550120000007800267301615').meta;
// { uf: 'GO', type: 'nfe', ..., isAlphanumeric: false, ... }

parse('52060433009911002506550120000007800267301615');
// {
//   uf: 'GO', ufCode: '52', year: 2006, month: 4, issuer: '33009911002506',
//   issuerType: 'cnpj', model: '55', modelName: 'NF-e', modelType: 'nfe', series: '012',
//   number: '000000780', emissionType: '0', site: null, issuerKind: null,
//   numericCode: '26730161', checkDigit: '5'
// }
```

Com a classe você tem listas de permissão e de bloqueio e a versão que lança exceção:

```ts
import { ChaveNfe, ValidationException } from '@capibr/chave-nfe';

const key = '52060433009911002506550120000007800267301615';
new ChaveNfe(key).denyList([key]).validate().reason; // 'denied'

try {
    new ChaveNfe('123').validateOrFail();
} catch (e) {
    if (e instanceof ValidationException) {
        e.reason; // 'wrong_length'
    }
}
```

As listas comparam a chave sem os separadores e em maiúsculas. A lista de permissão vence tudo,
inclusive o dígito verificador, e um valor aceito por ela não traz `meta`. `parse()` lê a chave em
si e não consulta as listas.

## API

| Função ou método                                                  | Devolve                | O que faz                                                                          |
| ----------------------------------------------------------------- | ---------------------- | ---------------------------------------------------------------------------------- |
| `isValid(value)`                                                  | `boolean`              | `true` quando é uma chave de acesso válida, com ou sem separadores                 |
| `validate(value)`                                                 | `ValidationResult`     | `{ valid, reason, normalized, meta }`                                              |
| `format(value)`                                                   | `string`               | Separa os 44 caracteres em blocos de 4; o resto volta só sem os separadores        |
| `strip(value)`                                                    | `string`               | Tira os separadores (espaços, `.`, `/` e `-`) e passa as letras para maiúsculas    |
| `parse(value)`                                                    | `ChaveNfeInfo \| null` | Os campos da chave, ou `null` quando ela não é válida                              |
| `generate(model = '55', formatted = false, alphanumeric = false)` | `string`               | Uma chave válida e aleatória do modelo, para dados de teste                        |
| `new ChaveNfe(value)`                                             | `ChaveNfe`             | Mesmo comportamento, com `allowList()`, `denyList()`, `validateOrFail()` e `raw()` |

`generate()` com um modelo fora da tabela abaixo lança `RangeError`.

Motivos de rejeição, na ordem em que são verificados (as listas vêm antes do cálculo):

| `reason`          | Quando                                                                                |
| ----------------- | ------------------------------------------------------------------------------------- |
| `invalid_format`  | A entrada não é string (`null`, número, objeto)                                       |
| `denied`          | O valor está na lista de bloqueio                                                     |
| `wrong_length`    | Não sobram 44 caracteres depois de tirar os separadores                               |
| `invalid_format`  | Uma letra fora das posições 7 a 18 ou um caractere fora de `0-9A-Z`                   |
| `unknown_uf`      | O `cUF` não é o código IBGE de uma das 27 UFs                                         |
| `invalid_format`  | O mês não vai de `01` a `12` ou o modelo não está na tabela abaixo                    |
| `bad_check_digit` | O dígito verificador da chave não bate, ou o emitente não é um CNPJ nem um CPF válido |

O tamanho conta bytes UTF-8, como o `strlen()` do PHP, para que todas as linguagens deem o mesmo
motivo quando a entrada tem acentos: `'é'` conta como 2.

`meta` traz três campos:

| Campo            | O que diz                                   |
| ---------------- | ------------------------------------------- |
| `uf`             | A sigla da UF do emitente, como `SP`        |
| `type`           | O modelo, como `nfe` (veja a tabela abaixo) |
| `isAlphanumeric` | `true` quando o CNPJ do emitente tem letras |

`parse()` devolve `uf`, `ufCode`, `year` (2000 mais os dois dígitos do ano), `month`, `issuer` (o
CNPJ de 14 caracteres ou o CPF de 11 dígitos), `issuerType` (`cnpj` ou `cpf`), `model`,
`modelName`, `modelType`, `series`, `number`, `emissionType` (`tpEmis`), `site` (`nSiteAutoriz`,
ou `null`), `issuerKind` (`tpEmit` da DC-e, ou `null`), `numericCode` e `checkDigit`.

`generate()` serve para dados de teste: as chaves passam na validação, mas são aleatórias (sem
fonte criptográfica) e não correspondem a documento nenhum.

## A chave de acesso

| Posições | Campo                        | Tamanho |
| -------- | ---------------------------- | ------- |
| 1 a 2    | `cUF`, código IBGE da UF     | 2       |
| 3 a 6    | `AAMM`, ano e mês de emissão | 4       |
| 7 a 20   | CNPJ ou CPF do emitente      | 14      |
| 21 a 22  | `mod`, modelo                | 2       |
| 23 a 25  | `serie`                      | 3       |
| 26 a 34  | número do documento          | 9       |
| 35       | `tpEmis`, forma de emissão   | 1       |
| 36 a 43  | código numérico              | 8       |
| 44       | `cDV`, dígito verificador    | 1       |

Na NFCom, NF3e, NFAg e NFGas, a posição 36 é o `nSiteAutoriz` e o código numérico tem 7 dígitos.
Na DC-e, a posição 36 é o `tpEmit`, a 37 é o `nSiteAutoriz` e o código numérico tem 6 dígitos.

O emitente pessoa física entra com o CPF precedido de zeros até 14 posições. Quando as 14 posições
são um CNPJ válido, a chave é lida como CNPJ, mesmo que comece com `000`.

O **CNPJ alfanumérico** põe letras de `A` a `Z` nas 12 primeiras posições do CNPJ (posições 7 a 18
da chave); as demais posições continuam só com dígitos. O dígito verificador da chave usa o mesmo
módulo 11 de sempre, com cada caractere valendo o seu código ASCII menos 48 (`0` a `9` valem 0 a
9 e `A` a `Z` valem 17 a 42), pesos de 2 a 9 da direita para a esquerda, e `0` quando o resto é 0
ou 1. Letras minúsculas são aceitas e convertidas para maiúsculas.

Modelos aceitos:

| `mod` | Documento | `meta.type` |
| ----- | --------- | ----------- |
| `55`  | NF-e      | `nfe`       |
| `57`  | CT-e      | `cte`       |
| `58`  | MDF-e     | `mdfe`      |
| `62`  | NFCom     | `nfcom`     |
| `63`  | BP-e      | `bpe`       |
| `64`  | GTV-e     | `gtve`      |
| `65`  | NFC-e     | `nfce`      |
| `66`  | NF3e      | `nf3e`      |
| `67`  | CT-e OS   | `cteos`     |
| `75`  | NFAg      | `nfag`      |
| `76`  | NFGas     | `nfgas`     |
| `99`  | DC-e      | `dce`       |

A forma de emissão (`tpEmis`) não é conferida: os valores mudam de um documento para outro.

## Fontes

- Portal de Manuais Online da SEFAZ do Paraná, [MOC da NF-e e da NFC-e](https://moc.sped.fazenda.pr.gov.br/NFe_NFCe/VisaoGeral.html),
  seção 2.2.6: composição da chave, CPF precedido de zeros, cálculo do dígito verificador e o
  exemplo `5206 0433 0099 1100 2506 5501 2000 0007 8002 6730 1615`.
- Os MOCs dos outros documentos no mesmo portal, com o modelo e a composição da chave de cada um:
  [CT-e, CT-e OS e GTV-e](https://moc.sped.fazenda.pr.gov.br/CTe/index.html),
  [MDF-e](https://moc.sped.fazenda.pr.gov.br/MDFe/VisaoGeral.html),
  [BP-e](https://moc.sped.fazenda.pr.gov.br/BPe/VisaoGeral.html),
  [NF3e](https://moc.sped.fazenda.pr.gov.br/NF3e/VisaoGeral.html),
  [NFCom](https://moc.sped.fazenda.pr.gov.br/NFCom/VisaoGeral.html),
  [NFAg](https://moc.sped.fazenda.pr.gov.br/NFAG/VisaoGeral.html),
  [NFGas](https://moc.sped.fazenda.pr.gov.br/NFGAS/VisaoGeral.html) e
  [DC-e](https://moc.sped.fazenda.pr.gov.br/DCe/index.html).
- [Nota Técnica Conjunta 2025.001, CNPJ Alfanumérico, versão 1.00](https://www.nfe.fazenda.gov.br/portal/exibirArquivo.aspx?conteudo=5ZkvIZt10mQ%3D)
  (Portal da NF-e): letras nas 12 primeiras posições do CNPJ na chave, o padrão
  `[0-9]{6}[A-Z0-9]{12}[0-9]{26}` e o dígito verificador com o código ASCII menos 48.
- [Nota Técnica 2025.001 do MDF-e, versão 1.03](https://www.cte.fazenda.gov.br/portal/exibirArquivo.aspx?conteudo=Dnq7ypJaNN4%3D):
  o mesmo padrão da chave com CNPJ alfanumérico.
- IBGE, [Códigos dos municípios](https://www.ibge.gov.br/explica/codigos-dos-municipios.php): os
  códigos das 27 UFs.

## Licença

[MIT](https://github.com/capibr/br/blob/main/packages/js/chave-nfe/LICENSE)
