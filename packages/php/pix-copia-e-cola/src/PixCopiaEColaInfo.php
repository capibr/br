<?php

declare(strict_types=1);

namespace Capibr\PixCopiaECola;

/**
 * Os campos de um PIX copia e cola (BR Code) válido, como {@see PixCopiaECola::parse()}
 * os devolve.
 *
 * Os campos espelham a interface `PixCopiaEColaInfo` do TypeScript; {@see toArray()} dá as
 * mesmas chaves e valores do objeto TypeScript.
 *
 * @api
 */
final readonly class PixCopiaEColaInfo
{
    public function __construct(
        /** 'static' (uma chave PIX, campo 26-01) ou 'dynamic' (uma URL de payload, campo 26-25). */
        public string $type,
        /** Campo 01, Point of Initiation Method: '11' (estático), '12' (uso único) ou null. */
        public ?string $pointOfInitiationMethod,
        /** Campo 26-01, a chave PIX, ou null quando o código não tem uma. */
        public ?string $key,
        /** O tipo da chave ('cpf', 'cnpj', 'email', 'phone' ou 'evp'), ou null. */
        public ?string $keyType,
        /** Campo 26-25, a URL do payload sem o protocolo, ou null. */
        public ?string $url,
        /** Campo 26-02, o texto livre para o pagador, ou null. */
        public ?string $additionalInfo,
        /** Campo 26-03, o ISPB do facilitador de saque (Pix Saque), ou null. */
        public ?string $fss,
        /** Campo 52, Merchant Category Code ('0000' quando não informado). */
        public string $merchantCategoryCode,
        /** Campo 53, Transaction Currency ('986', o real). */
        public string $transactionCurrency,
        /** Campo 54, Transaction Amount como escrito no código ('100.50'), ou null. */
        public ?string $amount,
        /** Campo 58, Country Code ('BR'). */
        public string $countryCode,
        /** Campo 59, Merchant Name (o recebedor). */
        public string $merchantName,
        /** Campo 60, Merchant City. */
        public string $merchantCity,
        /** Campo 61, Postal Code, ou null. */
        public ?string $postalCode,
        /** Campo 62-05, o identificador da transação, ou null quando ausente ou '***' (sem identificador). */
        public ?string $txid,
        /** Campo 63, o CRC16 como escrito no código. */
        public string $crc,
    ) {
    }

    /**
     * Os campos como array, com os nomes de propriedade do TypeScript.
     *
     * @return array{
     *     type: string,
     *     pointOfInitiationMethod: ?string,
     *     key: ?string,
     *     keyType: ?string,
     *     url: ?string,
     *     additionalInfo: ?string,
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
            'additionalInfo' => $this->additionalInfo,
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
