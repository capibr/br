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

| Linguagem  | Requisitos                                                          |
| ---------- | ------------------------------------------------------------------- |
| TypeScript | Node.js 22 ou mais recente (o `.nvmrc` aponta a versão do CI) e npm |
| PHP        | PHP 8.3 ou mais recente, Composer e pcov ou Xdebug para cobertura   |
| Python     | Python 3.10 ou mais recente e pip 25.1 ou mais recente              |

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
(cd packages/php/placa && composer install)
(cd packages/php/pis && composer install)
(cd packages/php/cns && composer install)
(cd packages/php/titulo-eleitor && composer install)
(cd packages/php/certidao && composer install)
(cd packages/php/cartao && composer install)
(cd packages/php/cep && composer install)
(cd packages/php/boleto && composer install)
(cd packages/php/pix-copia-e-cola && composer install)
(cd packages/php/chave-nfe && composer install)
(cd packages/php/feriados && composer install)
(cd packages/php/dias-uteis && composer install)
(cd packages/php/extenso && composer install)
(cd packages/php/ddd && composer install)
(cd packages/php/telefone && composer install)
(cd packages/php/rg && composer install)
(cd packages/php/conta-bancaria && composer install)
(cd packages/php/gerador && composer install)
(cd packages/php/faker-provider && composer install)

# Python: um ambiente virtual; os pacotes irmãos vêm deste repositório, o core primeiro
python -m venv .venv && . .venv/bin/activate
python -m pip install --upgrade 'pip>=25.1'
python -m pip install -e packages/python/core -e packages/python/cpf -e packages/python/cnpj \
    -e packages/python/pix -e packages/python/ie -e packages/python/cnh \
    -e packages/python/renavam -e packages/python/placa -e packages/python/pis \
    -e packages/python/cns -e packages/python/titulo-eleitor -e packages/python/certidao \
    -e packages/python/cartao -e packages/python/cep -e packages/python/boleto \
    -e packages/python/pix-copia-e-cola -e packages/python/chave-nfe -e packages/python/feriados \
    -e packages/python/dias-uteis -e packages/python/extenso -e packages/python/ddd \
    -e packages/python/telefone -e packages/python/rg -e packages/python/conta-bancaria \
    -e packages/python/gerador
