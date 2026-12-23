<?php

declare(strict_types=1);

namespace Capibr\Telefone;

/**
 * What a valid number is: its kind, and its area code and state when it has one.
 *
 * Mirrors the TypeScript `TelefoneInfo` shape for parity.
 *
 * @api
 */
final readonly class TelefoneInfo
{
    /**
     * @param string $type One of the Telefone::TYPES.
     * @param string|null $ddd The two-digit area code (Código Nacional), or null for numbers
     *                         without one.
     * @param string|null $uf The state the area code belongs to, or null for numbers without one.
     */
    public function __construct(
        public string $type,
        public ?string $ddd,
        public ?string $uf,
    ) {
    }
}
