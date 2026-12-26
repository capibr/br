# Lançamento: a virada para público e a primeira publicação

Roteiro único, em ordem, para tornar a Capibr pública e publicar a primeira versão de todos os
pacotes. Ele junta o que está espalhado pelo [CONTRIBUTING.md](../CONTRIBUTING.md) ("Publicação" e
as seções de cada registro) com as configurações da organização e dos repositórios que nenhum
arquivo do código controla.

Situação em 25/12/2026, quando este roteiro foi escrito:

- Organização `capibr` no GitHub, plano Free. Repositórios: `br` (privado, o monorepo com 29
  pacotes em quatro linguagens, mais a CLI e o Faker), `spec` (privado), `.github` (privado,
  perfil da org), `capibr.github.io` (público, o site no Pages) e `safeaccess-identum` (público, a
  aposentar).
- Organização `@capibr` no npm já existe. Nada foi publicado em registro nenhum: os nomes
  `@capibr/*` no npm, `capibr-*` no PyPI e o vendor `capibr` no Packagist estavam livres em
  25/12/2026.
- O branch `integration/batch-2027-01` espera o fim do bloqueio de cota do GitHub Actions
  (01/01/2027) para virar um pull request para a `main`. Ele contém a `main` inteira (a `main` é
  ancestral dele) e leva os 119 componentes do Release Please (31 JavaScript, 30 PHP, 29 Python e
  29 Java) de 0.1.0 para 0.1.1.

## Como ler

Cada passo diz:

- **Quem**: **o dono** (só o dono pode fazer: criar conta, aceitar termos, mexer em segurança,
  visibilidade, segredos, publicar com credencial dele) ou **Claude, com permissão** (Claude faz
  depois de um sim do dono para aquele passo).
- **Onde**: o caminho na interface (os nomes em inglês são os da interface do GitHub e dos
  registros).
- **O quê**, **Como conferir** e **Desfaz?** (se dá para voltar atrás e como).

As fases vão em ordem; dentro de cada fase, os passos também. Os prazos que mais pesam:

1. O trusted publisher do npm só se configura depois que o pacote existe, e a primeira versão sai
   com um token temporário (passos 3.4 e 3.5).
2. Segredos de ambiente e revisores obrigatórios só existem em repositório público no plano Free
   (passos 1.6 e 3.2).
3. O namespace do Maven Central pode levar dias para ser verificado (passo 0.10): comece cedo.

## Fase 0: antes de tornar público

### 0.1 Decidir quando o CI volta

- **Quem**: o dono (decisão).
- **O quê**: o bloqueio de cota vale para repositório privado. A documentação do GitHub diz que "o
  uso dos runners padrão hospedados pelo GitHub é gratuito em repositórios públicos" e que esse
  uso não consome a cota incluída. Duas opções:
    - esperar 01/01/2027 (o plano atual) e fazer a virada no mesmo dia, antes do pull request; ou
    - fazer a Fase 1 antes de 01/01: com o `br` público, o CI roda de graça na hora e o pull
      request do lançamento pode sair antes.
- **Como conferir**: depois da virada, um push qualquer num branch com pull request aberto roda o
  CI sem o aviso de cobrança em **Actions**.
- **Desfaz?** É só uma escolha de data.

### 0.2 Varredura de segredos no histórico

- **Quem**: Claude (feita em 25/12/2026; repetir no passo 1.1).
- **O quê**: o [gitleaks](https://github.com/gitleaks/gitleaks) v8.28.0 (instalado pelo proxy de
  módulos do Go, com checksum conferido) percorreu todos os commits de todos os refs de `br`,
  `spec`, `.github` e `capibr.github.io`, e uma busca por padrões de token, chave privada, e-mail
  pessoal e caminho local completou a varredura.
- **Resultado**:
    - `br`: 6 alertas `generic-api-key`, todos em `spec/gerador.json` (linhas 609 e 781, em três
      commits). São falsos positivos: chaves PIX aleatórias (UUID) de dados de teste gerados por
      semente.
    - `capibr.github.io`: 2 alertas, a mesma `spec/gerador.json` copiada em `vendor/`. Falsos
      positivos.
    - `spec` e `.github`: nada.
    - Nenhum token de npm, PyPI ou GitHub, nenhuma chave privada, nenhum `.env`, `.npmrc`, `.pem`
      ou `.asc` em nenhum commit. Em `.mnema/keys/` só há chaves públicas (`.pub`).
    - Todos os commits dos quatro repositórios usam o e-mail `noreply` do GitHub (ou de bots).
- **Como conferir de novo**:

    ```sh
    go install github.com/zricethezav/gitleaks/v8@v8.28.0
    gitleaks git --redact --log-opts="--all" <pasta-do-clone>
    ```

- **Desfaz?** Só lê.

### 0.3 Apagar os branches velhos do `br`

