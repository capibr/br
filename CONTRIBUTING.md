# Contribuindo com o Capibr br

Obrigado pelo interesse. Este guia cobre o ambiente, as regras do repositório, o passo a passo
para um documento novo e como as versões são publicadas.

## Antes de começar

- **Bugs**: abra uma [issue de bug](https://github.com/capibr/br/issues/new/choose) com a
  entrada que reproduz o problema. Nunca cole o documento real de uma pessoa: use um número
  gerado com `generate()`.
- **Documento novo ou regra que mudou**: use o modelo "Documento novo ou mudança de regra", com
  a fonte oficial.
- **Outra linguagem**: use o modelo "Nova linguagem" antes de escrever código; a API e as
  ferramentas são combinadas na issue.
- **Mudanças grandes**: abra uma issue para conversar antes de investir tempo num pull request.
- **Falhas de segurança**: não abra issue pública; veja o [SECURITY.md](SECURITY.md).
- Participar do projeto implica seguir o [Código de Conduta](CODE_OF_CONDUCT.md).

Trabalha com um agente de IA? O [AGENTS.md](AGENTS.md) traz as mesmas regras em inglês, com o
arquivo ou o job do CI que verifica cada uma.

## Ambiente

| Linguagem  | Requisitos                                                              |
| ---------- | ----------------------------------------------------------------------- |
| TypeScript | Node.js 22 ou mais recente (o `.nvmrc` aponta a versão do CI) e npm     |
| PHP        | PHP 8.3 ou mais recente, Composer e pcov ou Xdebug para cobertura       |
| Python     | Python 3.10 ou mais recente e pip 25.1 ou mais recente                  |
| Java       | JDK 17 ou mais recente (21 para Error Prone e o formatador) e Maven 3.9 |

```sh
git clone https://github.com/capibr/br.git
cd br

# TypeScript: um npm install na raiz instala todos os workspaces
npm install
npm run build          # compila na ordem do package.json, a começar pelo core

# PHP: cada pacote tem o próprio composer.json
(cd packages/php/core && composer install)
(cd packages/php/cpf && composer install)
(cd packages/php/cnpj && composer install)
(cd packages/php/pix && composer install)
(cd packages/php/ie && composer install)
(cd packages/php/cnh && composer install)
(cd packages/php/renavam && composer install)
(cd packages/php/license-plate && composer install)
(cd packages/php/pis && composer install)
(cd packages/php/cns && composer install)
(cd packages/php/titulo-eleitor && composer install)
(cd packages/php/certidao && composer install)
(cd packages/php/payment-card && composer install)
(cd packages/php/cep && composer install)
(cd packages/php/boleto && composer install)
(cd packages/php/pix-copia-e-cola && composer install)
(cd packages/php/chave-nfe && composer install)
(cd packages/php/holidays && composer install)
(cd packages/php/business-days && composer install)
(cd packages/php/number-to-words && composer install)
(cd packages/php/ddd && composer install)
(cd packages/php/phone && composer install)
(cd packages/php/rg && composer install)
(cd packages/php/bank-account && composer install)
(cd packages/php/banks && composer install)
(cd packages/php/ibge && composer install)
(cd packages/php/ncm && composer install)
(cd packages/php/cfop && composer install)
(cd packages/php/fake-data && composer install)
(cd packages/php/faker-provider && composer install)

# Python: um ambiente virtual; os pacotes irmãos vêm deste repositório, o core primeiro
python -m venv .venv && . .venv/bin/activate
python -m pip install --upgrade 'pip>=25.1'
python -m pip install -e packages/python/core -e packages/python/cpf -e packages/python/cnpj \
    -e packages/python/pix -e packages/python/ie -e packages/python/cnh \
    -e packages/python/renavam -e packages/python/license-plate -e packages/python/pis \
    -e packages/python/cns -e packages/python/titulo-eleitor -e packages/python/certidao \
    -e packages/python/payment-card -e packages/python/cep -e packages/python/boleto \
    -e packages/python/pix-copia-e-cola -e packages/python/chave-nfe -e packages/python/holidays \
    -e packages/python/business-days -e packages/python/number-to-words -e packages/python/ddd \
    -e packages/python/phone -e packages/python/rg -e packages/python/bank-account \
    -e packages/python/banks -e packages/python/ibge -e packages/python/ncm \
    -e packages/python/cfop -e packages/python/fake-data
(cd packages/python/core && python -m pip install --group dev)

# Java: um build Maven em packages/java, com um módulo por pacote (core, cpf, cnpj, pix, ie...)
(cd packages/java && mvn install)
```

## Estrutura

```text
packages/
  js/core                 @capibr/core              base comum em TypeScript
  js/cpf                  @capibr/cpf               CPF em TypeScript
  js/cnpj                 @capibr/cnpj              CNPJ (numérico e alfanumérico) em TypeScript
  js/pix                  @capibr/pix               chaves PIX em TypeScript
  js/ie                   @capibr/ie                Inscrição Estadual dos 27 estados em TypeScript
  js/cnh                  @capibr/cnh               número de registro da CNH em TypeScript
  js/renavam              @capibr/renavam           RENAVAM em TypeScript
  js/license-plate        @capibr/license-plate     placas (Mercosul e padrão antigo) em TypeScript
  js/pis                  @capibr/pis               PIS/PASEP/NIT em TypeScript
  js/cns                  @capibr/cns               CNS (cartão do SUS) em TypeScript
  js/titulo-eleitor       @capibr/titulo-eleitor    título de eleitor em TypeScript
  js/certidao             @capibr/certidao          matrícula das certidões do registro civil em TypeScript
  js/payment-card         @capibr/payment-card      número de cartão de pagamento (Luhn) em TypeScript
  js/cep                  @capibr/cep               CEP em TypeScript
  js/boleto               @capibr/boleto            boletos (linha digitável e código de barras) em TypeScript
  js/pix-copia-e-cola     @capibr/pix-copia-e-cola  Pix copia e cola (BR Code) em TypeScript
  js/chave-nfe            @capibr/chave-nfe         chave de acesso da NF-e e afins em TypeScript
  js/holidays             @capibr/holidays          feriados nacionais e estaduais em TypeScript
  js/business-days        @capibr/business-days     dias úteis em TypeScript
  js/number-to-words      @capibr/number-to-words   números, reais e ordinais por extenso em TypeScript
  js/ddd                  @capibr/ddd               códigos DDD da Anatel em TypeScript
  js/phone                @capibr/phone             telefones pelas regras da Anatel em TypeScript
  js/rg                   @capibr/rg                RG e CIN em TypeScript
  js/bank-account         @capibr/bank-account      agência e conta com dígito verificador em TypeScript
  js/banks                @capibr/banks             participantes do STR (bancos) em TypeScript
  js/ibge                 @capibr/ibge              estados e municípios do IBGE em TypeScript
  js/ncm                  @capibr/ncm               Nomenclatura Comum do Mercosul (NCM) em TypeScript
  js/cfop                 @capibr/cfop              Tabela de CFOP da NF-e em TypeScript
  js/fake-data            @capibr/fake-data         dados de teste coerentes e repetíveis em TypeScript
  js/faker                @capibr/faker             plugin do Faker (@faker-js/faker) em TypeScript
  js/cli                  @capibr/cli               a linha de comando capibr, sobre os pacotes JavaScript
  php/core                capibr/core               base comum em PHP
  php/cpf                 capibr/cpf                CPF em PHP
  php/cnpj                capibr/cnpj               CNPJ (numérico e alfanumérico) em PHP
  php/pix                 capibr/pix                chaves PIX em PHP
  php/ie                  capibr/ie                 Inscrição Estadual dos 27 estados em PHP
  php/cnh                 capibr/cnh                número de registro da CNH em PHP
  php/renavam             capibr/renavam            RENAVAM em PHP
  php/license-plate       capibr/license-plate      placas (Mercosul e padrão antigo) em PHP
  php/pis                 capibr/pis                PIS/PASEP/NIT em PHP
  php/cns                 capibr/cns                CNS (cartão do SUS) em PHP
  php/titulo-eleitor      capibr/titulo-eleitor     título de eleitor em PHP
  php/certidao            capibr/certidao           matrícula das certidões do registro civil em PHP
  php/payment-card        capibr/payment-card       número de cartão de pagamento (Luhn) em PHP
  php/cep                 capibr/cep                CEP em PHP
  php/boleto              capibr/boleto             boletos (linha digitável e código de barras) em PHP
  php/pix-copia-e-cola    capibr/pix-copia-e-cola   Pix copia e cola (BR Code) em PHP
  php/chave-nfe           capibr/chave-nfe          chave de acesso da NF-e e afins em PHP
  php/holidays            capibr/holidays           feriados nacionais e estaduais em PHP
  php/business-days       capibr/business-days      dias úteis em PHP
  php/number-to-words     capibr/number-to-words    números, reais e ordinais por extenso em PHP
  php/ddd                 capibr/ddd                códigos DDD da Anatel em PHP
  php/phone               capibr/phone              telefones pelas regras da Anatel em PHP
  php/rg                  capibr/rg                 RG e CIN em PHP
  php/bank-account        capibr/bank-account       agência e conta com dígito verificador em PHP
  php/banks               capibr/banks              participantes do STR (bancos) em PHP
  php/ibge                capibr/ibge               estados e municípios do IBGE em PHP
  php/ncm                 capibr/ncm                Nomenclatura Comum do Mercosul (NCM) em PHP
  php/cfop                capibr/cfop               Tabela de CFOP da NF-e em PHP
  php/fake-data           capibr/fake-data          dados de teste coerentes e repetíveis em PHP
  php/faker-provider      capibr/faker-provider     provider do Faker (fakerphp/faker) em PHP
  python/core             capibr-core               base comum em Python (capibr.core)
  python/cpf              capibr-cpf                CPF em Python (capibr.cpf)
  python/cnpj             capibr-cnpj               CNPJ (numérico e alfanumérico) em Python (capibr.cnpj)
  python/pix              capibr-pix                chaves PIX em Python (capibr.pix)
  python/ie               capibr-ie                 Inscrição Estadual dos 27 estados em Python (capibr.ie)
  python/cnh              capibr-cnh                número de registro da CNH em Python (capibr.cnh)
  python/renavam          capibr-renavam            RENAVAM em Python (capibr.renavam)
  python/license-plate    capibr-license-plate      placas (Mercosul e padrão antigo) em Python (capibr.license_plate)
  python/pis              capibr-pis                PIS/PASEP/NIT em Python (capibr.pis)
  python/cns              capibr-cns                CNS (cartão do SUS) em Python (capibr.cns)
  python/titulo-eleitor   capibr-titulo-eleitor     título de eleitor em Python (capibr.titulo_eleitor)
  python/certidao         capibr-certidao           matrícula das certidões do registro civil em Python (capibr.certidao)
  python/payment-card     capibr-payment-card       número de cartão de pagamento (Luhn) em Python (capibr.payment_card)
  python/cep              capibr-cep                CEP em Python (capibr.cep)
  python/boleto           capibr-boleto             boletos (linha digitável e código de barras) em Python (capibr.boleto)
  python/pix-copia-e-cola capibr-pix-copia-e-cola   Pix copia e cola (BR Code) em Python (capibr.pix_copia_e_cola)
  python/chave-nfe        capibr-chave-nfe          chave de acesso da NF-e e afins em Python (capibr.chave_nfe)
  python/holidays         capibr-holidays           feriados nacionais e estaduais em Python (capibr.holidays)
  python/business-days    capibr-business-days      dias úteis em Python (capibr.business_days)
  python/number-to-words  capibr-number-to-words    números, reais e ordinais por extenso em Python (capibr.number_to_words)
  python/ddd              capibr-ddd                códigos DDD da Anatel em Python (capibr.ddd)
  python/phone            capibr-phone              telefones pelas regras da Anatel em Python (capibr.phone)
  python/rg               capibr-rg                 RG e CIN em Python (capibr.rg)
  python/bank-account     capibr-bank-account       agência e conta com dígito verificador em Python (capibr.bank_account)
  python/banks            capibr-banks              participantes do STR (bancos) em Python (capibr.banks)
  python/ibge             capibr-ibge               estados e municípios do IBGE em Python (capibr.ibge)
  python/ncm              capibr-ncm                Nomenclatura Comum do Mercosul (NCM) em Python (capibr.ncm)
  python/cfop             capibr-cfop               Tabela de CFOP da NF-e em Python (capibr.cfop)
  python/fake-data        capibr-fake-data          dados de teste coerentes e repetíveis em Python (capibr.fake_data)
  python/scripts          mutation.sh               o gate de mutação dos pacotes Python
  java/pom.xml            capibr-java-parent        build Maven comum dos pacotes Java (não é publicado)
  java/core               capibr-core               base comum em Java (io.github.capibr.core)
  java/cpf                capibr-cpf                CPF em Java (io.github.capibr.cpf)
  java/cnpj               capibr-cnpj               CNPJ (numérico e alfanumérico) em Java (io.github.capibr.cnpj)
  java/pix                capibr-pix                chaves PIX em Java (io.github.capibr.pix)
  java/ie                 capibr-ie                 Inscrição Estadual dos 27 estados em Java (io.github.capibr.ie)
  java/cnh                capibr-cnh                número de registro da CNH em Java (io.github.capibr.cnh)
  java/renavam            capibr-renavam            RENAVAM em Java (io.github.capibr.renavam)
  java/license-plate      capibr-license-plate      placas (Mercosul e padrão antigo) em Java (io.github.capibr.licenseplate)
  java/pis                capibr-pis                PIS/PASEP/NIT em Java (io.github.capibr.pis)
  java/cns                capibr-cns                CNS (cartão do SUS) em Java (io.github.capibr.cns)
  java/titulo-eleitor     capibr-titulo-eleitor     título de eleitor em Java (io.github.capibr.tituloeleitor)
  java/certidao           capibr-certidao           matrícula das certidões do registro civil em Java (io.github.capibr.certidao)
  java/payment-card       capibr-payment-card       número de cartão de pagamento (Luhn) em Java (io.github.capibr.paymentcard)
  java/cep                capibr-cep                CEP em Java (io.github.capibr.cep)
  java/boleto             capibr-boleto             boletos (linha digitável e código de barras) em Java (io.github.capibr.boleto)
  java/pix-copia-e-cola   capibr-pix-copia-e-cola   Pix copia e cola (BR Code) em Java (io.github.capibr.pixcopiaecola)
  java/chave-nfe          capibr-chave-nfe          chave de acesso da NF-e e afins em Java (io.github.capibr.chavenfe)
  java/holidays           capibr-holidays           feriados nacionais e estaduais em Java (io.github.capibr.holidays)
  java/business-days      capibr-business-days      dias úteis em Java (io.github.capibr.businessdays)
  java/number-to-words    capibr-number-to-words    números, reais e ordinais por extenso em Java (io.github.capibr.numbertowords)
  java/ddd                capibr-ddd                códigos DDD da Anatel em Java (io.github.capibr.ddd)
  java/phone              capibr-phone              telefones pelas regras da Anatel em Java (io.github.capibr.phone)
  java/rg                 capibr-rg                 RG e CIN em Java (io.github.capibr.rg)
  java/bank-account       capibr-bank-account       agência e conta com dígito verificador em Java (io.github.capibr.bankaccount)
  java/banks              capibr-banks              participantes do STR (bancos) em Java (io.github.capibr.banks)
  java/ibge               capibr-ibge               estados e municípios do IBGE em Java (io.github.capibr.ibge)
  java/ncm                capibr-ncm                Nomenclatura Comum do Mercosul (NCM) em Java (io.github.capibr.ncm)
  java/cfop               capibr-cfop               Tabela de CFOP da NF-e em Java (io.github.capibr.cfop)
  java/fake-data          capibr-fake-data          dados de teste coerentes e repetíveis em Java (io.github.capibr.fakedata)
  java/scripts            GenerateTables.java       gera as tabelas Java de holidays, ddd e phone
spec/
  cpf.json                                          casos do CPF, lidos por todas as linguagens
  cnpj.json                                         casos do CNPJ
  pix.json                                          casos das chaves PIX
  ie.json                                           casos da IE, com o estado de cada um
  cnh.json                                          casos da CNH
  renavam.json                                      casos do RENAVAM
  license-plate.json                                casos das placas
  pis.json                                          casos do PIS/PASEP
  cns.json                                          casos do CNS
  titulo-eleitor.json                               casos do título de eleitor
  certidao.json                                     casos da matrícula das certidões
  payment-card.json                                 casos do cartão de pagamento
  cep.json                                          casos do CEP
  boleto.json                                       casos do boleto
  pix-copia-e-cola.json                             casos do Pix copia e cola
  chave-nfe.json                                    casos da chave de acesso
  holidays.json                                     feriados esperados por ano e UF
  business-days.json                                casos dos dias úteis
  number-to-words.json                              casos dos números por extenso
  ddd.json                                          casos dos códigos DDD
  phone.json                                        casos do telefone
  rg.json                                           casos do RG e da CIN
  bank-account.json                                 casos de agência e conta
  banks.json                                        casos de busca por código e por ISPB
  ibge.json                                         casos de UFs e municípios do IBGE
  ncm.json                                          casos da NCM (consulta, capítulo, busca e vigência)
  cfop.json                                         casos do CFOP (consulta, vigência e busca)
  fake-data.json                                    listas, sequência da semente e saídas esperadas
  faker.json                                        métodos das integrações com o Faker e chamadas a conferir
  schema/                                           formato dos arquivos da spec (document.schema.json e
                                                    um <pacote>.schema.json para os pacotes acima que
                                                    respondem mais do que validate()) e a lista de motivos
scripts/
  ci-select.js                                      escolhe os jobs do CI de cada mudança (testes em
                                                    ci-select.test.js)
  data/                                             geradores das tabelas embutidas a partir dos arquivos
                                                    oficiais: banks.mjs (com banks/ParticipantesSTR.csv),
                                                    ibge/generate.py (com o relatório da DTB 2025),
                                                    ncm.mjs e cfop.py (que recebem o arquivo oficial)
```

## Antes de abrir o pull request

Rode os gates dos pacotes que você mexeu. Uma mudança no `core` roda também os gates de todos os
pacotes que dependem dele.

```sh
# Na raiz (vale para todos os workspaces JS)
npm run format:check   # Prettier; npm run format corrige
npm run build
npm run test:coverage  # Vitest, cobertura de 100%
npm run typecheck
npm run test:parity
npm run lint
npm run test:mutation  # Stryker

# Em cada packages/php/<pacote>
composer test          # Pest com cobertura de 100% (precisa de pcov ou Xdebug)
composer analyse       # PHPStan nível 9
composer format:check  # php-cs-fixer
composer test:parity
composer test:mutation # Infection, MSI 100%

# Em cada packages/python/<pacote>
ruff format --check .           # ruff format corrige
python -m pytest --cov          # pytest com cobertura de 100% de linhas e branches
mypy                            # modo strict
python -m pytest tests/test_parity.py
ruff check .
bash ../scripts/mutation.sh     # mutmut, todos os mutantes mortos

# Em packages/java (troque <pacote> pelo módulo, como cpf ou titulo-eleitor; -am constrói
# junto o core e os irmãos de que ele depende, como o cpf e o cnpj do pix)
mvn -pl <pacote> -am install    # JUnit com cobertura de 100% (JaCoCo); no JDK 21+ também
                                # Error Prone e o google-java-format (mvn spotless:apply corrige)
mvn -pl <pacote> test -Dtest=ParityTest -Djacoco.skip=true
mvn -pl <pacote> org.pitest:pitest-maven:mutationCoverage  # PIT, todos os mutantes mortos
```

Sem pcov nem Xdebug na sua máquina, rode `vendor/bin/pest` sem cobertura; o CI roda a cobertura
e o Infection.

## Regras do repositório

1. **As linguagens se comportam igual.** Uma mudança em `packages/js/<pacote>` vai para
   `packages/php/<pacote>` no mesmo pull request, e para `packages/python/<pacote>` e
   `packages/java/<pacote>` quando o pacote existe nessas linguagens (hoje, todos, menos a `cli`,
   só em JavaScript, e o `faker`, só em JavaScript e PHP).
2. **A spec é a fonte da verdade.** Um caso novo entra em `spec/<documento>.json`, nunca nos
   testes de uma linguagem só. Nunca remova um caso da spec para um pacote passar: corrija o
   comportamento.
3. **Cobertura de 100%** em linhas, branches, funções e statements. Não baixe limite nem exclua
   arquivo: escreva o código de forma que todo caminho seja alcançável por um teste.
4. **Testes de mutação**: Stryker quebra abaixo de 90 (hoje todos os pacotes estão em 100; mantenha
   assim) e Infection exige MSI 100; no Python o mutmut e no Java o PIT exigem todos os mutantes
   mortos. Os testes PHP não usam datasets do Pest (`->with(...)`): o Pest escreve cada dataset
   como uma suíte JUnit própria e põe o valor no nome do teste, o que já fez o Infection parar sem
   rodar mutantes e quebrou o XML de cobertura com caracteres de controle. Percorra os casos num
   laço dentro do teste.
5. **Tipos e estilo**: TypeScript `strict`; PHPStan nível 9 sem `ignoreErrors`; PSR-12;
   Prettier com 4 espaços, aspas simples e 100 colunas.
6. **Sem travessão** (o caractere de U+2014) em nenhum arquivo: use vírgula, dois-pontos ou
   parênteses. O CI confere.
7. **Idioma**: o código é escrito em inglês (nomes de variáveis, funções, classes, arquivos e
   testes, e as mensagens de commit); os comentários do código são em português do Brasil
   (comentários de linha e de bloco, JSDoc/TSDoc, PHPDoc, docstrings do Python e Javadoc). O
   `AGENTS.md` fica em inglês; os READMEs e os documentos para quem usa os pacotes, em
   português. As mensagens de erro e os códigos de motivo que os testes e a spec conferem são
   comportamento, não comentário: só mudam em todas as linguagens ao mesmo tempo.
8. **Dependências**: um pacote de documento depende só do `core`. As exceções são os pacotes que se
   apoiam em outros: o `pix` e a `chave-nfe` dependem também do `cpf` e do `cnpj`, o
   `pix-copia-e-cola` do `pix`, o `phone` do `ddd` e o `rg` do `cpf`; o `fake-data`, que monta os
   registros com os documentos dos outros pacotes, depende de todos os que gera (`payment-card`,
   `cep`, `cnh`, `cnpj`, `cns`, `cpf`, `ddd`, `ie`, `pis`, `pix`, `license-plate`, `renavam`, `rg`,
   `phone` e `titulo-eleitor`); o `faker` depende do `fake-data` e dos pacotes cujos documentos gera
   (`boleto`, `cep`, `chave-nfe`, `cnh`, `cnpj`, `cns`, `bank-account`, `cpf`, `ie`, `pis`, `pix`,
   `license-plate`, `renavam`, `phone` e `titulo-eleitor`), e o próprio Faker não é dependência dele
   (no npm, `@faker-js/faker` vai em `peerDependencies`; no Composer, `fakerphp/faker` vai em
   `require-dev` e `suggest`); o `business-days` depende só do `holidays`, o `ibge` só do `core`
   (pela regra da UF), e o `holidays`, o `number-to-words`, o `banks`, o `ncm` e o `cfop` não
   dependem de nenhum pacote. A `cli` (só em JavaScript) é a linha de comando sobre os outros
   pacotes e depende de todos os pacotes JavaScript menos o `faker`, o `banks`, o `ibge`, o `ncm` e
   o `cfop` (o `fake-data` incluído), então vem por último na lista `workspaces` e na publicação.
   Ferramentas ficam em `devDependencies` e `require-dev`. Em Python, o pacote depende de
   `capibr-core>=0.1.0,<0.2` (mais os mesmos irmãos de cima, como o `capibr-pix` de `capibr-cpf` e
   `capibr-cnpj`; os que não dependem de nenhum pacote, como o `capibr-cfop`, não dependem nem dele)
   e as ferramentas ficam em `[dependency-groups]` no `pyproject.toml`.
9. **Python**: `mypy --strict`, ruff (lint e formatação, aspas duplas como manda a convenção do
   Python) e nomes em snake_case (`is_valid`, `allow_list`, `ReasonCode.BAD_CHECK_DIGIT`), com as
   opções booleanas só por nome (`generate(formatted=True)`).
10. **Java**: Java 17 como mínimo, testado no 17, no 21 e no 25; Error Prone com todo aviso como
    erro e google-java-format no estilo AOSP (4 espaços, 100 colunas), os dois no JDK 21 ou mais
    recente. Coordenadas `io.github.capibr:capibr-<doc>`, pacote e módulo `io.github.capibr.<doc>`
    e dependência só do `capibr-core` (faixa `[0.1.0,0.2)`), mais os irmãos da regra 8 (os que
    não dependem de nenhum pacote, como o `capibr-cfop`, não dependem nem dele). Os nomes
    seguem o TypeScript em camelCase, com os atalhos como métodos estáticos da classe
    (`Cpf.isValid(v)`, `Cpf.generate(true)`) e `null` no papel do valor que não é texto
    (`invalid_format`). O que o TypeScript devolve como `null` numa consulta vem como `Optional`
    (`Boleto.parse(v)`, `Ddd.info(v)`); um objeto de opções vira um record imutável com
    `defaults()` e métodos `with...` (`HolidayOptions.defaults().withUf("SP")`); um texto de uma
    lista fechada vira um enum com `code()` (`BoletoType.COLLECTION`); e as datas são
    `LocalDate`, com a versão que recebe o texto `AAAA-MM-DD`. As tabelas de `holidays`, `ddd` e
    `phone` saem do mesmo JSON do TypeScript por `java scripts/GenerateTables.java` (rodado em
    `packages/java`, seguido de `mvn spotless:apply`).

## Adicionar um documento novo

O CPF é o modelo. Para um documento `<doc>`:

1. **Spec primeiro**: crie `spec/<doc>.json` seguindo o
   [schema](spec/schema/document.schema.json), com casos válidos, um caso por motivo de
   rejeição, os casos de borda do cálculo e, para cada um, `normalized`, `formatted` e `meta`.
   Cite a fonte oficial da regra na issue ou no pull request.
2. **TypeScript**: copie `packages/js/cpf` para `packages/js/<doc>`, troque o nome do pacote e
   implemente a classe (estende `AbstractValidatableDocument`) e os helpers `isValid`,
   `validate`, `format`, `strip` e `generate`.
3. **PHP**: copie `packages/php/cpf` para `packages/php/<doc>`, com a classe e os atalhos
   estáticos `validateValue`, `isValidValue`, `formatValue`, `stripValue` e `generate`.
4. **Python**: copie `packages/python/cpf` para `packages/python/<doc>`, troque o nome em
   `pyproject.toml` (`capibr-<doc>`) e a pasta `src/capibr/<doc>` (com `_` no lugar do hífen:
   `titulo-eleitor` vira `titulo_eleitor`), com a classe e as funções `is_valid`, `validate`,
   `format`, `strip` e `generate`.
5. **Java**: copie `packages/java/cpf` para `packages/java/<doc>`, troque o `artifactId`
   (`capibr-<doc>`), o pacote e o módulo (`io.github.capibr.<doc>`, sem hífen: `titulo-eleitor`
   vira `tituloeleitor`) e acrescente o módulo no `packages/java/pom.xml`, com a classe e os
   métodos estáticos `validate`, `isValid`, `format`, `strip` e `generate`.
6. **Testes**: o teste de paridade lê a spec; os testes de unidade cobrem o resto até 100% de
   cobertura e de mutação.
7. **Repositório**: o pacote entra no `release-please-config.json` e no
   `.release-please-manifest.json` (um componente por linguagem: `<doc>`, `php-<doc>`, `py-<doc>`
   e `java-<doc>`, este com o `pom.xml` e o `README.md` em `extra-files`), no
   `.github/dependabot.yml` (os diretórios do Composer e do pip; o Dependabot já lê todos os
   módulos de `packages/java`), no
   escopo do `commitlint.config.js`, na tabela do README, no `packages/java/pom.xml` (o
   `<module>`) e na lista `workspaces` do `package.json` da raiz, depois dos pacotes de que ele
   depende (a ordem da lista é a ordem do build e a da publicação no npm). Nem o CI nem o
   `.github/workflows/release.yml` precisam de mudança: o CI acha o pacote e as dependências dele
   pelo manifesto (veja "O que o CI roda") e o `release.yml` publica os caminhos que o
   `scripts/release-plan.js` lê do `release-please-config.json`.
   O pacote PHP leva o `.gitattributes` do `cpf` (o que fica fora do zip do Packagist) e ganha o
   seu espelho `capibr/php-<doc>`, cadastrado no Packagist (veja "PHP no Packagist").

## O que o CI roda

Para economizar minutos do GitHub Actions, o CI roda só o que uma mudança pode quebrar. O job
`select` do `.github/workflows/ci.yml` roda o `scripts/ci-select.js` (testado pelo
`scripts/ci-select.test.js`, que o mesmo job roda antes) e monta as matrizes de JS, PHP, Python
e Java.

- **Pull request**: só os pacotes afetados, em todas as versões de cada linguagem (Node 22, 24
  e 26; PHP 8.3, 8.4 e 8.5; Python 3.10 a 3.14; Java 17, 21 e 25). Um pacote é afetado quando
  muda um arquivo da pasta dele, o `spec/<pacote>.json`, o schema que esse arquivo cita em
  `$schema` ou um pacote de que ele depende, direta ou indiretamente, segundo o `package.json`, o
  `composer.json`, o `pyproject.toml` ou o `pom.xml`. Uma mudança no `core` roda todos os pacotes
  daquela linguagem que dependem dele; uma no `cpf` roda `cpf`, `pix`, `pix-copia-e-cola`,
  `chave-nfe`, `rg` e `fake-data` (e também `faker` e `cli` em TypeScript e `faker-provider` em
  PHP). Um arquivo da spec vale para todas as linguagens que o leem (o `spec/faker.json` roda o
  `faker` e o `faker-provider`), e as tabelas JSON de `packages/js/<pacote>/scripts/`
  (`holidays`, `ddd` e `phone`) rodam o pacote em todas as linguagens, porque os testes de
  Python e de Java comparam as tabelas geradas com elas. Os geradores e as fontes oficiais de
  `scripts/data/` também: `scripts/data/<pacote>.*` e `scripts/data/<pacote>/` (`banks.mjs` e
  `banks/`, `ibge/`, `ncm.mjs`, `cfop.py`) rodam o pacote em todas as linguagens, porque escrevem
  as tabelas de cada uma; um nome em `scripts/data/` que não é pacote roda tudo.
- **Arquivos compartilhados**: o próprio `ci.yml`, o resto da pasta `scripts/` e o
  `spec/schema/reasons.json` rodam tudo; o `package.json` e o `package-lock.json` da raiz, o
  `eslint.config.js`, o `.nvmrc` e as configurações de TypeScript, Vitest ou Stryker da raiz
  rodam todos os pacotes JS; o `packages/python/scripts/`, todos os de Python; o
  `packages/java/pom.xml` (o POM pai), o `packages/java/.mvn/` e o `packages/java/scripts/`,
  todos os de Java. Um arquivo que o script não conhece roda tudo, por segurança.
- **Só documentação**: Markdown (em qualquer pasta), `LICENSE`, `.mnema/`, `.claude/`, os
  modelos de issue, o `CODEOWNERS`, o `FUNDING.yml`, o `dependabot.yml`, os outros workflows, os
  arquivos do Release Please, o `commitlint.config.js` e as configurações do Prettier e do editor
  não rodam nenhum pacote. O Prettier (com a checagem de travessão) e
  o commitlint rodam em todo pull request.
- **Push na `main`**: todos os pacotes, numa versão só por linguagem (Node 24, PHP 8.4, Python 3.13,
  Java 21), e os testes de mutação só dos pacotes que o push afetou. Uma execução manual (**Run
  workflow**) roda todos os pacotes, com mutação, numa versão só ou em todas (opção `all-versions`).
- Typecheck, lint, paridade, PHPStan, mypy, ruff, Error Prone, google-java-format e os testes de
  mutação (Stryker, Infection, mutmut e PIT) rodam só na versão principal; o php-cs-fixer roda no
  PHP 8.3, a menor versão suportada.
- O check **CI result** resume tudo: passa quando cada job escolhido passou ou não precisou
  rodar, e falha quando o `select` ou o Prettier não passou ou algum job falhou ou foi
  cancelado. É ele que a proteção da `main` deve exigir, não os jobs de cada pacote, cujos nomes
  mudam conforme a seleção.

## Commits e pull requests

- Commits e títulos de pull request seguem
  [Conventional Commits](https://www.conventionalcommits.org/pt-br/), em inglês, com um escopo da
  lista em `commitlint.config.js`: `core`, `cpf`, `cnpj`, `pix`, `ie`, `cnh`, `renavam`,
  `license-plate`, `pis`, `cns`, `titulo-eleitor`, `certidao`, `payment-card`, `cep`, `boleto`,
  `pix-copia-e-cola`, `chave-nfe`, `holidays`, `business-days`, `number-to-words`, `ddd`, `phone`,
  `rg`, `bank-account`, `banks`, `ibge`, `ncm`, `cfop`, `fake-data`, `faker`, `faker-provider`,
  `cli`, `js`, `php`, `python`, `java`, `ci`, `deps`, `docs` ou `spec`. Exemplos: `feat(cpf): ...`,
  `fix(core): ...`, `docs: ...`.
- O merge é sempre squash, então o título do pull request vira o commit na `main` e decide a
  próxima versão: `feat` sobe a versão, `fix` e `perf` também; `docs`, `test`, `ci` e `chore`
  não geram versão. Uma mudança que quebra a API leva `!` (`feat(cpf)!: ...`).
- O pull request de release do Release Please se chama `chore: release main`, sem escopo, e assim
  passa no commitlint quando é aberto com o token do GitHub App (veja "Publicação").
- Crie o branch a partir da `main` com um nome que diga o que é (`feat/cnpj`).
- Preencha o modelo do pull request, incluindo se um agente de IA ajudou a escrever a mudança.

## Publicação

O roteiro do lançamento (a virada dos repositórios para públicos, as configurações da organização,
do repositório e de cada registro, e a primeira publicação, passo a passo e em ordem) está em
[docs/lancamento.md](docs/lancamento.md).

As versões saem pelo [Release Please](https://github.com/googleapis/release-please)
(`.github/workflows/release.yml`):

1. A cada push na `main`, o Release Please lê os commits e mantém **um pull request de release
   só, para todos os pacotes** (`chore: release main`), com a versão nova e o CHANGELOG de cada
   pacote que muda e, nos pacotes JavaScript, as faixas `^` das dependências entre eles e o
   `package-lock.json`. Cada pacote continua com a própria versão.
2. Ao fazer o merge desse pull request, o workflow `Release` cria, numa execução só, a tag e o
   release no GitHub de cada pacote lançado e publica todos eles. A tag leva o nome do pacote:
   `<pacote>-v0.1.1` para os pacotes JavaScript (`cpf-v0.1.1`), `php-<pacote>-v0.1.1` para
   os de PHP (`php-cpf-v0.1.1`), `py-<pacote>-v0.1.1` para os de Python (`py-cpf-v0.1.1`) e
   `java-<pacote>-v0.1.1` para os de Java (`java-cpf-v0.1.1`). A lista completa está no
   `release-please-config.json`.
3. Para os pacotes JavaScript lançados, o job `publish-npm` publica no npm com
   `npm publish --access public`, na ordem da lista `workspaces` do `package.json` da raiz (o
   `core` primeiro), por **trusted publishing**: o npm confia no workflow por OIDC e
   **não existe `NPM_TOKEN`** no repositório. A proveniência sai sozinha com o trusted publishing
   quando o repositório é público; o `--provenance` não é passado porque o npm recusa a
   publicação com ele a partir de um repositório privado.

Os READMEs dos pacotes JavaScript, PHP e Python são também a página do pacote no npm, no
Packagist e no PyPI, onde um link relativo quebra; por isso eles apontam para os irmãos, a licença
e os outros arquivos pela URL absoluta no GitHub. Os de Java, lidos só no GitHub, usam links
relativos.

Os CHANGELOGs (`packages/*/*/CHANGELOG.md`) ficam no `.prettierignore`: o Release Please os
escreve com o markdown dele (listas com `*`, duas linhas em branco antes de cada seção), e o
Prettier, se os reescrevesse, faria o job Prettier falhar no pull request de release e na `main`
depois do merge dele. Não os formate à mão.

**Token do Release Please (opcional)**: um pull request aberto com o `GITHUB_TOKEN` não dispara
nenhum workflow, então o CI não roda no pull request de release e o check `CI result` nunca
chega nele. Para o CI rodar, crie um GitHub App na organização `capibr` com as permissões
Contents e Pull requests em leitura e escrita, instale-o no `capibr/br` e defina a variável de
repositório `RELEASE_APP_CLIENT_ID` (o Client ID do App) e o segredo `RELEASE_APP_PRIVATE_KEY` (a
chave privada dele). Com os dois, o job `release-please` abre o pull request com o token do App;
sem eles, segue com o `GITHUB_TOKEN`, como antes. O mesmo App escreve nos espelhos PHP (veja "PHP
no Packagist").

Antes de 1.0, uma mudança que quebra a API sobe a versão menor (0.1.x para 0.2.0) e `feat` e
`fix` sobem só a versão de correção, para que `^0.1` continue valendo entre os pacotes.

### O pull request do lançamento

O primeiro pull request para a `main`, o do branch `integration/batch-2027-01` com todos os
pacotes, tem regras próprias:

1. **Squash com título `feat:`**: o merge é squash, com um título como
   `feat: add the 2027-01 batch of packages`, e a descrição do pull request leva este bloco:

    ```text
    BEGIN_COMMIT_OVERRIDE
    feat: add the 2027-01 batch of packages
    END_COMMIT_OVERRIDE
    ```

    O GitHub põe na mensagem do squash a lista de todos os commits do branch, e o Release Please
    leria cada um deles: alguns têm escopos antigos e ao menos um conta como mudança que quebra,
    o que levaria todos os pacotes a 0.2.0. Com o bloco, ele lê só a linha de dentro, e cada
    pacote sai em 0.1.1.

2. **Um pull request de release, um merge**: depois do merge, o Release Please abre um pull
   request só, `chore: release main`, com os 119 pacotes (JavaScript, PHP, Python e Java) em
   0.1.1. Espere o CI passar nele e faça o merge (squash, como sempre). A execução do `Release`
   que esse merge dispara cria as 119 tags e os 119 releases e publica tudo: npm na ordem dos
   `workspaces` (`core` primeiro), PyPI, Maven Central num reactor só (cada pacote compila contra
   o `core` do próprio reactor) e os espelhos PHP. Não há ordem de merge a seguir.

### Quando uma publicação falha

Abra a execução do `Release` em **Actions** e use **Re-run failed jobs**. A execução pode ser
repetida quantas vezes for preciso:

- Se o job **Release Please** parou no meio da criação dos releases (um limite de requisições do
  GitHub, por exemplo), a nova tentativa cria só os que faltam e publica todos os pacotes do
  release, inclusive os da primeira tentativa: o `scripts/release-plan.js` junta os releases
  criados agora com os pacotes cuja tag da versão atual aponta para o commit da execução. Se ele
  falhar de novo com "Duplicate release tag", rode outra vez: os releases já existem todos e a
  tentativa seguinte passa.
- Cada job de publicação pula a versão que o registro já tem: o `publish-npm` pergunta ao npm
  por `<pacote>@<versão>` antes de cada `npm publish`, o `publish-pypi` envia com
  `skip-existing` e o `publish-maven` passa `ignorePublishedComponents` ao plugin do Central
  Portal, que deixa de fora do deployment os módulos já publicados. O `split-php` só empurra de
  novo o que já está no espelho.
- Para publicar depois o que ficou de fora (um registro ligado depois do merge, por exemplo),
  rode o workflow `Release` à mão a partir de uma das tags do release: **Run workflow**, **Use
  workflow from**, a tag `core-v0.1.1`, por exemplo. O commit é o do release, então sai
  exatamente o código lançado, e só o que falta em cada registro. Se um ambiente (`pypi`,
  `maven-central`) só aceita a `main`, libere nele também as tags `*-v*`.

### Passos do mantenedor (uma vez por pacote)

O trusted publishing é configurado no npm, não aqui. Para cada pacote (`@capibr/core`,
`@capibr/cpf`, `@capibr/cnpj`, `@capibr/pix`, `@capibr/ie`, `@capibr/cnh`, `@capibr/renavam`,
`@capibr/license-plate`, `@capibr/pis`, `@capibr/cns`, `@capibr/titulo-eleitor`,
`@capibr/certidao`, `@capibr/payment-card`, `@capibr/cep`, `@capibr/boleto`,
`@capibr/pix-copia-e-cola`, `@capibr/chave-nfe`, `@capibr/holidays`, `@capibr/business-days`,
`@capibr/number-to-words`, `@capibr/ddd`, `@capibr/phone`, `@capibr/rg`, `@capibr/bank-account`,
`@capibr/banks`, `@capibr/ibge`, `@capibr/ncm`, `@capibr/cfop`, `@capibr/fake-data`,
`@capibr/faker` e `@capibr/cli`):

1. **Primeira publicação**: o npm só deixa configurar o trusted publisher num pacote que já
   existe. Se o pacote ainda não está no npm, publique a versão 0.1.0 à mão, com a sua conta
   (2FA ativo) e a partir da `main`:

    ```sh
    npm run build
    (cd packages/js/core && npm publish --access public)
    (cd packages/js/cpf && npm publish --access public)
    (cd packages/js/cnpj && npm publish --access public)
    (cd packages/js/pix && npm publish --access public)
    (cd packages/js/ie && npm publish --access public)
    (cd packages/js/cnh && npm publish --access public)
    (cd packages/js/renavam && npm publish --access public)
    (cd packages/js/license-plate && npm publish --access public)
    (cd packages/js/pis && npm publish --access public)
    (cd packages/js/cns && npm publish --access public)
    (cd packages/js/titulo-eleitor && npm publish --access public)
    (cd packages/js/certidao && npm publish --access public)
    (cd packages/js/payment-card && npm publish --access public)
    (cd packages/js/cep && npm publish --access public)
    (cd packages/js/boleto && npm publish --access public)
    (cd packages/js/pix-copia-e-cola && npm publish --access public)
    (cd packages/js/chave-nfe && npm publish --access public)
    (cd packages/js/holidays && npm publish --access public)
    (cd packages/js/business-days && npm publish --access public)
    (cd packages/js/number-to-words && npm publish --access public)
    (cd packages/js/ddd && npm publish --access public)
    (cd packages/js/phone && npm publish --access public)
    (cd packages/js/rg && npm publish --access public)
    (cd packages/js/bank-account && npm publish --access public)
    (cd packages/js/banks && npm publish --access public)
    (cd packages/js/ibge && npm publish --access public)
    (cd packages/js/ncm && npm publish --access public)
    (cd packages/js/cfop && npm publish --access public)
    (cd packages/js/fake-data && npm publish --access public)
    (cd packages/js/faker && npm publish --access public)
    (cd packages/js/cli && npm publish --access public)
    ```

2. **Trusted publisher**: em npmjs.com, abra o pacote, **Settings**, **Trusted publishing**,
   escolha **GitHub Actions** e preencha: organização `capibr`, repositório `br`, workflow
   `release.yml`, ambiente em branco.
3. **Feche a porta dos tokens**: na mesma página, em **Publishing access**, marque a opção que
   exige 2FA e não aceita tokens. Daí em diante só o workflow publica.

Sem o passo 2, o job `publish-npm` falha com erro 404 ao publicar.

### Python no PyPI

Os pacotes Python (`capibr-core`, `capibr-cpf`, `capibr-cnpj` e os demais da pasta
`packages/python`) saem pelo job `publish-pypi`, com
**trusted publishing** do PyPI: sem token, o PyPI confia no workflow por OIDC. O job fica
desligado até o mantenedor fazer, uma vez:

1. **Publicador pendente**: em pypi.org, **Your projects**, **Publishing**, **Add a new pending
   publisher**, para cada pacote: nome do projeto (`capibr-core`, `capibr-cpf`, `capibr-cnpj` e
   assim por diante, um por pasta de `packages/python`),
   dono `capibr`, repositório `br`, workflow `release.yml`, ambiente `pypi`. O PyPI aceita o
   publicador antes de o projeto existir, então não é preciso publicar nada à mão.
2. **Ambiente**: em GitHub, **Settings**, **Environments**, crie o ambiente `pypi` (pode exigir
   aprovação de quem revisa antes de publicar).
3. **Ligar o job**: em **Settings**, **Secrets and variables**, **Actions**, **Variables**, crie
   a variável `PYPI_PUBLISH` com o valor `true`.

Com isso, o merge do pull request de release constrói com `python -m build` cada pacote Python
lançado (tag `py-<pacote>-v*`) e publica todos no PyPI.

### Java no Maven Central

Os pacotes Java (`io.github.capibr:capibr-core`, `capibr-cpf`, `capibr-cnpj` e os demais) saem pelo
job `publish-maven`, que assina os arquivos com GPG e os envia pelo Central Portal da Sonatype. O
pull request de release atualiza a versão do `pom.xml` de cada pacote Java lançado (tag
`java-<pacote>-v*`). O job fica desligado até o mantenedor fazer, uma vez:

1. **Conta e namespace**: em [central.sonatype.com](https://central.sonatype.com), entre com a
   conta do GitHub e, em **Namespaces**, registre `io.github.capibr`. O Portal pede um
   repositório público temporário na organização `capibr` com o nome que ele indicar, para provar
   que a organização é sua; depois da verificação o repositório pode ser apagado.
2. **Token do Portal**: em **View Account**, **Generate User Token**. O token tem um usuário e
   uma senha próprios (não são os da sua conta).
3. **Chave de assinatura**: crie uma chave GPG só para o projeto
   (`gpg --quick-gen-key "Capibr <...>" rsa4096 sign 2y`, com senha), publique a parte pública
   num servidor de chaves (`gpg --keyserver keys.openpgp.org --send-keys <id>`; o Maven Central
   confere a assinatura por lá) e exporte a parte privada
   (`gpg --armor --export-secret-keys <id>`).
4. **Ambiente e segredos**: em GitHub, **Settings**, **Environments**, crie o ambiente
   `maven-central` (pode exigir aprovação antes de publicar) e, nele, os segredos
   `MAVEN_CENTRAL_USERNAME` e `MAVEN_CENTRAL_PASSWORD` (o token do passo 2),
   `MAVEN_GPG_PRIVATE_KEY` (a chave exportada no passo 3) e `MAVEN_GPG_PASSPHRASE` (a senha dela).
5. **Ligar o job**: em **Settings**, **Secrets and variables**, **Actions**, **Variables**, crie
   a variável `MAVEN_PUBLISH` com o valor `true`.

Com isso, o merge do pull request de release roda os gates de novo nos pacotes Java lançados,
gera os jars de código-fonte e de Javadoc, assina tudo e publica todos no Maven Central num
deployment só. O POM publicado não
aponta para o `capibr-java-parent`, que nunca é publicado: o `flatten-maven-plugin` escreve nele
os dados herdados.

### PHP no Packagist

O Packagist lê um pacote a partir de um repositório com o `composer.json` na raiz, e aqui os
pacotes PHP ficam em `packages/php/<pacote>`. Por isso cada pacote PHP (`capibr/core`,
`capibr/cpf` e os demais) tem um espelho só de leitura, `capibr/php-<pacote>` (`capibr/php-cpf`,
por exemplo), que o job `split-php` do `release.yml` atualiza: no merge do pull request de
release, para cada pacote PHP lançado (tag `php-<pacote>-v*`), ele copia o histórico de
`packages/php/<pacote>` com
`git subtree split` para a `main` do espelho e cria nele a tag `v<versão>`, que é a que o
Packagist lê. O `.gitattributes` de cada pacote marca `tests/`, `scripts/` e as configurações das
ferramentas como `export-ignore`, então o zip que o Composer baixa traz só `src/`,
`composer.json`, `README.md` e `LICENSE`. Nada se muda direto nos espelhos: tudo passa por este
repositório. O job fica desligado até o mantenedor fazer, uma vez:

1. **Espelhos**: crie na organização `capibr` um repositório público e vazio para cada pacote
   PHP, com o nome `php-` mais o nome da pasta em `packages/php` (`php-core`, `php-cpf`, e assim
   por diante, até `php-faker-provider`).
2. **GitHub App**: instale nos espelhos o mesmo GitHub App do Release Please (veja "Token do
   Release Please" em "Publicação"), com Contents em leitura e escrita. O job usa a variável
   `RELEASE_APP_CLIENT_ID` e o segredo `RELEASE_APP_PRIVATE_KEY`.
3. **Ligar o job**: em **Settings**, **Secrets and variables**, **Actions**, **Variables**, crie
   a variável `PHP_SPLIT` com o valor `true`, antes do merge do pull request de release. Um
   pacote lançado com o job desligado chega ao espelho numa execução manual do `Release` a
   partir de uma das tags do release (veja "Quando uma publicação falha") ou no lançamento
   seguinte dele.
4. **Packagist**: depois do primeiro push de cada espelho, em packagist.org, **Submit**, informe
   `https://github.com/capibr/php-<pacote>`. Com a conta do Packagist ligada ao GitHub, ele se
   atualiza sozinho a cada tag nova.

As tags `php-<pacote>-v*` deste repositório marcam as versões de qualquer forma, e antes do
Packagist os pacotes PHP podem ser usados por um repositório `path` ou `vcs` no Composer.
