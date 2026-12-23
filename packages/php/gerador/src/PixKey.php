<?php

declare(strict_types=1);

namespace Capibr\Gerador;

/**
 * A PIX key of a generated person.
 *
 * Mirrors the TypeScript `PixKey` shape for parity.
 *
 * @api
 */
final readonly class PixKey
{
    /**
     * @param string $type One of 'cpf', 'email', 'phone' and 'evp'.
     * @param string $key The key as PIX takes it, unmasked (a phone key is +55 and the number).
     */
    public function __construct(
        public string $type,
        public string $key,
    ) {
    }

    /** @return array{type: string, key: string} */
    public function toArray(): array
    {
        return ['type' => $this->type, 'key' => $this->key];
    }
}