- **Quem**: Claude, com permissão (apagar é uma ação que só o dono autoriza).
- **Onde**: `git push origin --delete <branch>` ou **Code** > **Branches**.
- **O quê**: tudo o que ficar no `br` vira público. Hoje há 82 branches remotos:
    - 42 `release-please--branches--main--components--*`, de uma execução antiga do Release
      Please com nomes que já mudaram (`cartao`, `placa`, `telefone`, `feriados`...); nenhum tem
      pull request;
    - 35 de trabalho (`audit/*`, `feat/*`, `rename/*`, `ci/*`, `docs/*`, `chore/*`): os que não
      entraram por squash na `main` (pull requests #1 e #5 a #10) estão todos contidos em
      `integration/batch-2027-01`, e este roteiro chega pelo `audit/launch-runbook`;
    - ficam só `main`, `integration/batch-2027-01` (até o merge do passo 2.5) e os branches dos
      pull requests abertos (os 3 do Dependabot e o `feat/python-batch2` do #12), que saem com
      eles no passo 2.2.
- **Como conferir**: `git ls-remote --heads https://github.com/capibr/br` lista só os que ficam.
- **Desfaz?** Um branch apagado de um pull request fechado volta pelo botão **Restore branch** do
  pull request; os outros só de um clone local. Os clones de trabalho de Claude têm todos.

### 0.4 Decidir o destino do repositório `spec`

- **Quem**: o dono decide; Claude, com permissão, faz a parte de código.
- **O quê**: o `capibr/spec` parou no primeiro commit: 13 documentos com os nomes antigos (`card`,
  `placa`), sem os 16 pacotes novos, e ainda cita o `safeaccess-identum` no README, na licença e em
  `scripts/split-from-identum.mjs`. A fonte da verdade hoje é a pasta `spec/` do `br`. O site
  aponta para o repositório `spec` em 6 links (`sobre.md`, `spec.md` e `bibliotecas/core.md`). Duas
  saídas:
    - **recomendada**: não publicar o `spec`; Claude troca os 6 links do site para
      `https://github.com/capibr/br/tree/main/spec` e o dono arquiva o `spec` como privado. Os
      `$id` dos schemas (`https://github.com/capibr/spec/schema/...`) são identificadores e não
      precisam existir como página;
    - ou sincronizar o `spec` com a pasta `spec/` do `br` (sem as referências ao identum) antes de
      torná-lo público, e mantê-lo sincronizado dali em diante.
- **Como conferir**: nenhum link do site aponta para um repositório privado
  (`git grep github.com/capibr/spec` no site).
- **Desfaz?** Arquivar e desarquivar são reversíveis.

### 0.5 Aposentar o `safeaccess-identum`

- **Quem**: o dono.
- **Onde**: npmjs.com e packagist.org (conta do dono); no GitHub, **Settings** > **General** >
  **Danger Zone** do `capibr/safeaccess-identum`.
- **O quê**, nesta ordem:
    1. no npm, marcar o pacote como obsoleto, com o endereço do site:
       `npm deprecate @safeaccess/identum "Use os pacotes @capibr/*: https://capibr.github.io"`;
    2. no Packagist: na página do pacote PHP do identum, **Abandon**, indicando o pacote Capibr que
       o substitui;
    3. no GitHub: **Archive this repository**.
    4. Tornar privado é o passo que o dono planejou, mas tem um custo: o Composer baixa as versões
       do Packagist a partir do GitHub, então quem ainda instala o pacote PHP passa a receber erro.
       O tarball do npm fica no npm e não quebra. Arquivado e público, nada quebra; privado, o
       repositório também esconde um commit antigo que tem um e-mail pessoal como autor.
- **Como conferir**: `npm view @safeaccess/identum deprecated` mostra a mensagem; a página do
  Packagist mostra o aviso de abandonado; o repositório mostra o selo **Archived**.
- **Desfaz?** Sim: `npm deprecate <pacote> ""`, desfazer o abandono no Packagist, desarquivar e
  voltar a público. As referências ao identum já saíram do `br`, do site e do `.github`; as que
  restam estão no registro assinado de `.mnema/`, que não se edita.

### 0.6 Configurações da organização

- **Quem**: o dono (são configurações de segurança).
- **Onde**: github.com/capibr > **Settings**.
- **O quê**:
    1. **Authentication security**: marcar **Require two-factor authentication for everyone in
       the capibr organization**. Quem não tiver 2FA sai da org.
    2. **Member privileges**: **Base permissions** em **Read** (ou **No permission**); desmarcar a
       criação de repositórios por membros, **Allow members to change repository visibilities**
       e **Allow members to delete or transfer repositories**.
    3. **Actions** > **General**:
        - **Policies**: **Allow capibr, and select non-capibr, actions and reusable workflows**,
          com **Allow actions created by GitHub** marcado e, em **Allow or block specified
          actions and reusable workflows**: `googleapis/release-please-action@*`,
          `pypa/gh-action-pypi-publish@*`, `ossf/scorecard-action@*`,
          `shivammathur/setup-php@*` e `codecov/codecov-action@*` (só os workflows antigos do
          `.github` o usam; tire da lista se o passo 0.13 os apagar);
        - marcar **Require actions to be pinned to a full-length commit SHA**: todos os `uses:`
          dos workflows de `br`, `spec`, `.github` e do site já estão fixados por SHA (conferido
          em 25/12/2026);
        - **Approval for running fork pull request workflows from contributors**: **Require
          approval for all external contributors** no começo (depois, se quiser, **Require
          approval for first-time contributors**);
        - **Workflow permissions**: **Read repository contents and packages permissions** (cada
          workflow já pede o que precisa) e **Allow GitHub Actions to create and approve pull
          requests** desmarcado se o passo 0.8 (GitHub App) for feito. Sem o App, marque-o aqui e
          no repositório `br`, senão o Release Please não abre o pull request de release.
    4. **Third-party Access** > **OAuth app policy**: se houver restrição, aprove o app do
       Packagist quando ele pedir acesso (passo 0.12).
    5. **General**: nome de exibição, descrição, URL `https://capibr.github.io`, e-mail público
       (opcional) e redes sociais.
- **Como conferir**: as mesmas páginas; o primeiro run depois da virada mostra que só as actions
  listadas rodam (uma action fora da lista falha logo no início com aviso de política).
- **Desfaz?** Sim, todas.

### 0.7 Configuração de segurança do código (preparar)

- **Quem**: o dono.
- **Onde**: **Settings** da org > **Advanced Security** (antes "Code security") >
  **Configurations** > **New configuration**.
- **O quê**: uma configuração própria, por exemplo "Capibr público", com Dependency graph,
  Dependabot alerts, Dependabot security updates (e grouped security updates), Secret scanning,
  Push protection e Private vulnerability reporting ligados, e **Code scanning** em **Not set**.
    - Não use a configuração "GitHub recommended" no `br`: ela liga o _default setup_ do CodeQL, e
      a documentação do GitHub diz que o default setup "desliga os workflows CodeQL existentes" e
      bloqueia o envio deles. O `br` já tem o `.github/workflows/codeql.yml` (TypeScript, Python,
      Java e os próprios workflows; o CodeQL não analisa PHP).
    - Para o site, o default setup do CodeQL pode ser ligado à parte (ele não tem workflow
      próprio de CodeQL).
    - Marque a configuração como padrão para repositórios públicos novos (os espelhos PHP a
      herdam).
- **Como conferir**: a configuração aparece na lista; ela se aplica no passo 1.4.
- **Desfaz?** Sim.

### 0.8 GitHub App do Release Please

- **Quem**: o dono (cria credencial).
- **Onde**: **Settings** da org > **Developer settings** > **GitHub Apps** > **New GitHub App**.
- **O quê**:
    - nome (por exemplo `capibr-release`), homepage `https://github.com/capibr/br`;
    - **Webhook**: desmarcar **Active**;
    - **Repository permissions**: **Contents** e **Pull requests** em **Read and write** (Metadata
      fica em leitura sozinho);
    - **Where can this GitHub App be installed?**: **Only on this account**;
    - depois de criar: anotar o **Client ID** e **Generate a private key** (baixa um `.pem`);
    - **Install App** na org `capibr`, **Only select repositories**: `br` e os 30 espelhos do passo
      0.9 (podem entrar depois, na configuração da instalação);
    - no `br`, **Settings** > **Secrets and variables** > **Actions**: variável
      `RELEASE_APP_CLIENT_ID` (o Client ID) e segredo `RELEASE_APP_PRIVATE_KEY` (o conteúdo do
      `.pem`). Apague o `.pem` do computador depois.
- **Por que importa**: sem o App, o pull request de release é aberto com o `GITHUB_TOKEN`, que não
  dispara workflows: o check `CI result` nunca chega nele e, com o ruleset do passo 1.5, ele não
  pode ser mesclado sem bypass. O job `split-php` também precisa do App para escrever nos espelhos.
- **Como conferir**: no run do `Release` do passo 2.6, o passo **Create the GitHub App token**
  roda (não aparece como pulado) e o autor do pull request de release é `<nome-do-app>[bot]`.
- **Desfaz?** Sim: desinstalar ou apagar o App e o segredo.

### 0.9 Os 30 espelhos PHP

- **Quem**: o dono (cria repositórios na org).
- **Onde**: github.com/organizations/capibr/repositories/new, ou o `gh` na raiz do `br`:

    ```sh
    for name in $(ls packages/php); do
        desc="Espelho só de leitura de capibr/br (packages/php/$name). Issues em capibr/br."
        gh repo create "capibr/php-$name" --public --description "$desc" \
            --homepage "https://capibr.github.io/bibliotecas/" \
            --disable-issues --disable-wiki
    done
    ```

- **O quê**: 30 repositórios públicos e vazios (sem README, para o primeiro push do `split-php`
  criar a `main`): `php-bank-account`, `php-banks`, `php-boleto`, `php-business-days`, `php-cep`,
  `php-certidao`, `php-cfop`, `php-chave-nfe`, `php-cnh`, `php-cnpj`, `php-cns`, `php-core`,
  `php-cpf`, `php-ddd`, `php-fake-data`, `php-faker-provider`, `php-holidays`, `php-ibge`,
  `php-ie`, `php-license-plate`, `php-ncm`, `php-number-to-words`, `php-payment-card`,
  `php-phone`, `php-pis`, `php-pix`, `php-pix-copia-e-cola`, `php-renavam`, `php-rg` e
  `php-titulo-eleitor`. Não os arquive: o Packagist não instala o hook em repositório arquivado.
  Instale neles o App do passo 0.8.
- **Como conferir**: `gh repo list capibr --limit 200 | grep -c '/php-'` dá 30.
- **Desfaz?** Sim, apagar os repositórios (antes de cadastrá-los no Packagist).

### 0.10 Maven Central: conta, namespace e chave

- **Quem**: o dono (conta, termos e credenciais).
- **Onde**: central.sonatype.com.
- **O quê**:
    1. Entrar com a conta do GitHub (com e-mail válido e 2FA).
    2. **Namespaces** > **Add Namespace**: `io.github.capibr`. A documentação da Sonatype diz que
       só o `io.github.<seu-usuário>` é verificado sozinho; para a org, o Portal dá uma chave de
       verificação, e o caminho é criar um repositório **público** e vazio em `capibr` com o nome
       exato dessa chave, pedir **Verify** e apagar o repositório depois de verificado. Se o
       Portal não aceitar o namespace da org por esse caminho, a própria documentação manda
       escrever para central-support@sonatype.com. Pode levar dias: faça já.
    3. **Token**: em **View Account**, **Generate User Token** (usuário e senha próprios, não os
       da conta). Guarde para o passo 1.6.
    4. **Chave GPG** só para o projeto, com senha, e certificado de revogação guardado fora do
       computador:

        ```sh
        gpg --quick-gen-key "Capibr <e-mail-do-projeto>" rsa4096 sign 2y
        gpg --keyserver keyserver.ubuntu.com --send-keys <fingerprint>
        gpg --keyserver keys.openpgp.org --send-keys <fingerprint>
        gpg --armor --export-secret-keys <fingerprint>   # vai para MAVEN_GPG_PRIVATE_KEY
        ```

        Os servidores aceitos pela Sonatype são `keyserver.ubuntu.com`, `keys.openpgp.org` e
        `pgp.mit.edu`. A chave vale 2 anos: marque na agenda a renovação.
- **Como conferir**: o namespace aparece como **Verified**;
  `gpg --keyserver keyserver.ubuntu.com --recv-keys <fingerprint>` acha a chave.
- **Desfaz?** O token se revoga no Portal; a chave, pelo certificado de revogação. Um namespace
  verificado fica.

### 0.11 PyPI: conta e decisão de organização

- **Quem**: o dono.
- **Onde**: pypi.org.
- **O quê**: conta com 2FA (o PyPI exige). Opcional: pedir uma organização `capibr` no PyPI
  (precisa de aprovação do PyPI); com ela, o publicador pendente pode ser criado na org e os
  projetos nascem da org, não do usuário. Os publicadores pendentes em si ficam para o passo 3.1,
  perto do lançamento: a documentação do PyPI avisa que um publicador pendente **não reserva o
  nome** e é invalidado se outra pessoa registrar o projeto antes.
- **Como conferir**: a conta mostra 2FA ativo; os 29 nomes `capibr-*` seguem livres
  (`curl -s -o /dev/null -w '%{http_code}' https://pypi.org/pypi/capibr-core/json` dá 404).
- **Desfaz?** Sim.

### 0.12 npm e Packagist: contas

- **Quem**: o dono.
- **O quê**:
    - npm: 2FA em modo **Authorization and writes** e papel de dono ou admin na org `@capibr`.
      Nada mais agora: o token e o trusted publisher vêm nos passos 3.4 e 3.5;
    - Packagist: entrar com o GitHub e, em github.com/settings/applications, no app do Packagist,
      **Grant** (ou **Request**) o acesso à org `capibr`, para o Packagist instalar o hook de
      atualização nos espelhos.
- **Como conferir**: `npm org ls capibr` lista o dono; o app do Packagist mostra `capibr` com
  acesso.
- **Desfaz?** Sim.

### 0.13 Arquivos da comunidade e do repositório `.github`

- **Quem**: Claude, com permissão.
- **O quê**:
    - O `br` já tem README, LICENSE, CODE_OF_CONDUCT, CONTRIBUTING, SECURITY, CODEOWNERS, FUNDING,
      modelos de issue e de pull request (o perfil da comunidade dá 100%).
    - O `.github` dá os padrões aos repositórios que não têm os seus (site e espelhos): tem
      CONTRIBUTING, SECURITY, modelos de issue e de pull request e o `profile/README.md`, mas não
      tem CODE_OF_CONDUCT; vale acrescentar.
    - O `.github` tem três workflows reutilizáveis antigos (`js-ci.yml`, `php-ci.yml`,
      `publish-npm.yml`) que nenhum repositório chama mais; o `publish-npm.yml` ainda passa
      `--provenance`. Vale apagá-los antes de o repositório ficar público.
    - `.github/FUNDING.yml` do `br` aponta para `github: [felipesauer]`. Não deu para conferir se
      o perfil do GitHub Sponsors existe (a página não abriu daqui): o dono abre
      github.com/sponsors/felipesauer; sem perfil ativo, Claude tira o `FUNDING.yml` ou o dono cria
      o perfil, e só então liga **Sponsorships** em **Settings** > **General** > **Features**.
    - O `CODEOWNERS` tem um dono só: não ligue "require review from Code Owners" nos rulesets,
      senão ninguém consegue aprovar os próprios pull requests.
- **Como conferir**: github.com/capibr/br/community mostra tudo marcado; os workflows do
  `.github` somem da aba **Actions**.
- **Desfaz?** Sim, pelo git.

### 0.14 Metadados e merge do `br` (e dos outros repositórios)

- **Quem**: Claude, com permissão (pela API), menos a imagem social, que só sobe pela interface
  (o dono).
- **Onde**: **Settings** > **General** de cada repositório.
- **O quê** no `br`:
    - **Description**: hoje diz "em TypeScript e PHP"; trocar por "Bibliotecas Capibr para o que só
      existe no Brasil: CPF, CNPJ, IE, PIX, boleto e mais, em TypeScript, PHP, Python e Java";
    - **Topics**: acrescentar `python`, `java`, `boleto`, `pix`, `nfe` e `cep` aos que já existem;
    - **Website**: `https://capibr.github.io/bibliotecas/` (a página existe no site);
    - **Social preview**: subir `assets/brand/social-preview.png` do repositório `.github`
      (1280x640, o tamanho que o GitHub pede);
    - **Features**: Wiki já desligada; desligar **Projects**; **Discussions** é opcional;
    - **Pull Requests**: só **Allow squash merging**, com **Default commit message** em **Pull
      request title**; desmarcar merge commits e rebase; marcar **Always suggest updating pull
      request branches** e **Automatically delete head branches**. Hoje os três métodos estão
      ligados e a mensagem do squash é a lista de commits.
    - O mesmo merge em `capibr.github.io`, `.github` (e `spec`, se ficar).
- **Como conferir**:

    ```sh
    gh api repos/capibr/br --jq '{description, topics, homepage, allow_squash_merge,
      allow_merge_commit, allow_rebase_merge, squash_merge_commit_title,
      squash_merge_commit_message, delete_branch_on_merge}'
    ```

    espera `true`, `false`, `false`, `PR_TITLE`, `BLANK`, `true`.

- **Desfaz?** Sim.

### 0.15 Decisões no mnema

- **Quem**: o dono.
- **O quê**: `mnema status` mostra as decisões que esperam um julgamento (ADR-2 a ADR-47, 20 delas
  ainda em `proposed` em 25/12/2026, entre elas ADR-43 a ADR-47, sobre a publicação). O dono aceita
  ou recusa cada uma; o `.mnema/` resultante vai no mesmo pull request do lançamento (passo 2.3)
  ou num pull request `docs:` logo depois.
- **Como conferir**: `mnema status` sem pendências.
- **Desfaz?** Uma decisão aceita não se edita; outra a substitui.

## Fase 1: a virada

### 1.1 Varredura final

- **Quem**: Claude.
- **O quê**: repetir o passo 0.2 nos refs que vão ficar públicos (depois do passo 0.3) e conferir
  que os únicos alertas são os dois falsos positivos de `spec/gerador.json`.
- **Desfaz?** Só lê.

### 1.2 Tornar público

- **Quem**: o dono (só ele).
- **Onde**: em cada repositório, **Settings** > **General** > **Danger Zone** > **Change
  repository visibility** > **Change visibility** > **Make public**.
- **Ordem**: `.github` primeiro (o perfil da org e os arquivos padrão só aparecem com ele
  público), depois `br` (e `spec`, se o passo 0.4 decidir publicá-lo).
- **O que muda junto**: todo o histórico, os pull requests fechados, as issues e os logs das
  execuções antigas do Actions ficam visíveis; o CI passa a não gastar cota; o CodeQL e o
  Scorecard do `br` deixam de ser pulados (eles têm `if: !github.event.repository.private`).
- **Como conferir**: `gh api repos/capibr/br --jq .visibility` dá `public`; a página da org
  mostra o README do perfil.
- **Desfaz?** Dá para voltar a privado, mas na prática não se desfaz: clones, forks, caches e
  arquivos de terceiros ficam, e as estrelas se perdem. Trate como definitivo.

### 1.3 Conferir a vitrine

- **Quem**: Claude.
- **O quê**: abrir como visitante o README do `br` (links absolutos, tabela dos pacotes, selos), o
  perfil da org, `SECURITY.md` (o link para **Report a vulnerability** só funciona com o passo
  1.4) e a página `community` do repositório. O selo do Scorecard só responde depois da primeira
  execução na `main`.
- **Desfaz?** Só lê.

### 1.4 Aplicar a configuração de segurança

- **Quem**: o dono.
- **Onde**: **Settings** da org > **Advanced Security** > **Configurations**: aplicar a
  configuração do passo 0.7 a `br`, `.github`, `capibr.github.io`, aos espelhos e ao `spec`, se
  ficar público.
- **Como conferir**:

    ```sh
    gh api repos/capibr/br --jq .security_and_analysis
    gh api repos/capibr/br/private-vulnerability-reporting
    ```

    esperam secret scanning, push protection e Dependabot security updates em `enabled` e
    `{"enabled": true}`. A aba **Security** mostra os alertas; se aparecer algum de secret scanning,
    ele vale como achado novo, além dos falsos positivos já conhecidos.

- **Desfaz?** Sim.

### 1.5 Rulesets do `br`

- **Quem**: o dono (configuração de segurança).
- **Onde**: **Settings** > **Rules** > **Rulesets** > **New ruleset**. Rulesets ficam disponíveis
  no plano Free só para repositório público, por isso este passo vem depois da virada.
- **O quê**:
    - **Branch ruleset** "main": alvo **Default branch**, **Enforcement status** em **Active**,
      bypass só para o papel **Repository admin** (para emergências) e regras:
        - **Restrict deletions** e **Block force pushes**;
        - **Require linear history**;
        - **Require a pull request before merging**, com 0 aprovações (o dono é o único mantenedor
          e não pode aprovar o próprio pull request), **Require conversation resolution** e só
          **Squash** em **Allowed merge methods**;
        - **Require status checks to pass**: só `CI result` (fonte GitHub Actions). Não exija os
          jobs de cada pacote, cujos nomes mudam com a seleção.
    - **Tag ruleset** "tags de release": padrão `*-v*`, regras **Restrict updates**, **Restrict
      deletions** e **Block force pushes**. Deixe a criação livre: quem cria as tags é o Release
      Please, com o token do App ou o `GITHUB_TOKEN`.
    - Nos espelhos (opcional): ruleset de tag `v*` com **Restrict updates** e **Restrict
      deletions**; na `main`, **Block force pushes** (o `split-php` só acrescenta commits).
- **Como conferir**: `gh api repos/capibr/br/rulesets` lista os dois; um `git push --force` na
  `main` é recusado.
- **Desfaz?** Sim: desativar ou apagar o ruleset.

### 1.6 Ambientes de publicação

- **Quem**: o dono (segredos).
- **Onde**: `br` > **Settings** > **Environments** > **New environment**. No plano Free,
  revisores obrigatórios e segredos de ambiente só existem em repositório público.
- **O quê**:
    - `pypi-<pacote>` (um por pacote Python, que o GitHub também cria sozinho na primeira
      publicação): **Required reviewers** com o dono (sem **Prevent self-review**, senão ele não
      aprova as próprias publicações); **Deployment branches and tags** em **Selected branches and
      tags**, com o branch `main` e a tag `*-v*` (para a execução manual a partir de uma tag, como
      diz "Quando uma publicação falha" no CONTRIBUTING.md);
    - `maven-central`: o mesmo, mais os segredos do ambiente `MAVEN_CENTRAL_USERNAME` e
      `MAVEN_CENTRAL_PASSWORD` (o token do passo 0.10), `MAVEN_GPG_PRIVATE_KEY` e
      `MAVEN_GPG_PASSPHRASE`.
- **Como conferir**: os dois ambientes aparecem com a regra de proteção; no passo 3.7 os jobs
  param em **Waiting for review**.
- **Desfaz?** Sim.

## Fase 2: 1º de janeiro, o merge

### 2.1 Conferir o Actions

- **Quem**: Claude.
- **O quê**: com o `br` público, o CI já roda; se o `br` ainda estiver privado, conferir em
  **Settings** da org > **Billing and licensing** que a cota renovou.
- **Desfaz?** Só lê.

### 2.2 Fechar os pull requests superados

- **Quem**: Claude, com permissão.
- **O quê**:
    - #12 (`feat/python-batch2`): o branch dele está inteiro dentro de
      `integration/batch-2027-01`; fechar com um comentário que aponta o pull request do
      lançamento;
    - #2, #4 e #11 (Dependabot): fechar; o Dependabot abre de novo, contra a `main` nova, na rodada
      seguinte.
- **Como conferir**: `gh api 'repos/capibr/br/pulls?state=open'` vazio.
- **Desfaz?** Sim, reabrir.

### 2.3 Abrir o pull request do lançamento

- **Quem**: Claude, com permissão.
- **O quê**: `integration/batch-2027-01` para `main`, título
  `feat: add the 2027-01 batch of packages` e, na descrição, o bloco (veja "O pull request do
  lançamento" no CONTRIBUTING.md):

    ```text
    BEGIN_COMMIT_OVERRIDE
    feat: add the 2027-01 batch of packages
    END_COMMIT_OVERRIDE
    ```

- **Como conferir**: o check do commitlint (`PR title`) passa; o `select` do CI escolhe todos os
  pacotes.
- **Desfaz?** Sim, fechar.

### 2.4 Esperar o CI

- **Quem**: Claude.
- **O quê**: acompanhar até `CI result` ficar verde; corrigir no branch de integração o que
  falhar. O CodeQL e o Scorecard rodam também, mas não são obrigatórios.
- **Desfaz?** Só lê.

### 2.5 Merge

- **Quem**: o dono, ou Claude com um sim explícito para este merge.
- **O quê**: **Squash and merge** com o título do passo 2.3. Antes de confirmar, conferir que a
  mensagem do squash é só o título (o passo 0.14) e que a descrição tem o bloco do override.
- **Como conferir**: `git log -1 origin/main` mostra o título; o workflow `Release` começa.
- **Desfaz?** Um revert é possível, mas o Release Please já leu o commit; não desfaça depois do
  passo 2.6.

### 2.6 O pull request de release

- **Quem**: Claude.
- **O quê**: no run do `Release` na `main`, o job **Release Please** abre um pull request só,
  `chore: release main`, com os 119 componentes em 0.1.1. Conferir: o autor é o bot do App, o CI
  roda nele, o `.release-please-manifest.json` tem 0.1.1 em tudo, há CHANGELOG em cada pacote e a
  versão subiu em `package.json`, `pyproject.toml` e `pom.xml`.
- **Se falhar**: "GitHub Actions is not permitted to create or approve pull requests" quer dizer
  que nem o App (passo 0.8) nem a permissão do passo 0.6 estão no lugar.
- **Desfaz?** O pull request se fecha; o Release Please o recria no push seguinte.

## Fase 3: primeira publicação e registros

Os passos 3.1 a 3.4 acontecem entre o passo 2.6 e o merge do pull request de release (3.6). O
passo 3.5 vem depois do 3.7, porque o npm só aceita o trusted publisher num pacote que já existe.

### 3.1 PyPI: publicadores pendentes

- **Quem**: o dono.
- **Onde**: pypi.org > **Your projects** > **Publishing** (ou a aba **Publishing** da organização,
  se o passo 0.11 criou uma) > **Add a new pending publisher**, **GitHub**.
- **O quê**: um por pacote, 29 ao todo (`capibr-core`, `capibr-cpf`, ... `capibr-fake-data`, um por
  pasta de `packages/python`): owner `capibr`, repositório `br`, workflow `release.yml`, ambiente
  `pypi-<pasta>` (`pypi-core`, `pypi-cpf`, ...), porque o PyPI aceita só um publicador pendente
  por combinação de repositório, workflow e ambiente. Depois, no `br`, **Settings** > **Secrets and variables** > **Actions** >
  **Variables**: `PYPI_PUBLISH` = `true`.
- **Como conferir**: a lista de publicadores pendentes tem 29 linhas com os dados acima.
- **Desfaz?** Sim: apagar os publicadores e a variável.

### 3.2 Maven Central: ligar

- **Quem**: o dono.
- **O quê**: com o namespace verificado e os segredos do passo 1.6 no ambiente `maven-central`,
  criar a variável `MAVEN_PUBLISH` = `true`.
- **Desfaz?** Sim, até a publicação: o Maven Central não apaga uma versão publicada.

### 3.3 Packagist: ligar o split

- **Quem**: o dono.
- **O quê**: com os 30 espelhos criados e o App instalado neles, criar a variável `PHP_SPLIT` =
  `true`.
- **Desfaz?** Sim.

### 3.4 npm: token temporário para a primeira publicação

- **Quem**: o dono (credencial dele).
- **Por quê**: o npm só cria o trusted publisher num pacote que já existe, então a primeira versão
  (a 0.1.1 do pull request de release) sai com um token.
- **Onde**: npmjs.com > **Access Tokens** > **Generate New Token** > **Granular Access Token**.
- **O quê**: leitura e escrita nos pacotes e no escopo `@capibr`, **Bypass two-factor
  authentication** marcado, validade de 7 dias. Cole o token no segredo de repositório
  `NPM_TOKEN` do capibr/br. O job `publish-npm` usa o token só enquanto o pacote não tem trusted
  publisher.
- **Como conferir**: o segredo `NPM_TOKEN` aparece em **Settings** > **Secrets and variables** >
  **Actions**.
- **Desfaz?** Sim: apagar o segredo e revogar o token (passo 3.8).

### 3.5 npm: trusted publisher de cada pacote

- **Quem**: o dono.
- **Onde**: npmjs.com > o pacote > **Settings** > **Trusted publishing** > **GitHub Actions**.
- **O quê**, para os 31 pacotes: organização `capibr`, repositório `br`, workflow `release.yml`,
  ambiente em branco, e **permitir `npm publish`** (a publicação direta). Pela documentação do npm,
  configurações criadas depois de 03/09/2026 nascem permitindo só `npm stage publish`; o
  `release.yml` roda `npm publish`, que falha sem essa permissão. Pela linha de comando (npm 11.15
  ou mais novo, com 2FA), o equivalente é `npm trust github <pacote> --file release.yml` com as
  opções de repositório e `--allow-publish` (confira com `npm trust --help` antes).
- **Quando**: depois do passo 3.7, com os 31 pacotes já no npm pelo token do passo 3.4.
- **Como conferir**: cada pacote mostra a configuração com a permissão de publicar.
- **Desfaz?** Sim: apagar a configuração.

### 3.6 Merge do pull request de release

- **Quem**: o dono, ou Claude com um sim explícito.
- **O quê**: com `CI result` verde, **Squash and merge** do `chore: release main`.
- **Desfaz?** Não depois do passo 3.7: as versões saem para os registros.

### 3.7 Acompanhar o `Release`

- **Quem**: Claude acompanha; o dono aprova os ambientes.
- **O quê**: o run cria as 119 tags e os 119 releases e roda `publish-npm` (31), `publish-pypi` e
  `publish-maven` (os dois param em **Waiting for review**: o dono abre o run e usa **Review
  deployments** > **Approve and deploy**) e `split-php` (30 espelhos). Uma falha no meio (limite
  de requisições, por exemplo) se resolve com **Re-run failed jobs**, como diz "Quando uma
  publicação falha" no CONTRIBUTING.md.
- **Desfaz?** Não: as versões publicadas ficam.

### 3.8 Fechar a porta dos tokens no npm

- **Quem**: o dono.
- **Onde**: npmjs.com > o pacote > **Settings** > **Publishing access**.
- **O quê**: **Require two-factor authentication and disallow tokens**, nos 31 pacotes; depois,
  apague o segredo `NPM_TOKEN` do capibr/br e revogue o token no npmjs.com.
- **Como conferir**: `npm view @capibr/core@0.1.1 --json | jq '.dist.attestations'` mostra a
  proveniência (sai sozinha com o repositório público).
- **Desfaz?** Sim.

### 3.9 Cadastrar os espelhos no Packagist

- **Quem**: o dono.
- **Onde**: packagist.org > **Submit**, uma vez para cada `https://github.com/capibr/php-<pacote>`
  (o primeiro cadastro reserva o vendor `capibr`).
- **Como conferir**: nenhum pacote aparece com o aviso de que não se atualiza sozinho;
  `curl -s https://repo.packagist.org/p2/capibr/cpf.json | jq '.packages[][].version'` mostra
  `v0.1.1`.
- **Desfaz?** Um pacote se apaga ou se abandona no Packagist.

### 3.10 Conferir os quatro registros

- **Quem**: Claude.
- **O quê**: 31 pacotes no npm em 0.1.1, 29 no PyPI, 29 em
  `https://repo1.maven.org/maven2/io/github/capibr/`, 30 no Packagist; e uma instalação limpa em
  cada linguagem (`npm i @capibr/cpf`, `pip install capibr-cpf`, `composer require capibr/cpf`,
  uma dependência Maven `io.github.capibr:capibr-cpf:0.1.1`) validando um CPF gerado.
- **Desfaz?** Só lê.

## Fase 4: depois do lançamento

### 4.1 Primeira semana

- **Quem**: Claude acompanha e propõe; o dono decide.
- **O quê**:
    - Scorecard: ler o primeiro resultado na aba **Security** e o selo do README;
    - CodeQL, Dependabot e secret scanning: triagem dos alertas da aba **Security**;
    - pull requests do Dependabot que voltarem (passo 2.2);
    - o site: instruções de instalação e selos agora que os pacotes existem, e os links do passo
      0.4;
    - fixar `br` e `capibr.github.io` no perfil da org (**Customize pins**, o dono).

### 4.2 Manutenção das credenciais

- **Quem**: o dono.
- **O quê**: a chave GPG vence em 2 anos (renovar antes, com `gpg --quick-set-expire`, e enviar
  de novo aos servidores); o token do Portal da Sonatype e a chave privada do App podem ser
  trocados a qualquer momento (atualizando os segredos). Nada disso entra em arquivo do
  repositório.

### 4.3 Domínio próprio (opcional)

- **Quem**: o dono.
- **Onde**: primeiro **Settings** da org > **Pages** > **Add a domain** (verificar o domínio
  impede que outra conta o use no Pages); depois, no `capibr.github.io`, **Settings** > **Pages** >
  **Custom domain** e **Enforce HTTPS**.
- **Cuidado**: os links `https://capibr.github.io/...` estão nos READMEs de todos os pacotes, que
  também são a página deles nos registros; o GitHub redireciona o endereço antigo, mas os READMEs
  publicados só mudam na versão seguinte.

### 4.4 Registro das decisões

- **Quem**: a sessão principal de Claude, com o dono.
- **O quê**: registrar no mnema as decisões tomadas neste roteiro (o destino do `spec`, do
  identum, os rulesets e os ambientes) e aceitá-las com as palavras do dono.

## O que não deu para conferir daqui

Em 25/12/2026, desta máquina:

- as configurações de Actions, ambientes, variáveis, segredos, Pages e segurança da org e do `br`
  (a API recusou essas rotas); só se leu o que a API de repositório mostra;
- se o perfil do GitHub Sponsors de `felipesauer` existe;
- o caminho exato do Maven Central para um namespace `io.github.<org>`: a documentação da
  Sonatype só descreve o de usuário e manda falar com o suporte nos outros casos;
- os nomes exatos dos botões do Portal da Sonatype para o token (vieram do CONTRIBUTING.md) e as
  opções exatas do `npm trust github`;
- se há limite de quantidade de publicadores pendentes no PyPI (a documentação não diz).

## Fontes

- GitHub: [cobrança do Actions](https://docs.github.com/en/billing/concepts/product-billing/github-actions),
  [limitar o Actions na org](https://docs.github.com/en/organizations/managing-organization-settings/disabling-or-limiting-github-actions-for-your-organization),
  [rulesets](https://docs.github.com/en/repositories/configuring-branches-and-merges-in-your-repository/managing-rulesets/about-rulesets),
  [ambientes](https://docs.github.com/en/actions/reference/workflows-and-actions/deployments-and-environments)
  e [dois workflows CodeQL](https://docs.github.com/en/code-security/reference/code-scanning/troubleshoot-analysis-errors/two-codeql-workflows).
- npm: [trusted publishers](https://docs.npmjs.com/trusted-publishers) e
  [npm trust](https://docs.npmjs.com/cli/v11/commands/npm-trust).
- PyPI: [projeto novo por OIDC](https://docs.pypi.org/trusted-publishers/creating-a-project-through-oidc/)
  e [publicadores em organizações](https://blog.pypi.org/posts/2025-11-10-trusted-publishers-coming-to-orgs/).
- Sonatype: [namespace](https://central.sonatype.org/register/namespace/) e
  [GPG](https://central.sonatype.org/publish/requirements/gpg/).
- Packagist: [about](https://packagist.org/about).
