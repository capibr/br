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

```sh
git clone https://github.com/capibr/br.git
cd br

# TypeScript: um npm install na raiz instala todos os workspaces
npm install
npm run build          # compila na ordem do package.json: core, cpf, cnpj, pix e ie

# PHP: cada pacote tem o próprio composer.json
(cd packages/php/core && composer install)
(cd packages/php/cpf && composer install)
(cd packages/php/cnpj && composer install)
(cd packages/php/pix && composer install)
(cd packages/php/ie && composer install)
```

## Estrutura

```text
packages/
  js/core   @capibr/core   base comum em TypeScript
  js/cpf    @capibr/cpf    CPF em TypeScript
  js/cnpj   @capibr/cnpj   CNPJ (numérico e alfanumérico) em TypeScript
  js/pix    @capibr/pix    chaves PIX em TypeScript
  js/ie     @capibr/ie     Inscrição Estadual em TypeScript
  php/core  capibr/core    base comum em PHP
  php/cpf   capibr/cpf     CPF em PHP
  php/cnpj  capibr/cnpj    CNPJ (numérico e alfanumérico) em PHP
  php/pix   capibr/pix     chaves PIX em PHP
  php/ie    capibr/ie      Inscrição Estadual em PHP
spec/
  cpf.json                 casos do CPF, lidos pelas duas linguagens
  cnpj.json                casos do CNPJ
  pix.json                 casos das chaves PIX
  ie.json                  casos da IE, com o estado de cada um
  schema/                  formato dos arquivos da spec e a lista de motivos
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
```

Sem pcov nem Xdebug na sua máquina, rode `vendor/bin/pest` sem cobertura; o CI roda a cobertura
e o Infection.

## Regras do repositório

1. **As duas linguagens se comportam igual.** Uma mudança em `packages/js/<pacote>` vai para
   `packages/php/<pacote>` no mesmo pull request.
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
8. **Dependências**: um pacote de documento depende só do `core`. A exceção é o `pix`, que
   junta outros documentos e depende também do `cpf` e do `cnpj`. Ferramentas ficam em
   `devDependencies` e `require-dev`.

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
4. **Testes**: o teste de paridade lê a spec; os testes de unidade cobrem o resto até 100% de
   cobertura e de mutação.
5. **Repositório**: o pacote entra nas matrizes do `.github/workflows/ci.yml`, no
   `release-please-config.json`, no `.release-please-manifest.json`, no
   `.github/dependabot.yml` (diretório do Composer), no escopo do `commitlint.config.js`, na
   tabela do README e na lista `workspaces` do `package.json` da raiz, depois dos pacotes de que
   ele depende (a ordem da lista é a ordem do build).

## Commits e pull requests

- Commits e títulos de pull request seguem [Conventional Commits](https://www.conventionalcommits.org/pt-br/)
  com um escopo da lista em `commitlint.config.js`: `core`, `cpf`, `cnpj`, `pix`, `ie`, `js`, `php`,
  `ci`, `deps`, `docs` ou `spec`. Exemplos: `feat(cpf): ...`, `fix(core): ...`, `docs: ...`.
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
2. Ao fazer o merge desse pull request, ele cria a tag e o release no GitHub: `core-v0.1.1`,
   `cpf-v0.1.1`, `cnpj-v0.1.1`, `pix-v0.1.1` e `ie-v0.1.1` para os pacotes JavaScript, `php-core-v0.1.1`,
   `php-cpf-v0.1.1`, `php-cnpj-v0.1.1`, `php-pix-v0.1.1` e `php-ie-v0.1.1` para os de PHP.
3. Quando a release é de um pacote JavaScript, o job `publish-npm` publica no npm com
   `npm publish --access public --provenance`, por **trusted publishing**: o npm confia no
   workflow por OIDC e **não existe `NPM_TOKEN`** no repositório.

Antes de 1.0, uma mudança que quebra a API sobe a versão menor (0.1.x para 0.2.0) e `feat` e
`fix` sobem só a versão de correção, para que `^0.1` continue valendo entre os pacotes.

### Passos do mantenedor (uma vez por pacote)

O trusted publishing é configurado no npm, não aqui. Para cada pacote (`@capibr/core`,
`@capibr/cpf`, `@capibr/cnpj`, `@capibr/pix` e `@capibr/ie`):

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
    ```

2. **Trusted publisher**: em npmjs.com, abra o pacote, **Settings**, **Trusted publishing**,
   escolha **GitHub Actions** e preencha: organização `capibr`, repositório `br`, workflow
   `release.yml`, ambiente em branco.
3. **Feche a porta dos tokens**: na mesma página, em **Publishing access**, marque a opção que
   exige 2FA e não aceita tokens. Daí em diante só o workflow publica.

Sem o passo 2, o job `publish-npm` falha com erro 404 ao publicar.

### PHP no Packagist

O Packagist lê um pacote a partir de um repositório com o `composer.json` na raiz, e aqui os
pacotes PHP ficam em `packages/php/<pacote>`. Para publicar `capibr/core`, `capibr/cpf`,
`capibr/cnpj`, `capibr/pix` e `capibr/ie` falta decidir e criar a divisão em repositórios só de leitura (um
por pacote, atualizados por um workflow a cada tag `php-*`) e cadastrá-los no Packagist. Até lá,
as tags `php-core-v*`, `php-cpf-v*`, `php-cnpj-v*`, `php-pix-v*` e `php-ie-v*` marcam as versões, e os
pacotes PHP podem ser usados por um repositório `path` ou `vcs` no Composer.
