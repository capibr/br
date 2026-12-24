<?php

declare(strict_types=1);

namespace Capibr\Ncm;

/**
 * Um item da Nomenclatura Comum do Mercosul, de qualquer nível da tabela.
 *
 * Espelha o formato `NcmItem` do TypeScript, para paridade.
 *
 * @api
 */
final readonly class NcmItem
{
    /**
     * @param string $code O código só em dígitos, por exemplo '01012100' (de 2 a 8 dígitos,
     *                     conforme o nível).
     * @param string $formatted O código com os pontos da tabela oficial, por exemplo '0101.21.00'.
     * @param string $description A descrição do item, como a tabela oficial a escreve, sem os
     *                            travessões do recuo.
     */
    public function __construct(
        public string $code,
        public string $formatted,
        public string $description,
    ) {
    }

    /**
     * As chaves do TypeScript.
     *
     * @return array{code: string, formatted: string, description: string}
     */
    public function toArray(): array
    {
        return ['code' => $this->code, 'formatted' => $this->formatted, 'description' => $this->description];
    }
}
