<p align="center">
  <a href="https://capibr.github.io/bibliotecas/pix-copia-e-cola"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="96" alt="Capi, a capivara da Capibr"></a>
</p>

<h1 align="center">@capibr/pix-copia-e-cola</h1>

<p align="center">
  <strong>Leitura, validação e geração do Pix copia e cola (BR Code) para TypeScript e JavaScript.</strong><br>
  Offline, sem dependências de terceiros e com a mesma API em PHP, Python e Java.
</p>

<p align="center">
  <a href="https://www.npmjs.com/package/@capibr/pix-copia-e-cola"><img src="https://img.shields.io/npm/v/@capibr/pix-copia-e-cola?style=flat-square&color=1F9D55&label=npm" alt="Versão no npm"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/capibr/br/ci.yml?branch=main&style=flat-square&label=CI" alt="CI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/badge/cobertura-100%25-1F9D55?style=flat-square" alt="Cobertura 100%"></a>
  <a href="https://nodejs.org"><img src="https://img.shields.io/node/v/@capibr/pix-copia-e-cola?style=flat-square&color=15402A" alt="Node.js"></a>
  <a href="https://github.com/capibr/br/blob/main/packages/js/pix-copia-e-cola/LICENSE"><img src="https://img.shields.io/badge/licen%C3%A7a-MIT-0E2A1B?style=flat-square" alt="Licença MIT"></a>
</p>

<p align="center">
  <a href="https://capibr.github.io/bibliotecas/pix-copia-e-cola"><b>Documentação</b></a> ·
  <a href="https://capibr.github.io/ferramentas/#pix-copia-e-cola">Testar no navegador</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/php/pix-copia-e-cola">PHP</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/python/pix-copia-e-cola">Python</a> ·
  <a href="https://github.com/capibr/br/tree/main/packages/java/pix-copia-e-cola">Java</a>
</p>

<br>

