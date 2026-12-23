<?php

declare(strict_types=1);

namespace Capibr\FakeData;

/**
 * Um veículo fictício.
 *
 * Espelha o formato `Veiculo` do TypeScript, para paridade.
 *
 * @api
 */
final readonly class Veiculo
{
    /**
     * @param int $modelYear De 20 anos antes do ano de referência ao ano seguinte a ele.
     */
    public function __construct(
        public string $placa,
        public string $renavam,
        public int $modelYear,
    ) {
    }

    /** @return array{licensePlate: string, renavam: string, modelYear: int} */
    public function toArray(): array
    {
        return ['licensePlate' => $this->placa, 'renavam' => $this->renavam, 'modelYear' => $this->modelYear];
    }
}
