<?php

declare(strict_types=1);

namespace Capibr\ContaBancaria;

/**
 * Rich outcome of {@see ContaBancaria::validate()}.
 *
 * Mirrors the TypeScript `ContaBancariaResult` shape for parity.
 *
 * @api
 */
final readonly class ContaBancariaResult
{
    /**
     * @param bool $valid True when the agency and the account are valid, check digits included.
     * @param string|null $reason Null when valid; otherwise invalid_format, wrong_length or
     *                            bad_check_digit (the values of the core ReasonCode), or
     *                            unsupported_bank when the bank's rule is not implemented.
     * @param string|null $field The input the reason refers to (bank, agencia or conta); null
     *                           when valid.
     * @param string|null $bank The bank's three-digit COMPE code ('001'), or null when the code
     *                          is not shaped like one.
     * @param string $agencia The agency as {@see ContaBancaria::strip()} gives it.
     * @param string $conta The account as {@see ContaBancaria::strip()} gives it.
     */
    public function __construct(
        public bool $valid,
        public ?string $reason,
        public ?string $field,
        public ?string $bank,
        public string $agencia,
        public string $conta,
    ) {
    }
}