O Pix copia e cola é o texto do BR Code (o mesmo do QR Code do Pix) que a pessoa cola no aplicativo
do banco. Confere a estrutura de campos (ID, tamanho e valor), os campos obrigatórios, o campo do
Pix (`br.gov.bcb.pix` com chave ou URL), o tamanho e o conteúdo de cada campo conhecido, a chave Pix
(pelo [`@capibr/pix`](https://github.com/capibr/br/tree/main/packages/js/pix)) e o CRC16, e devolve
os campos já separados. Também monta um BR Code estático a partir da chave, do nome, da cidade, do
valor e do txid.

## Instalação

```sh
npm install @capibr/pix-copia-e-cola
```

Node.js 22 ou mais recente. Pacote ESM com tipos incluídos; em CommonJS,
`require('@capibr/pix-copia-e-cola')` funciona a partir do Node.js 22.12. Depende de
[`@capibr/core`](https://github.com/capibr/br/tree/main/packages/js/core) e
[`@capibr/pix`](https://github.com/capibr/br/tree/main/packages/js/pix), que classifica a chave.

## Uso

```ts
import { build, format, generate, isValid, parse, strip, validate } from '@capibr/pix-copia-e-cola';

const code =
    '00020126580014br.gov.bcb.pix0136123e4567-e12b-12d1-a456-426655440000' +
    '5204000053039865802BR5913Fulano de Tal6008BRASILIA62070503***63041D3D';

isValid(code); // true
isValid(code.slice(0, -1) + 'E'); // false (CRC errado)
strip(`  ${code}\n`); // o código sem os espaços em volta
format(code); // o próprio código: o BR Code não tem máscara

validate(code).meta;
// { ..., type: 'static', keyType: 'evp', ... }

parse(code);
// {
//   type: 'static', pointOfInitiationMethod: null,
//   key: '123e4567-e12b-12d1-a456-426655440000', keyType: 'evp', url: null,
//   additionalInfo: null, fss: null, merchantCategoryCode: '0000', transactionCurrency: '986',
//   amount: null, countryCode: 'BR', merchantName: 'Fulano de Tal', merchantCity: 'BRASILIA',
//   postalCode: null, txid: null, crc: '1D3D'
// }

build({
    key: 'pix@bcb.gov.br',
    merchantName: 'Fulano de Tal',
    merchantCity: 'BRASILIA',
    amountInCents: 10050,
    txid: 'abc123',
});
// '00020126360014br.gov.bcb.pix0114pix@bcb.gov.br5204000053039865406100.505802BR...6304B0CF'

generate(); // um BR Code estático válido, com uma chave aleatória (EVP)
generate('cpf'); // o mesmo, com uma chave CPF
```

Com a classe você tem listas de permissão e de bloqueio e a versão que lança exceção:

```ts
import { PixCopiaECola, ValidationException } from '@capibr/pix-copia-e-cola';

new PixCopiaECola(code).denyList([code]).validate().reason; // 'denied'

try {
    new PixCopiaECola('pix').validateOrFail();
} catch (e) {
    if (e instanceof ValidationException) {
        e.reason; // 'invalid_format'
    }
}
```

As listas comparam o código sem os espaços em volta. A lista de permissão vence tudo, inclusive o
CRC, e um valor aceito por ela não traz `meta`. `parse()` lê o código em si e não consulta as
listas.

## API

| Função ou método            | Devolve                     | O que faz                                                                          |
| --------------------------- | --------------------------- | ---------------------------------------------------------------------------------- |
| `isValid(value)`            | `boolean`                   | `true` quando é um Pix copia e cola válido                                         |
| `validate(value)`           | `ValidationResult`          | `{ valid, reason, normalized, meta }`                                              |
| `format(value)`             | `string`                    | O código sem os espaços em volta (o BR Code não tem máscara)                       |
| `strip(value)`              | `string`                    | O mesmo que `format()`                                                             |
| `parse(value)`              | `PixCopiaEColaInfo \| null` | Os campos do código, ou `null` quando ele não é válido                             |
| `build(options)`            | `string`                    | Monta um BR Code estático; lança `RangeError` se um campo não cabe                 |
| `generate(keyType = 'evp')` | `string`                    | Um BR Code estático válido e aleatório, para dados de teste                        |
| `new PixCopiaECola(value)`  | `PixCopiaECola`             | Mesmo comportamento, com `allowList()`, `denyList()`, `validateOrFail()` e `raw()` |

Os espaços em volta que saem são os que o `trim()` do PHP tira: espaço, tab, quebra de linha,
retorno de carro, NUL e tab vertical.

`build()` recebe:

| Opção                  | Obrigatória | O que é                                                                   |
| ---------------------- | ----------- | ------------------------------------------------------------------------- |
| `key`                  | sim         | A chave Pix (CPF, CNPJ, e-mail, telefone em E.164 ou chave aleatória)     |
| `merchantName`         | sim         | O nome do recebedor, de 1 a 25 caracteres                                 |
| `merchantCity`         | sim         | A cidade do recebedor, de 1 a 15 caracteres                               |
| `amountInCents`        | não         | O valor em centavos (inteiro positivo); sem ele, quem paga digita o valor |
| `txid`                 | não         | O identificador da transação: letras e dígitos, até 25; `***` por padrão  |
| `additionalInfo`       | não         | Um texto livre para quem paga (`26-02`)                                   |
| `postalCode`           | não         | O CEP do recebedor (`61`)                                                 |
| `merchantCategoryCode` | não         | O MCC, 4 dígitos; `0000` por padrão                                       |
| `unique`               | não         | `true` escreve o campo `01` como `12`: o código paga uma vez só           |

### Motivos de rejeição

Na ordem em que são verificados (as listas vêm antes):

| `reason`          | Quando                                                                                                                                                                                                                                                           |
| ----------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `invalid_format`  | A entrada não é string (`null`, número, objeto)                                                                                                                                                                                                                  |
| `denied`          | O valor está na lista de bloqueio                                                                                                                                                                                                                                |
| `invalid_format`  | A estrutura não fecha: texto que não é Unicode, campo cortado, ID ou tamanho que não são dígitos, tamanho `00`, `00` que não vem primeiro, `63` que não vem por último, campo repetido, campo obrigatório faltando, template sem estrutura ou sem o campo do Pix |
| `wrong_length`    | Um campo com tamanho fora do permitido                                                                                                                                                                                                                           |
| `invalid_format`  | Um valor fora do permitido, sem chave nem URL, URL com protocolo ou chave Pix inválida                                                                                                                                                                           |
| `bad_check_digit` | A chave é um CPF ou CNPJ com dígito verificador errado, ou o CRC não bate                                                                                                                                                                                        |

`meta` traz dois campos:

| Campo     | O que diz                                                                       |
| --------- | ------------------------------------------------------------------------------- |
| `type`    | `static` (com chave) ou `dynamic` (com URL)                                     |
| `keyType` | O tipo da chave (`cpf`, `cnpj`, `email`, `phone` ou `evp`), ou `null` sem chave |

`parse()` devolve `type`, `pointOfInitiationMethod` (`01`), `key` e `keyType` (`26-01`), `url`
(`26-25`), `additionalInfo` (`26-02`), `fss` (`26-03`), `merchantCategoryCode` (`52`),
`transactionCurrency` (`53`), `amount` (`54`, como escrito no código), `countryCode` (`58`),
`merchantName` (`59`), `merchantCity` (`60`), `postalCode` (`61`), `txid` (`62-05`, `null` quando
falta ou é `***`) e `crc` (`63`). Um campo ausente vem `null`.

`generate()` serve para dados de teste: a chave é gerada pelo `@capibr/pix` e não está no DICT, e o
recebedor é fictício.

## O que é conferido

O BR Code segue o padrão EMV de QR Code apresentado pelo recebedor, como o Banco Central o adota
para o Pix. Cada campo é um ID de 2 dígitos, um tamanho de 2 dígitos (de 01 a 99, contado em
caracteres) e o valor. Templates como o 26 e o 62 trazem outros campos dentro do valor.

- O campo `00` vem primeiro, com o valor `01`, e o `63` (CRC) vem por último. Nenhum campo se
  repete. Os campos `52`, `53`, `58`, `59`, `60` e `62` são obrigatórios.
- O campo do Pix é o primeiro template entre `26` e `51` com o GUI `br.gov.bcb.pix` (maiúsculas
  e minúsculas valem). Ele traz a chave (`01`, BR Code estático) ou a URL do payload (`25`, BR
  Code dinâmico), sem `http://` nem `https://`. Outros templates nessa faixa, de outros arranjos,
  são aceitos desde que tenham a estrutura de campos.
- Tamanhos: `00`, `01`, `52`, `53`, `58` e `63` têm tamanho fixo (2, 2, 4, 3, 2 e 4); `54` vai até
  13 caracteres, `59` (nome) até 25, `60` (cidade) até 15, o `fss` (`26-03`) tem 8 dígitos e o
  txid (`62-05`) vai até 25. Os limites da chave (77), do `additionalInfo` (72) e da URL (77) já
  decorrem do template de 99 caracteres com o GUI.
- Valores: `01` é `11` ou `12`; `52` tem 4 dígitos; `53` é `986` (real); `54` tem só dígitos e no
  máximo um ponto decimal e não é zero; `58` é `BR`; o CRC tem 4 dígitos hexadecimais; o txid é
  `***` (sem identificador) ou letras e dígitos; a chave é uma chave Pix válida, sem espaços em
  volta.
- O CRC é o CRC16-CCITT-FALSE (polinômio `0x1021`, valor inicial `0xFFFF`) sobre os bytes UTF-8 do
  código inteiro até `6304`, inclusive. O CRC escrito em minúsculas também é aceito.

Os tamanhos contam caracteres (pontos de código Unicode), como manda o padrão EMV: `SÃO PAULO`
tem 9. O código que não é texto Unicode válido é `invalid_format`. A validação não busca o payload
de um código dinâmico nem consulta a chave no DICT.

## Fontes

- Banco Central do Brasil, [Manual de Padrões para Iniciação do Pix](https://www.bcb.gov.br/content/estabilidadefinanceira/pix/Regulamento_Pix/II_ManualdePadroesparaIniciacaodoPix.pdf)
  (versão 2.11.0): o campo do Pix (`br.gov.bcb.pix`, GUI sem diferença entre maiúsculas e
  minúsculas, faixa `26` a `51`), chave, `additionalInfo`, `fss`, URL sem protocolo, txid de até 25
  letras e dígitos ou `***`, o CRC com `6304` incluído e os exemplos de BR Code estático e
  dinâmico usados nos testes.
- Banco Central do Brasil, [Manual BR Code, versão 2.0.1](https://www.bcb.gov.br/content/estabilidadefinanceira/spb_docs/ManualBRCode.pdf):
  a tabela de campos do BR Code (obrigatórios, tamanhos, `986` e `BR`) e o CRC16 com polinômio
  `1021` e valor inicial `FFFF`.
- EMVCo, EMV QR Code Specification for Payment Systems, Merchant-Presented Mode, versão 1.0:
  formato ID, tamanho e valor, tamanho contado em caracteres, `00` primeiro e `63` por último,
  `01` com `11` ou `12`, formato do valor (`54`) e cobertura do CRC. Lida na
  [cópia pública](https://mvallim.github.io/emv-qrcode/docs/EMVCo-Merchant-Presented-QR-Specification-v1-1.pdf);
  o original fica no site da EMVCo.

## Licença

[MIT](https://github.com/capibr/br/blob/main/packages/js/pix-copia-e-cola/LICENSE) · Parte da
[Capibr](https://github.com/capibr), ferramentas abertas para o que só existe no Brasil.
