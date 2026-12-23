# Política de segurança

## Versões com suporte

Só a versão mais recente de cada pacote recebe correções de segurança.

| Pacote                 | Versão | Suporte |
| ---------------------- | ------ | :-----: |
| `@capibr/core` (JS/TS) | 0.x    |   Sim   |
| `@capibr/cpf` (JS/TS)  | 0.x    |   Sim   |
| `capibr/core` (PHP)    | 0.x    |   Sim   |
| `capibr/cpf` (PHP)     | 0.x    |   Sim   |

## Como reportar uma vulnerabilidade

Use o **reporte privado de vulnerabilidades** do GitHub:

1. Abra [Security, Report a vulnerability](https://github.com/capibr/br/security/advisories/new)
   neste repositório.
2. Descreva o problema, os passos para reproduzir, os pacotes e versões afetados e o impacto
   possível.

**Não** abra uma issue pública para problemas de segurança.

### O que esperar

- **Confirmação de recebimento**: em até 48 horas.
- **Primeira avaliação**: em até 7 dias.
- **Correção**: em até 90 dias, quando se aplicar.

Seguimos a divulgação coordenada: pedimos que você não divulgue a vulnerabilidade antes de a
correção sair ou de passarem os 90 dias.

## Escopo

**Dentro do escopo**:

- Execução de código ou injeção durante a validação ou a formatação.
- Negação de serviço (consumo excessivo de recursos ou travamentos).
- Exposição indevida de dados.

**Fora do escopo**:

- Bugs sem impacto de segurança (resultado errado sem risco).
- Pedidos de funcionalidade ou problemas de usabilidade.
- Problemas em `devDependencies` ou `require-dev`.
