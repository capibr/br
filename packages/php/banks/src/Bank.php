<?php

declare(strict_types=1);

namespace Capibr\Banks;

/**
 * Um participante do STR (Sistema de Transferência de Reservas), pela lista do Banco Central.
 *
 * Espelha a interface `Bank` do TypeScript; {@see toArray()} dá as mesmas chaves.
 *
 * @api
 */
final readonly class Bank
{
    /**
     * @param string $ispb O ISPB de 8 dígitos, o identificador do participante no sistema de
     *                     pagamentos ('00000000').
     * @param string $shortName O nome reduzido, como a lista o traz ('BCO DO BRASIL S.A.').
     * @param string|null $code O código de três dígitos (o antigo código COMPE, '001'), ou null
     *                          para um participante sem ele: os sistemas do Banco Central e as
     *                          câmaras (Selic, CIP, B3), que a lista marca com 'n/a' ou '0'.
     * @param bool $compe True quando o participante está na Compe.
     * @param string $mainAccess O acesso principal ao STR: 'RSFN' ou 'Internet'.
     * @param string $fullName O nome completo, como a lista o traz.
     * @param string $startDate O início da operação, Y-m-d.
     */
    public function __construct(
        public string $ispb,
        public string $shortName,
        public ?string $code,
        public bool $compe,
        public string $mainAccess,
        public string $fullName,
        public string $startDate,
    ) {
    }

    /**
     * As chaves e os valores do TypeScript.
     *
     * @return array{ispb: string, shortName: string, code: string|null, compe: bool, mainAccess: string, fullName: string, startDate: string}
     */
    public function toArray(): array
    {
        return [
            'ispb' => $this->ispb,
            'shortName' => $this->shortName,
            'code' => $this->code,
            'compe' => $this->compe,
            'mainAccess' => $this->mainAccess,
            'fullName' => $this->fullName,
            'startDate' => $this->startDate,
        ];
    }
}
