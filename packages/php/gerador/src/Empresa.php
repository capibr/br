<?php

declare(strict_types=1);

namespace Capibr\Gerador;

/**
 * A fake company whose documents agree with each other and with the state.
 *
 * Mirrors the TypeScript `Empresa` shape for parity.
 *
 * @api
 */
final readonly class Empresa
{
    /**
     * @param string $legalName Razão social.
     * @param string $tradeName Nome fantasia.
     * @param string $ie Inscrição Estadual valid for $uf, unmasked.
     * @param string $openingDate YYYY-MM-DD, from 30 days to about 40 years before the reference date.
     * @param string $email On a subdomain of example.com, reserved for tests.
     */
    public function __construct(
        public string $legalName,
        public string $tradeName,
        public string $cnpj,
        public string $ie,
        public string $uf,
        public string $openingDate,
        public string $cep,
        public string $phone,
        public string $email,
    ) {
    }

    /**
     * The fields in the order of the TypeScript object.
     *
     * @return array{legalName: string, tradeName: string, cnpj: string, ie: string, uf: string, openingDate: string, cep: string, phone: string, email: string}
     */
    public function toArray(): array
    {
        return [
            'legalName' => $this->legalName,
            'tradeName' => $this->tradeName,
            'cnpj' => $this->cnpj,
            'ie' => $this->ie,
            'uf' => $this->uf,
            'openingDate' => $this->openingDate,
            'cep' => $this->cep,
            'phone' => $this->phone,
            'email' => $this->email,
        ];
    }
}
