#!/usr/bin/env bash
# Gate de mutação de um pacote Python: rode em packages/python/<name>.
#
# O mutmut sai com 0 mesmo quando sobram mutantes vivos, então este script lê os resultados
# e falha a menos que todos tenham morrido (o mesmo piso de 100% do minMsi do Infection no PHP).
set -euo pipefail

rm -rf mutants
mutmut run

# `mutmut results` lista todo mutante que não morreu (sobrevivente, timeout, suspeito, sem
# testes, pulado); uma lista vazia quer dizer que todos morreram.
not_killed="$(mutmut results 2>/dev/null | grep -E '^\s+\S+: ' || true)"
total="$(mutmut results --all true 2>/dev/null | grep -cE '^\s+\S+: ' || true)"

if [[ -n "$not_killed" ]]; then
    echo "Mutants not killed:"
    echo "$not_killed"
    echo "Run 'mutmut show <name>' to see each one."
    exit 1
fi

echo "Mutation score: ${total}/${total} killed (100%)."
