<?php

declare(strict_types=1);

namespace Capibr\Gerador;

/**
 * A fake person whose documents agree with each other and with the state.
 *
 * Mirrors the TypeScript `Pessoa` shape for parity.
 *
 * @api
 */
final readonly class Pessoa
{
    /**
     * @param string $sex 'F' or 'M'.
     * @param string $birthDate YYYY-MM-DD.
     * @param int $age Age in whole years on the reference date.
     * @param string $rg Shape of an RG only: no state publishes a check digit that could be confirmed.
     * @param string $tituloEleitor Carries the code of $uf in positions 9 and 10.
     * @param string $cep Inside the CEP ranges of $uf.
     * @param string $phone Landline with an area code of $uf.
     * @param string $mobile Mobile with the same area code.
     * @param string $email Built from the name, on a domain reserved for tests.
     */
    public function __construct(
        public string $name,
        public string $sex,
        public string $birthDate,
        public int $age,
        public string $cpf,
        public string $rg,
        public string $cnh,
        public string $tituloEleitor,
        public string $pis,
        public string $cns,
        public string $uf,
        public string $cep,
        public string $phone,
        public string $mobile,
        public string $email,
        public ?PixKey $pix,
    ) {
    }

    /**
     * The fields in the order of the TypeScript object, the PIX key as an array.
     *
     * @return array{name: string, sex: string, birthDate: string, age: int, cpf: string, rg: string, cnh: string, tituloEleitor: string, pis: string, cns: string, uf: string, cep: string, phone: string, mobile: string, email: string, pix: array{type: string, key: string}|null}
     */
    public function toArray(): array
    {
        return [
            'name' => $this->name,
            'sex' => $this->sex,
            'birthDate' => $this->birthDate,
            'age' => $this->age,
            'cpf' => $this->cpf,
            'rg' => $this->rg,
            'cnh' => $this->cnh,
            'tituloEleitor' => $this->tituloEleitor,
            'pis' => $this->pis,
            'cns' => $this->cns,
            'uf' => $this->uf,
            'cep' => $this->cep,
            'phone' => $this->phone,
            'mobile' => $this->mobile,
            'email' => $this->email,
            'pix' => $this->pix?->toArray(),
        ];
    }
}
