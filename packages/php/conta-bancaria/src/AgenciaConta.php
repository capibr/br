<?php

declare(strict_types=1);

namespace Capibr\ContaBancaria;

/**
 * Uma agência e uma conta, como {@see ContaBancaria::format()} e
 * {@see ContaBancaria::generate()} as devolvem.
 *
 * Espelha o formato `AgenciaConta` do TypeScript, para paridade.
 *
 * @api
 */
final readonly class AgenciaConta
{
    public function __construct(
        public string $agencia,
        public string $conta,
    ) {
    }
}