(cd packages/python/core && python -m pip install --group dev)
```

## Estrutura

```text
packages/
  js/core               @capibr/core              base comum em TypeScript
  js/cpf                @capibr/cpf               CPF em TypeScript
  js/cnpj               @capibr/cnpj              CNPJ (numérico e alfanumérico) em TypeScript
  js/pix                @capibr/pix               chaves PIX em TypeScript
  js/ie                 @capibr/ie                Inscrição Estadual em TypeScript
  js/cnh                @capibr/cnh               número de registro da CNH em TypeScript
  js/renavam            @capibr/renavam           RENAVAM em TypeScript
  js/placa              @capibr/placa             placas (Mercosul e padrão antigo) em TypeScript
  js/pis                @capibr/pis               PIS/PASEP/NIT em TypeScript
  js/cns                @capibr/cns               CNS (cartão do SUS) em TypeScript
  js/titulo-eleitor     @capibr/titulo-eleitor    título de eleitor em TypeScript
  js/certidao           @capibr/certidao          matrícula das certidões do registro civil em TypeScript
  js/cartao             @capibr/cartao            número de cartão de pagamento em TypeScript
  js/cep                @capibr/cep               CEP em TypeScript
  js/boleto             @capibr/boleto            boletos (linha digitável e código de barras) em TypeScript
  js/pix-copia-e-cola   @capibr/pix-copia-e-cola  Pix copia e cola (BR Code) em TypeScript
  js/chave-nfe          @capibr/chave-nfe         chave de acesso da NF-e e afins em TypeScript
  js/feriados           @capibr/feriados          feriados nacionais e estaduais em TypeScript
  js/dias-uteis         @capibr/dias-uteis        dias úteis em TypeScript
  js/extenso            @capibr/extenso           números e valores por extenso em TypeScript
  js/ddd                @capibr/ddd               códigos DDD em TypeScript
  js/telefone           @capibr/telefone          telefones em TypeScript
  js/rg                 @capibr/rg                RG e CIN em TypeScript
  js/conta-bancaria     @capibr/conta-bancaria    agência e conta com dígito em TypeScript
  js/gerador            @capibr/gerador           dados de teste coerentes em TypeScript
  js/faker              @capibr/faker             plugin do Faker (@faker-js/faker) em TypeScript
  js/cli                @capibr/cli               a linha de comando capibr, sobre os pacotes JavaScript
  php/core              capibr/core               base comum em PHP
  php/cpf               capibr/cpf                CPF em PHP
  php/cnpj              capibr/cnpj               CNPJ (numérico e alfanumérico) em PHP
  php/pix               capibr/pix                chaves PIX em PHP
  php/ie                capibr/ie                 Inscrição Estadual em PHP
  php/cnh               capibr/cnh                número de registro da CNH em PHP
  php/renavam           capibr/renavam            RENAVAM em PHP
  php/placa             capibr/placa              placas (Mercosul e padrão antigo) em PHP
  php/pis               capibr/pis                PIS/PASEP/NIT em PHP
  php/cns               capibr/cns                CNS (cartão do SUS) em PHP
  php/titulo-eleitor    capibr/titulo-eleitor     título de eleitor em PHP
  php/certidao          capibr/certidao           matrícula das certidões do registro civil em PHP
  php/cartao            capibr/cartao             número de cartão de pagamento em PHP
  php/cep               capibr/cep                CEP em PHP
  php/boleto            capibr/boleto             boletos (linha digitável e código de barras) em PHP
  php/pix-copia-e-cola  capibr/pix-copia-e-cola   Pix copia e cola (BR Code) em PHP
  php/chave-nfe         capibr/chave-nfe          chave de acesso da NF-e e afins em PHP
  php/feriados          capibr/feriados           feriados nacionais e estaduais em PHP
  php/dias-uteis        capibr/dias-uteis         dias úteis em PHP
  php/extenso           capibr/extenso            números e valores por extenso em PHP
  php/ddd               capibr/ddd                códigos DDD em PHP
  php/telefone          capibr/telefone           telefones em PHP
  php/rg                capibr/rg                 RG e CIN em PHP
  php/conta-bancaria    capibr/conta-bancaria     agência e conta com dígito em PHP
  php/gerador           capibr/gerador            dados de teste coerentes em PHP
  php/faker-provider    capibr/faker-provider     provider do Faker (fakerphp/faker) em PHP
  python/core           capibr-core               base comum em Python (capibr.core)
  python/cpf            capibr-cpf                CPF em Python (capibr.cpf)
  python/cnpj           capibr-cnpj               CNPJ (numérico e alfanumérico) em Python (capibr.cnpj)
  python/pix            capibr-pix                chaves PIX em Python (capibr.pix)
  python/ie             capibr-ie                 Inscrição Estadual em Python (capibr.ie)
  python/cnh            capibr-cnh                número de registro da CNH em Python (capibr.cnh)
  python/renavam        capibr-renavam            RENAVAM em Python (capibr.renavam)
  python/placa          capibr-placa              placas (Mercosul e padrão antigo) em Python (capibr.placa)
  python/pis            capibr-pis                PIS/PASEP/NIT em Python (capibr.pis)
  python/cns            capibr-cns                CNS (cartão do SUS) em Python (capibr.cns)
  python/titulo-eleitor capibr-titulo-eleitor     título de eleitor em Python (capibr.titulo_eleitor)
  python/certidao       capibr-certidao           matrícula das certidões do registro civil em Python (capibr.certidao)
  python/cartao         capibr-cartao             número de cartão de pagamento em Python (capibr.cartao)
  python/cep            capibr-cep                CEP em Python (capibr.cep)
  python/boleto         capibr-boleto             boletos bancários e de arrecadação em Python (capibr.boleto)
  python/pix-copia-e-cola capibr-pix-copia-e-cola   Pix copia e cola (BR Code) em Python (capibr.pix_copia_e_cola)
  python/chave-nfe      capibr-chave-nfe          chave de acesso da NF-e e afins em Python (capibr.chave_nfe)
  python/feriados       capibr-feriados           feriados nacionais e estaduais em Python (capibr.feriados)
  python/dias-uteis     capibr-dias-uteis         dias úteis em Python (capibr.dias_uteis)
  python/extenso        capibr-extenso            números, reais e ordinais por extenso em Python (capibr.extenso)
  python/ddd            capibr-ddd                códigos DDD da Anatel em Python (capibr.ddd)
  python/telefone       capibr-telefone           telefones pelas regras da Anatel em Python (capibr.telefone)
  python/rg             capibr-rg                 RG e CIN em Python (capibr.rg)
  python/conta-bancaria capibr-conta-bancaria     agência e conta com dígito em Python (capibr.conta_bancaria)
  python/gerador        capibr-gerador            dados de teste coerentes, por semente, em Python (capibr.gerador)
  python/scripts        mutation.sh               o gate de mutação dos pacotes Python
