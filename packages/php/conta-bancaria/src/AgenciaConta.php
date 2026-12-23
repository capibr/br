<?php

declare(strict_types=1);

namespace Capibr\ContaBancaria;

/**
 * An agency and an account, as {@see ContaBancaria::format()} and
 * {@see ContaBancaria::generate()} give them.
 *
 * Mirrors the TypeScript `AgenciaConta` shape for parity.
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
