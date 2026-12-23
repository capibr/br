<?php

declare(strict_types=1);

namespace Capibr\PixCopiaECola;

/**
 * The fields of a valid PIX copia e cola (BR Code), as {@see PixCopiaECola::parse()} returns
 * them.
 *
 * The fields mirror the TypeScript `PixCopiaEColaInfo` interface; {@see toArray()} gives the
 * same keys and values as the TypeScript object.
 *
 * @api
 */
final readonly class PixCopiaEColaInfo
{
    public function __construct(
        /** 'static' (a PIX key, field 26-01) or 'dynamic' (a payload URL, field 26-25). */
        public string $type,
        /** Field 01, Point of Initiation Method: '11' (static), '12' (single use) or null. */
        public ?string $pointOfInitiationMethod,
        /** Field 26-01, the PIX key, or null when the code has none. */
        public ?string $key,
        /** The type of the key ('cpf', 'cnpj', 'email', 'phone' or 'evp'), or null. */
        public ?string $keyType,
        /** Field 26-25, the payload URL without the protocol, or null. */
        public ?string $url,
        /** Field 26-02, the free text for the payer, or null. */
        public ?string $infoAdicional,
        /** Field 26-03, the ISPB of the cash-out facilitator (Pix Saque), or null. */
        public ?string $fss,
        /** Field 52, Merchant Category Code ('0000' when not informed). */
        public string $merchantCategoryCode,
        /** Field 53, Transaction Currency ('986', the real). */
        public string $transactionCurrency,
        /** Field 54, Transaction Amount as written in the code ('100.50'), or null. */
        public ?string $amount,
        /** Field 58, Country Code ('BR'). */
        public string $countryCode,
        /** Field 59, Merchant Name (the payee). */
        public string $merchantName,
        /** Field 60, Merchant City. */
        public string $merchantCity,
        /** Field 61, Postal Code, or null. */
        public ?string $postalCode,
        /** Field 62-05, the transaction id, or null when absent or '***' (no id). */
        public ?string $txid,
        /** Field 63, the CRC16 as written in the code. */
        public string $crc,
    ) {
    }

    /**
     * The fields as an array with the TypeScript property names.
     *
     * @return array{
     *     type: string,
     *     pointOfInitiationMethod: ?string,
     *     key: ?string,
     *     keyType: ?string,
     *     url: ?string,
     *     infoAdicional: ?string,
     *     fss: ?string,
     *     merchantCategoryCode: string,
     *     transactionCurrency: string,
     *     amount: ?string,
     *     countryCode: string,
     *     merchantName: string,
     *     merchantCity: string,
     *     postalCode: ?string,
     *     txid: ?string,
     *     crc: string,
     * }
     */
    public function toArray(): array
    {
        return [
            'type' => $this->type,
            'pointOfInitiationMethod' => $this->pointOfInitiationMethod,
            'key' => $this->key,
            'keyType' => $this->keyType,
            'url' => $this->url,
            'infoAdicional' => $this->infoAdicional,
            'fss' => $this->fss,
            'merchantCategoryCode' => $this->merchantCategoryCode,
            'transactionCurrency' => $this->transactionCurrency,
            'amount' => $this->amount,
            'countryCode' => $this->countryCode,
            'merchantName' => $this->merchantName,
            'merchantCity' => $this->merchantCity,
            'postalCode' => $this->postalCode,
            'txid' => $this->txid,
            'crc' => $this->crc,
        ];
    }
}
