<?php

declare(strict_types=1);

namespace Capibr\Boleto;

/**
 * Tudo o que o próprio número diz de um boleto válido, como {@see Boleto::parse()} devolve.
 *
 * Os campos espelham a interface `BoletoInfo` do TypeScript; {@see toArray()} dá as mesmas
 * chaves e valores do objeto TypeScript.
 *
 * @api
 */
final readonly class BoletoInfo
{
    public function __construct(
        /** 'bank' (cobrança bancária) ou 'collection' (concessionárias, tributos e outros convênios). */
        public string $type,
        /** O código de barras de 44 dígitos. */
        public string $barcode,
        /** A linha digitável, só dígitos: 47 dígitos (bancário) ou 48 (arrecadação). */
        public string $digitableLine,
        /** Bancário: o código do banco de 3 dígitos (posições 1 a 3 do código de barras). Null na arrecadação. */
        public ?string $bankCode,
        /** Bancário: o código da moeda (posição 4): '9' é o real e '0', outra moeda; nenhum outro é válido. Null na arrecadação. */
        public ?string $currencyCode,
        /** Bancário: o fator de vencimento (posições 6 a 9). Null na arrecadação. */
        public ?int $dueFactor,
        /**
         * Bancário: a data de vencimento (Y-m-d) do fator no ciclo que começou em 2025-02-22;
         * null quando o fator é menor que 1000 (0000 significa sem vencimento) e na arrecadação.
         */
        public ?string $dueDate,
        /**
         * O valor em centavos: posições 10 a 19 no bancário; posições 5 a 15 na arrecadação quando
         * o identificador de valor é 6 ou 8 (um valor em reais); senão, null.
         */
        public ?int $amountInCents,
        /** Arrecadação: o segmento (posição 2). Null no bancário. */
        public ?int $segment,
        /** Arrecadação: o nome do segmento como a FEBRABAN o lista. Null no bancário. */
        public ?string $segmentName,
        /** Arrecadação: o identificador de valor (posição 3: 6, 7, 8 ou 9). Null no bancário. */
        public ?int $valueIdentifier,
        /** Bancário: o campo livre do banco (posições 20 a 44). Null na arrecadação. */
        public ?string $freeField,
    ) {
    }

    /**
     * Os campos como array, com os nomes de propriedade do TypeScript.
     *
     * @return array{
     *     type: string,
     *     barcode: string,
     *     digitableLine: string,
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
            'digitableLine' => $this->digitableLine,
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