spec/
  cpf.json                                        casos do CPF, lidos pelas duas linguagens
  cnpj.json                                       casos do CNPJ
  pix.json                                        casos das chaves PIX
  ie.json                                         casos da IE, com o estado de cada um
  cnh.json                                        casos da CNH
  renavam.json                                    casos do RENAVAM
  placa.json                                      casos das placas
  pis.json                                        casos do PIS/PASEP
  cns.json                                        casos do CNS
  titulo-eleitor.json                             casos do título de eleitor
  certidao.json                                   casos da matrícula das certidões
  cartao.json                                     casos do cartão de pagamento
  cep.json                                        casos do CEP
  boleto.json                                     casos do boleto
  pix-copia-e-cola.json                           casos do Pix copia e cola
  chave-nfe.json                                  casos da chave de acesso
  feriados.json                                   feriados esperados por ano e UF
  dias-uteis.json                                 casos dos dias úteis
  extenso.json                                    casos do extenso
  ddd.json                                        casos dos códigos DDD
  telefone.json                                   casos do telefone
  rg.json                                         casos do RG e da CIN
  conta-bancaria.json                             casos de agência e conta
  gerador.json                                    listas, sequência da semente e saídas do gerador
  faker.json                                      métodos das integrações com o Faker e chamadas a conferir
  schema/                                         formato dos arquivos da spec (document.schema.json e
                                                  um <pacote>.schema.json para os pacotes acima que
                                                  respondem mais do que validate()) e a lista de motivos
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
```

Sem pcov nem Xdebug na sua máquina, rode `vendor/bin/pest` sem cobertura; o CI roda a cobertura
e o Infection.

## Regras do repositório

1. **As linguagens se comportam igual.** Uma mudança em `packages/js/<pacote>` vai para
   `packages/php/<pacote>` no mesmo pull request, e para `packages/python/<pacote>` quando o
   pacote existe em Python (hoje, todos).
2. **A spec é a fonte da verdade.** Um caso novo entra em `spec/<documento>.json`, nunca nos
   testes de uma linguagem só. Nunca remova um caso da spec para um pacote passar: corrija o
   comportamento.
3. **Cobertura de 100%** em linhas, branches, funções e statements. Não baixe limite nem exclua
   arquivo: escreva o código de forma que todo caminho seja alcançável por um teste.
4. **Testes de mutação**: Stryker quebra abaixo de 90 (hoje todos os pacotes estão em 100; mantenha
   assim) e Infection exige MSI 100.
5. **Tipos e estilo**: TypeScript `strict`; PHPStan nível 9 sem `ignoreErrors`; PSR-12;
   Prettier com 4 espaços, aspas simples e 100 colunas.
6. **Sem travessão** (o caractere de U+2014) em nenhum arquivo: use vírgula, dois-pontos ou
   parênteses. O CI confere.
7. **Idioma**: código, comentários e o `AGENTS.md` em inglês; READMEs e documentos para quem
   usa os pacotes em português.
8. **Dependências**: um pacote de documento depende só do `core`. As exceções são os pacotes
   que se apoiam em outros: o `pix` e a `chave-nfe` dependem também do `cpf` e do `cnpj`, o
   `pix-copia-e-cola` do `pix`, o `telefone` do `ddd` e o `rg` do `cpf`; o `gerador`, que monta
   os registros com os documentos dos outros pacotes, depende de todos os que gera (`cartao`,
   `cep`, `cnh`, `cnpj`, `cns`, `cpf`, `ddd`, `ie`, `pis`, `pix`, `placa`, `renavam`, `rg`,
   `telefone` e `titulo-eleitor`); o `faker` depende do `gerador` e dos pacotes cujos documentos
   gera (`boleto`, `cep`, `chave-nfe`, `cnh`, `cnpj`, `cns`, `conta-bancaria`, `cpf`, `ie`, `pis`,
   `pix`, `placa`, `renavam`, `telefone` e `titulo-eleitor`), e o próprio Faker não é dependência
   dele (no npm, `@faker-js/faker` vai em `peerDependencies`; no Composer, `fakerphp/faker` vai em
   `require-dev` e `suggest`); o `dias-uteis` depende só do `feriados`, e o `feriados` e o
   `extenso` não dependem de nenhum pacote. A `cli` (só em JavaScript) é a linha de comando sobre
   os outros pacotes e depende de todos os pacotes JavaScript menos o `faker`, o `gerador`
   incluído, então vem por último na lista `workspaces` e na publicação. Ferramentas
   ficam em `devDependencies` e `require-dev`. Em Python, o pacote depende de
   `capibr-core>=0.1.0,<0.2` (mais os mesmos irmãos de cima, como o `capibr-pix` de
   `capibr-cpf` e `capibr-cnpj`) e as ferramentas ficam em `[dependency-groups]` no
   `pyproject.toml`.
9. **Python**: `mypy --strict`, ruff (lint e formatação, aspas duplas como manda a convenção do
   Python) e nomes em snake_case (`is_valid`, `allow_list`, `ReasonCode.BAD_CHECK_DIGIT`), com as
   opções booleanas só por nome (`generate(formatted=True)`).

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
4. **Python** (quando o documento já tiver a versão em Python): copie `packages/python/cpf` para
   `packages/python/<doc>`, troque o nome em `pyproject.toml` (`capibr-<doc>`) e a pasta
   `src/capibr/<doc>`, com a classe e as funções `is_valid`, `validate`, `format`, `strip` e
   `generate`.
5. **Testes**: o teste de paridade lê a spec; os testes de unidade cobrem o resto até 100% de
   cobertura e de mutação.
6. **Repositório**: o pacote entra no `release-please-config.json`, no `.release-please-manifest.json`, no
   `.github/dependabot.yml` (diretório do Composer e, em Python, do pip), no escopo do `commitlint.config.js`, na
   tabela do README e na lista `workspaces` do `package.json` da raiz, depois dos pacotes de que
   ele depende (a ordem da lista é a ordem do build). O CI não precisa de mudança: ele acha o
   pacote e as dependências dele pelo manifesto (veja "O que o CI roda").

## O que o CI roda

Para economizar minutos do GitHub Actions, o CI roda só o que uma mudança pode quebrar. O job
`select` do `.github/workflows/ci.yml` roda o `scripts/ci-select.js` (testado pelo
`scripts/ci-select.test.js`, que o mesmo job roda antes) e monta as matrizes de JS, PHP e Python.

- **Pull request**: só os pacotes afetados, em todas as versões de cada linguagem (Node 22, 24
  e 26; PHP 8.3, 8.4 e 8.5; Python 3.10 a 3.13). Um pacote é afetado quando muda um arquivo da
  pasta dele, o `spec/<pacote>.json`, o schema que esse arquivo cita em `$schema` ou um pacote
  de que ele depende, direta ou indiretamente, segundo o `package.json`, o `composer.json` ou o
  `pyproject.toml`. Uma mudança no `core` roda todos os pacotes daquela linguagem que dependem
  dele; uma no `cpf` roda `cpf`, `pix`, `pix-copia-e-cola`, `chave-nfe`, `rg` e `gerador`. Um
  arquivo da spec vale para as três linguagens.
- **Arquivos compartilhados**: o próprio `ci.yml`, a pasta `scripts/` e o
  `spec/schema/reasons.json` rodam tudo; o `package.json` e o `package-lock.json` da raiz, o
  `eslint.config.js`, o `.nvmrc` e as configurações de TypeScript, Vitest ou Stryker da raiz
  rodam todos os pacotes JS; o `packages/python/scripts/`, todos os de Python. Um arquivo que o
  script não conhece roda tudo, por segurança.
- **Só documentação**: Markdown (em qualquer pasta), `LICENSE`, `.mnema/`, os modelos de issue,
  os outros workflows, os arquivos do Release Please, o `commitlint.config.js` e as
  configurações do Prettier não rodam nenhum pacote. O Prettier (com a checagem de travessão) e
  o commitlint rodam em todo pull request.
- **Push na `main`**: todos os pacotes, numa versão só por linguagem (Node 24, PHP 8.4, Python
  3.13), e os testes de mutação só dos pacotes que o push afetou. Uma execução manual (**Run
  workflow**) roda todos os pacotes, com mutação, numa versão só ou em todas (opção
  `all-versions`).
- Typecheck, lint, paridade, PHPStan, mypy, ruff e os testes de mutação rodam só na versão
  principal; o php-cs-fixer roda no PHP 8.3, a menor versão suportada.
- O check **CI result** resume tudo: passa quando cada job escolhido passou ou não precisou
  rodar. É ele que a proteção da `main` deve exigir, não os jobs de cada pacote, cujos nomes
  mudam conforme a seleção.

## Commits e pull requests

- Commits e títulos de pull request seguem [Conventional Commits](https://www.conventionalcommits.org/pt-br/)
  com um escopo da lista em `commitlint.config.js`: `core`, `cpf`, `cnpj`, `pix`, `ie`, `cnh`,
  `renavam`, `placa`, `pis`, `cns`, `titulo-eleitor`, `certidao`, `cartao`, `cep`, `boleto`,
  `pix-copia-e-cola`, `chave-nfe`, `feriados`, `dias-uteis`, `extenso`, `ddd`, `telefone`, `rg`,
  `conta-bancaria`, `gerador`, `faker`, `faker-provider`, `cli`, `js`, `php`, `python`, `ci`, `deps`, `docs` ou `spec`. Exemplos: `feat(cpf): ...`, `fix(core): ...`, `docs: ...`.
- O merge é sempre squash, então o título do pull request vira o commit na `main` e decide a
  próxima versão: `feat` sobe a versão, `fix` e `perf` também; `docs`, `test`, `ci` e `chore`
  não geram versão. Uma mudança que quebra a API leva `!` (`feat(cpf)!: ...`).
- Crie o branch a partir da `main` com um nome que diga o que é (`feat/cnpj`).
- Preencha o modelo do pull request, incluindo se um agente de IA ajudou a escrever a mudança.

## Publicação

As versões saem pelo [Release Please](https://github.com/googleapis/release-please)
(`.github/workflows/release.yml`):

1. A cada push na `main`, o Release Please lê os commits e mantém **um pull request de release
   por pacote**, com a versão nova e o CHANGELOG.
2. Ao fazer o merge desse pull request, ele cria a tag e o release no GitHub. A tag leva o nome
   do pacote: `<pacote>-v0.1.1` para os pacotes JavaScript (`cpf-v0.1.1`),
   `php-<pacote>-v0.1.1` para os de PHP (`php-cpf-v0.1.1`) e `py-<pacote>-v0.1.1` para os de
   Python (`py-cpf-v0.1.1`). A lista completa está no
   `release-please-config.json`.
3. Quando a release é de um pacote JavaScript, o job `publish-npm` publica no npm com
   `npm publish --access public --provenance`, por **trusted publishing**: o npm confia no
   workflow por OIDC e **não existe `NPM_TOKEN`** no repositório.

Antes de 1.0, uma mudança que quebra a API sobe a versão menor (0.1.x para 0.2.0) e `feat` e
`fix` sobem só a versão de correção, para que `^0.1` continue valendo entre os pacotes.

### Passos do mantenedor (uma vez por pacote)

O trusted publishing é configurado no npm, não aqui. Para cada pacote (`@capibr/core`,
`@capibr/cpf`, `@capibr/cnpj`, `@capibr/pix`, `@capibr/ie`, `@capibr/cnh`, `@capibr/renavam`,
`@capibr/placa`, `@capibr/pis`, `@capibr/cns`, `@capibr/titulo-eleitor`, `@capibr/certidao`,
`@capibr/cartao`, `@capibr/cep`, `@capibr/boleto`, `@capibr/pix-copia-e-cola`, `@capibr/chave-nfe`,
`@capibr/feriados`, `@capibr/dias-uteis`, `@capibr/extenso`, `@capibr/ddd`, `@capibr/telefone`,
`@capibr/rg`, `@capibr/conta-bancaria`, `@capibr/gerador`, `@capibr/faker` e `@capibr/cli`):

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
    (cd packages/js/placa && npm publish --access public)
    (cd packages/js/pis && npm publish --access public)
    (cd packages/js/cns && npm publish --access public)
    (cd packages/js/titulo-eleitor && npm publish --access public)
    (cd packages/js/certidao && npm publish --access public)
    (cd packages/js/cartao && npm publish --access public)
    (cd packages/js/cep && npm publish --access public)
    (cd packages/js/boleto && npm publish --access public)
    (cd packages/js/pix-copia-e-cola && npm publish --access public)
    (cd packages/js/chave-nfe && npm publish --access public)
    (cd packages/js/feriados && npm publish --access public)
    (cd packages/js/dias-uteis && npm publish --access public)
    (cd packages/js/extenso && npm publish --access public)
    (cd packages/js/ddd && npm publish --access public)
    (cd packages/js/telefone && npm publish --access public)
    (cd packages/js/rg && npm publish --access public)
    (cd packages/js/conta-bancaria && npm publish --access public)
    (cd packages/js/gerador && npm publish --access public)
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

Com isso, o merge do pull request de release de um pacote Python (tag `py-<pacote>-v*`)
constrói o pacote com `python -m build` e publica no PyPI.

### PHP no Packagist

O Packagist lê um pacote a partir de um repositório com o `composer.json` na raiz, e aqui os
pacotes PHP ficam em `packages/php/<pacote>`. Para publicar os pacotes PHP (`capibr/core`,
`capibr/cpf` e os demais) falta decidir e criar a divisão em repositórios só de leitura (um por
pacote, atualizados por um workflow a cada tag `php-*`) e cadastrá-los no Packagist. Até lá, as
tags `php-<pacote>-v*` (`php-cpf-v*`, por exemplo) marcam as versões, e os pacotes PHP podem
ser usados por um repositório `path` ou `vcs` no Composer.
