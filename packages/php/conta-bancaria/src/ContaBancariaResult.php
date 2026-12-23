<?php

declare(strict_types=1);

namespace Capibr\ContaBancaria;

/**
 * Resultado completo de {@see ContaBancaria::validate()}.
 *
 * Espelha o formato `ContaBancariaResult` do TypeScript, para paridade.
 *
 * @api
 */
final readonly class ContaBancariaResult
{
    /**
     * @param bool $valid True quando a agência e a conta são válidas, dígitos verificadores incluídos.
     * @param string|null $reason Null quando válido; senão, invalid_format, wrong_length ou
     *                            bad_check_digit (os valores do ReasonCode do core), ou
     *                            unsupported_bank quando a regra do banco não é implementada.
     * @param string|null $field A entrada a que o motivo se refere (bank, agencia ou conta); null
     *                           quando válido.
     * @param string|null $bank O código COMPE de três dígitos do banco ('001'), ou null quando o
     *                          código não tem esse formato.
     * @param string $agencia A agência como {@see ContaBancaria::strip()} a devolve.
     * @param string $conta A conta como {@see ContaBancaria::strip()} a devolve.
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
