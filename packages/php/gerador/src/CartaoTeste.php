<?php

declare(strict_types=1);

namespace Capibr\Gerador;

/**
 * A fake payment card, for tests only: it passes Luhn but no issuer ever made it.
 *
 * Mirrors the TypeScript `CartaoTeste` shape for parity.
 *
 * @api
 */
final readonly class CartaoTeste
{
    /**
     * @param string $brand One of 'visa', 'mastercard', 'amex', 'elo' and 'hipercard'.
     * @param string $expiry MM/YY, one to eight years after the reference date.
     */
    public function __construct(
        public string $number,
        public string $brand,
        public string $expiry,
    ) {
    }

    /** @return array{number: string, brand: string, expiry: string} */
    public function toArray(): array
    {
        return ['number' => $this->number, 'brand' => $this->brand, 'expiry' => $this->expiry];
    }
}
