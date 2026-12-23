<?php

declare(strict_types=1);

namespace Capibr\Telefone;

/**
 * O que é um número válido: seu tipo e, quando tem, o código de área e o estado.
 *
 * Espelha o formato `TelefoneInfo` do TypeScript, para paridade.
 *
 * @api
 */
final readonly class TelefoneInfo
{
    /**
     * @param string $type Um dos Telefone::TYPES.
     * @param string|null $ddd O código de área de dois dígitos (Código Nacional), ou null para
     *                         números sem um.
     * @param string|null $uf O estado a que o código de área pertence, ou null para números sem um.
     */
    public function __construct(
        public string $type,
        public ?string $ddd,
        public ?string $uf,
    ) {
    }
}
