<?php

declare(strict_types=1);

namespace Capibr\Boleto;

/**
 * Everything the number itself says about a valid boleto, as {@see Boleto::parse()} returns it.
 *
 * The fields mirror the TypeScript `BoletoInfo` interface; {@see toArray()} gives the same
 * keys and values as the TypeScript object.
 *
 * @api
 */
final readonly class BoletoInfo
{
    public function __construct(
        /** 'bancario' (bank collection) or 'arrecadacao' (utilities, taxes and other agreements). */
        public string $type,
        /** The 44-digit barcode. */
        public string $barcode,
        /** The typeable line, digits only: 47 digits (bancário) or 48 (arrecadação). */
        public string $linhaDigitavel,
        /** Bancário: the 3-digit bank code (barcode positions 1 to 3). Null for arrecadação. */
        public ?string $bankCode,
        /** Bancário: the currency code (position 4, 9 is the real). Null for arrecadação. */
        public ?string $currencyCode,
        /** Bancário: the due-date factor (positions 6 to 9). Null for arrecadação. */
        public ?int $dueFactor,
        /**
         * Bancário: the due date (Y-m-d) of the factor in the cycle that started on
         * 2025-02-22; null when the factor is below 1000 (0000 means no due date) and for
         * arrecadação.
         */
        public ?string $dueDate,
        /**
         * The amount in cents: positions 10 to 19 for bancário; positions 5 to 15 for
         * arrecadação when the value identifier is 6 or 8 (an amount in reais), else null.
         */
        public ?int $amountInCents,
        /** Arrecadação: the segment (position 2). Null for bancário. */
        public ?int $segment,
        /** Arrecadação: the segment name as FEBRABAN lists it. Null for bancário. */
        public ?string $segmentName,
        /** Arrecadação: the value identifier (position 3: 6, 7, 8 or 9). Null for bancário. */
        public ?int $valueIdentifier,
        /** Bancário: the free field of the bank (positions 20 to 44). Null for arrecadação. */
        public ?string $freeField,
    ) {
    }

    /**
     * The fields as an array with the TypeScript property names.
     *
     * @return array{
     *     type: string,
     *     barcode: string,
     *     linhaDigitavel: string,
     *     bankCode: ?string,
     *     currencyCode: ?string,
     *     dueFactor: ?int,
     *     dueDate: ?string,
     *     amountInCents: ?int,
     *     segment: ?int,
     *     segmentName: ?string,
     *     valueIdentifier: ?int,
     *     freeField: ?string,
     * }
     */
    public function toArray(): array
    {
        return [
            'type' => $this->type,
            'barcode' => $this->barcode,
            'linhaDigitavel' => $this->linhaDigitavel,
            'bankCode' => $this->bankCode,
            'currencyCode' => $this->currencyCode,
            'dueFactor' => $this->dueFactor,
            'dueDate' => $this->dueDate,
            'amountInCents' => $this->amountInCents,
            'segment' => $this->segment,
            'segmentName' => $this->segmentName,
            'valueIdentifier' => $this->valueIdentifier,
            'freeField' => $this->freeField,
        ];
    }
}
