<p align="center">
  <a href="https://capibr.github.io/bibliotecas/ibge"><img src="https://raw.githubusercontent.com/capibr/.github/main/assets/brand/logo.svg" width="96" alt="Capi, a capivara da Capibr"></a>
</p>

<h1 align="center">capibr-ibge (Java)</h1>

<p align="center">
  <strong>Estados e municípios do IBGE, com códigos, nomes, regiões e busca, para Java.</strong><br>
  Offline, sem dependências de terceiros e com a mesma API em TypeScript, PHP e Python.
</p>

<p align="center">
  <a href="https://central.sonatype.com/artifact/io.github.capibr/capibr-ibge"><img src="https://img.shields.io/maven-central/v/io.github.capibr/capibr-ibge?style=flat-square&color=1F9D55&label=maven%20central" alt="Versão no Maven Central"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/capibr/br/ci.yml?branch=main&style=flat-square&label=CI" alt="CI"></a>
  <a href="https://github.com/capibr/br/actions/workflows/ci.yml"><img src="https://img.shields.io/badge/cobertura-100%25-1F9D55?style=flat-square" alt="Cobertura 100%"></a>
  <a href="https://openjdk.org"><img src="https://img.shields.io/badge/java-17%2B-15402A?style=flat-square" alt="Java 17 ou mais recente"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/licen%C3%A7a-MIT-0E2A1B?style=flat-square" alt="Licença MIT"></a>
</p>

<p align="center">
  <a href="https://capibr.github.io/bibliotecas/ibge"><b>Documentação</b></a> ·
  <a href="https://capibr.github.io/ferramentas/#ibge">Testar no navegador</a> ·
  <a href="../../js/ibge">TypeScript</a> ·
  <a href="../../php/ibge">PHP</a> ·
  <a href="../../python/ibge">Python</a>
</p>

<br>

Segue a Divisão Territorial Brasileira (DTB) do IBGE: as 27 UFs com código IBGE, sigla, nome e
grande região, e os 5.571 municípios com código IBGE de sete dígitos, nome, UF e regiões geográficas
intermediária e imediata. Também confere o dígito verificador do código de município e busca
municípios pelo nome, sem diferença de acento. A tabela vem embutida no pacote.

## Instalação

<!-- x-release-please-start-version -->

Maven:

```xml
<dependency>
    <groupId>io.github.capibr</groupId>
    <artifactId>capibr-ibge</artifactId>
    <version>0.1.0</version>
</dependency>
```

Gradle:

```kotlin
implementation("io.github.capibr:capibr-ibge:0.1.0")
```

<!-- x-release-please-end -->

Java 17 ou mais recente. Sem dependências além de [`capibr-core`](../core). Módulo JPMS
`io.github.capibr.ibge`.

## Uso

```java
import io.github.capibr.ibge.Ibge;
import io.github.capibr.ibge.Municipality;

Ibge.findState("MT"); // Optional[StateInfo[code=51, uf=MT, name=Mato Grosso, region=Centro-Oeste]]
Ibge.findState(51); // a mesma UF
Ibge.states().size(); // 27

Municipality cuiaba = Ibge.findMunicipality("5103403").orElseThrow();
cuiaba.name(); // "Cuiabá"
cuiaba.immediateRegionCode(); // 510001
cuiaba.toMap(); // as chaves do TypeScript

Ibge.municipalities("MT").size(); // 142
Ibge.municipalities().size(); // 5571

Ibge.searchMunicipalities("sao paulo").stream().map(Municipality::name).toList();
// [São Paulo, São Paulo de Olivença, São Paulo do Potengi, São Paulo das Missões]

Ibge.isValidMunicipalityCode("5103403"); // true
Ibge.isValidMunicipalityCode("5103404"); // false, o dígito verificador é 3
```

## API

| Java                                                                           | TypeScript                              | O que faz                                                                                    |
| ------------------------------------------------------------------------------ | --------------------------------------- | -------------------------------------------------------------------------------------------- |
| `Ibge.findState(codeOrUf)`                                                     | `findState(codeOrUf)`                   | `Optional<StateInfo>` pelo código IBGE (`51`, `"51"`) ou pela sigla (`"MT"`)                 |
| `Ibge.states()`                                                                | `states()`                              | As 27 UFs, em ordem de código IBGE                                                           |
| `Ibge.findMunicipality(code)`                                                  | `findMunicipality(code)`                | `Optional<Municipality>` do código IBGE de sete dígitos                                      |
| `Ibge.municipalities()`, `Ibge.municipalities(codeOrUf)`                       | `municipalities(codeOrUf?)`             | Todos os municípios, ou os de uma UF, em ordem de código; lista vazia para UF que não existe |
| `Ibge.searchMunicipalities(name)`, `Ibge.searchMunicipalities(name, codeOrUf)` | `searchMunicipalities(name, codeOrUf?)` | Os municípios cujo nome contém `name`, sem diferença de acento e caixa                       |
| `Ibge.isValidMunicipalityCode(code)`                                           | `isValidMunicipalityCode(code)`         | `true` quando o código tem a forma e o dígito verificador certos                             |

