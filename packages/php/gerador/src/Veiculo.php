<?php

declare(strict_types=1);

namespace Capibr\Gerador;

/**
 * A fake vehicle.
 *
 * Mirrors the TypeScript `Veiculo` shape for parity.
 *
 * @api
 */
final readonly class Veiculo
{
    /**
     * @param int $modelYear From 20 years before the reference year to the year after it.
     */
    public function __construct(
        public string $placa,
        public string $renavam,
        public int $modelYear,
    ) {
    }

    /** @return array{placa: string, renavam: string, modelYear: int} */
    public function toArray(): array
    {
        return ['placa' => $this->placa, 'renavam' => $this->renavam, 'modelYear' => $this->modelYear];
    }
}