Todo método que recebe um código ou uma UF tem uma versão com `String` e outra com `int`; `null`
não é código nem UF (em `municipalities` e `searchMunicipalities`, uma UF `null` quer dizer todas).
As listas são imutáveis. `StateInfo` (record) traz `code` (de 11 a 53), `uf`, `name` e `region`, um
`Region` (`NORTH`, `NORTHEAST`, `SOUTHEAST`, `SOUTH` ou `CENTER_WEST`, com `code()` dando o nome do
IBGE: `"Norte"`, `"Nordeste"`, `"Sudeste"`, `"Sul"` e `"Centro-Oeste"`). `Municipality` (record)
traz `code`, `name` (como o IBGE escreve), `uf`, `intermediateRegionCode` e `intermediateRegionName`
(a região geográfica intermediária, código de quatro dígitos) e `immediateRegionCode` e
`immediateRegionName` (a imediata, código de seis dígitos). Os dois têm `toMap()`, com as chaves do
TypeScript.

### Como as entradas são lidas

- Um código pode ser `int` (`5103403`) ou `String` (`"5103403"`). Das pontas de um texto saem só
  espaço, tabulação, quebra de linha, retorno de carro, NUL e tabulação vertical (o que o `trim()`
  do PHP tira); nada mais é removido, então `'5103 403'` e dígitos de largura total não valem. Um
  código de município tem exatamente sete dígitos ASCII.
- Uma UF pode ser o código IBGE (`51`, `'51'`) ou a sigla, lida pela regra de todos os pacotes
  Capibr (`Uf.normalize()` do `capibr-core`): só as letras ASCII mudam de caixa e o resultado
  precisa ser uma das 27 UFs. Assim `' mt '` vale `'MT'`, mas `'M T'` e `'051'` não valem. Em
  `municipalities()` e `searchMunicipalities()`, deixar a UF de fora (ou passar `null`) quer dizer
  todas; uma UF que não existe dá uma lista vazia.
- A busca compara o nome sem acento: tira os sinais diacríticos combinantes, troca as letras
  acentuadas do português (e de vizinhas como `ñ` e `ü`) pela letra sem acento, põe as letras
  ASCII em minúscula e troca cada trecho de outros caracteres (espaço, hífen, apóstrofo) por um
  espaço. `'d oeste'` acha Alta Floresta D'Oeste, e `'embu guacu'` acha Embu-Guaçu. Vêm primeiro
  os nomes iguais ao texto, depois os que começam por ele, depois os que o contêm, cada grupo em
  ordem de código. Um texto sem letra nem dígito dá uma lista vazia.

### Dígito verificador

O sétimo dígito do código de município é verificador: os seis primeiros dígitos recebem os pesos 1,
2, 1, 2, 1, 2; de um produto com dois dígitos somam-se os dígitos (2 × 7 = 14 conta 5); o
verificador é o que falta para a soma chegar à dezena seguinte (0 quando ela já é uma dezena). Para
Cuiabá, `510340`: 5 + 2 + 0 + 6 + 4 + 0 = 17, e o verificador é 3.

Nove municípios da tabela oficial têm um sétimo dígito fora dessa regra: 2201919 (Bom Princípio do
Piauí), 2201988 (Brejo do Piauí), 2202251 (Canavieira), 2611533 (Quixaba), 3117836 (Cônego
Marinho), 3152131 (Ponto Chique), 4305871 (Coronel Barros), 5203939 (Buriti de Goiás) e 5203962
(Buritinópolis). `isValidMunicipalityCode()` aceita esses nove, porque estão na tabela, e aceita
também um código fora da tabela que tem a forma, a UF e o dígito certos (um município criado depois
da data base, por exemplo); para saber se o município existe, use `findMunicipality()`.

## Fonte

IBGE, [Divisão Territorial Brasileira](https://www.ibge.gov.br/geociencias/organizacao-do-territorio/estrutura-territorial/23701-divisao-territorial-brasileira.html),
DTB 2025, relatório de municípios (`RELATORIO_DTB_BRASIL_2025_MUNICIPIOS.xls`), data base
31/12/2025: 27 UFs, 133 regiões geográficas intermediárias, 510 imediatas e 5.571 municípios. O
relatório não traz as siglas das UFs nem as grandes regiões; a sigla vem da tabela de códigos de UF
do IBGE e a grande região é a do primeiro dígito do código da UF (1 Norte, 2 Nordeste, 3 Sudeste, 4
Sul, 5 Centro-Oeste).

O relatório, convertido para CSV, fica em `scripts/data/ibge/` na raiz do repositório, com o
gerador `scripts/data/ibge/generate.py`, que escreve a tabela embutida das quatro linguagens
(`Data.java` aqui) e confere o dígito verificador de todo código. Quando o IBGE publicar uma DTB
nova, o CSV é trocado e o gerador roda de novo.

## Licença

[MIT](LICENSE) · Parte da [Capibr](https://github.com/capibr), ferramentas abertas para o que só
existe no Brasil.
