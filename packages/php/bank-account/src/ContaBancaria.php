<?php

declare(strict_types=1);

namespace Capibr\ContaBancaria;

use Capibr\Core\Contracts\ReasonCode;
use Capibr\Core\Support\Random;

/**
 * Dígitos verificadores de agência e conta dos bancos que publicam a própria regra:
 * Banco do Brasil (001), Santander (033), Bradesco (237) e Itaú (341).
 *
 * Funções estáticas que espelham as do TypeScript:
 *
 * | PHP                                              | TypeScript                       |
 * | ------------------------------------------------ | -------------------------------- |
 * | `ContaBancaria::validate($bank, $ag, $conta)`    | `validate(bank, ag, conta)`      |
 * | `ContaBancaria::isValid($bank, $ag, $conta)`     | `isValid(bank, ag, conta)`       |
 * | `ContaBancaria::format($bank, $ag, $conta)`      | `format(bank, ag, conta)`        |
 * | `ContaBancaria::strip($value)`                   | `strip(value)`                   |
 * | `ContaBancaria::generate($bank, $formatted)`     | `generate(bank, formatted)`      |
 * | `ContaBancaria::supportedBanks()`                | `supportedBanks()`               |
 * | `ContaBancaria::isSupported($bank)`              | `isSupported(bank)`              |
 *
 * @api
 */
final class ContaBancaria
{
    /** O motivo dado para um banco cuja regra de dígito verificador este pacote não implementa. */
    public const UNSUPPORTED_BANK = 'unsupported_bank';

    /**
     * Valida a agência e a conta de um banco, dígitos verificadores incluídos.
     *
     * O banco escolhe a regra (veja {@see supportedBanks()}); um banco cuja regra este pacote
     * não implementa é unsupported_bank, nunca válido. A agência é verificada primeiro, depois
     * a conta, cada uma pelo formato, pelo tamanho e por fim pelo dígito verificador; `field`
     * diz a qual delas o motivo se refere.
     *
     * @param int|string $bank O código COMPE como inteiro (1) ou string ('001').
     * @param string $agencia A agência, com o dígito verificador quando a agência do banco tem um
     *                        ('1234-3' no Banco do Brasil, '1234' no Itaú).
     * @param string $conta A conta com o dígito verificador ('12345-6'); os zeros à esquerda
     *                      podem ser omitidos.
     */
    public static function validate(int|string $bank, string $agencia, string $conta): ContaBancariaResult
    {
        $ag = self::strip($agencia);
        $ct = self::strip($conta);
        $code = self::normalizeBank($bank);
        $result = fn (?string $reason, ?string $field): ContaBancariaResult => new ContaBancariaResult(
            $reason === null,
            $reason,
            $field,
            $code,
            $ag,
            $ct,
        );

        $rule = self::ruleOf($bank);
        if ($rule === null) {
            return $result(self::UNSUPPORTED_BANK, 'bank');
        }
        $agency = self::readAgency($rule, $ag);
        if (is_string($agency)) {
            return $result($agency, 'agencia');
        }
        $account = self::readAccount($rule, $ct);
        if (is_string($account)) {
            return $result($account, 'conta');
        }
        /** @var string $code */
        if ($rule['agencyHasDv'] && !in_array($agency['dv'], Rules::agencyDv($code, $agency['number']), true)) {
            return $result(ReasonCode::BadCheckDigit->value, 'agencia');
        }
        if (!in_array($account['dv'], Rules::accountDv($code, $agency['number'], $account['number']), true)) {
            return $result(ReasonCode::BadCheckDigit->value, 'conta');
        }

        return $result(null, null);
    }

    /** True quando a agência e a conta de $bank são válidas, dígitos verificadores incluídos. */
    public static function isValid(int|string $bank, string $agencia, string $conta): bool
    {
        return self::validate($bank, $agencia, $conta)->valid;
    }

    /**
     * A agência e a conta no layout do banco: o número completado com zeros até o tamanho do
     * banco, depois um hífen e o dígito verificador (agencia '1234-3', conta '00012345-5').
     * Melhor esforço, não confere os dígitos: um campo que não pode ser lido, ou os dois campos
     * de um banco não suportado, voltam como {@see strip()} os devolve.
     */
    public static function format(int|string $bank, string $agencia, string $conta): AgenciaConta
    {
        $ag = self::strip($agencia);
        $ct = self::strip($conta);
        $rule = self::ruleOf($bank);
        if ($rule === null) {
            return new AgenciaConta($ag, $ct);
        }
        $agency = self::readAgency($rule, $ag);
        $account = self::readAccount($rule, $ct);

        return new AgenciaConta(
            is_string($agency) ? $ag : self::mask($agency),
            is_string($account) ? $ct : self::mask($account),
        );
    }

    /**
     * Remove espaços em branco ASCII, pontos e hífens e põe as letras ASCII em maiúsculas
     * ('1234-x' dá '1234X'). Qualquer outro caractere é mantido, para que a validação o aponte
     * como invalid_format.
     */
    public static function strip(string $value): string
    {
        return strtoupper(preg_replace('/[\x09-\x0D\x20.\-]/', '', $value) ?? '');
    }

    /**
     * Gera uma agência e uma conta válidas de um banco suportado, para dados de teste. Um
     * dígito verificador do Bradesco que pode ser 0 ou P sai como 0.
     *
     * @param bool $formatted Quando true, devolve-as como {@see format()}; senão, sem máscara.
     * @throws \InvalidArgumentException Quando o banco não é suportado.
     */
    public static function generate(int|string $bank, bool $formatted = false): AgenciaConta
    {
        $rule = self::ruleOf($bank);
        if ($rule === null) {
            throw new \InvalidArgumentException('conta-bancaria: unsupported bank ' . json_encode($bank, JSON_THROW_ON_ERROR));
        }
        /** @var string $code */
        $code = self::normalizeBank($bank);
        $agency = Random::randomDigits(4);
        $account = Random::randomDigits($rule['accountLength']);
        $agencia = $rule['agencyHasDv'] ? $agency . Rules::agencyDv($code, $agency)[0] : $agency;
        $conta = $account . Rules::accountDv($code, $agency, $account)[0];

        return $formatted ? self::format($bank, $agencia, $conta) : new AgenciaConta($agencia, $conta);
    }

    /**
     * Os códigos COMPE dos bancos cujos dígitos verificadores este pacote confere, em ordem crescente.
     *
     * @return list<string>
     */
    public static function supportedBanks(): array
    {
        // Chaves string numéricas ('237') voltam como inteiros: converte-as de volta em códigos.
        return array_map(strval(...), array_keys(Rules::BANKS));
    }

    /** True quando $bank é um de {@see supportedBanks()} (1, '001', ' 341 '). */
    public static function isSupported(int|string $bank): bool
    {
        return self::ruleOf($bank) !== null;
    }

    /**
     * Lê um código de banco como foi digitado: um inteiro, ou uma string de 1 a 3 dígitos com
     * espaços em branco ASCII opcionais (' 1 ', '001'), removidos em qualquer posição. Devolve o
     * código de três dígitos completado com zeros, ou null quando o valor não tem esse formato.
     */
    private static function normalizeBank(int|string $bank): ?string
    {
        $value = preg_replace('/[\x09-\x0D\x20]/', '', (string) $bank) ?? '';

        return preg_match('/^\d{1,3}$/', $value) === 1 ? str_pad($value, 3, '0', STR_PAD_LEFT) : null;
    }

    /**
     * A regra de um banco suportado, ou null.
     *
     * @return array{accountLength: int, letter: string|null, agencyHasDv: bool}|null
     */
    private static function ruleOf(int|string $bank): ?array
    {
        $code = self::normalizeBank($bank);

        return $code === null ? null : (Rules::BANKS[$code] ?? null);
    }

    /**
     * O número de uma agência ou conta, completado com zeros até $max dígitos, com o dígito verificador.
     *
     * @return array{number: string, dv: string|null}|string
     */
    private static function readNumber(string $number, ?string $dv, int $min, int $max): array|string
    {
        if (preg_match('/\D/', $number) === 1) {
            return ReasonCode::InvalidFormat->value;
        }
        $length = strlen($number);
        if ($length < $min || $length > $max) {
            return ReasonCode::WrongLength->value;
        }

        return ['number' => str_pad($number, $max, '0', STR_PAD_LEFT), 'dv' => $dv];
    }

    /**
     * Separa uma agência ou conta já limpa em número (completado com zeros até $max dígitos) e
     * dígito verificador, ou dá o motivo de não poder lê-la: wrong_length quando está vazia ou
     * o número tem menos de $min ou mais de $max dígitos; invalid_format quando o número tem um
     * caractere que não é dígito ou o dígito verificador não é dígito nem $letter.
     *
     * @return array{number: string, dv: string|null}|string
     */
    private static function readField(string $value, bool $hasDv, ?string $letter, int $min, int $max): array|string
    {
        if (!$hasDv) {
            return self::readNumber($value, null, $min, $max);
        }
        if ($value === '') {
            return ReasonCode::WrongLength->value;
        }
        $dv = substr($value, -1);
        if (!ctype_digit($dv) && $dv !== $letter) {
            return ReasonCode::InvalidFormat->value;
        }

        return self::readNumber(substr($value, 0, -1), $dv, $min, $max);
    }

    /**
     * @param array{accountLength: int, letter: string|null, agencyHasDv: bool} $rule
     * @return array{number: string, dv: string|null}|string
     */
    private static function readAgency(array $rule, string $value): array|string
    {
        return self::readField($value, $rule['agencyHasDv'], $rule['letter'], 4, 4);
    }

    /**
     * @param array{accountLength: int, letter: string|null, agencyHasDv: bool} $rule
     * @return array{number: string, dv: string|null}|string
     */
    private static function readAccount(array $rule, string $value): array|string
    {
        return self::readField($value, true, $rule['letter'], 1, $rule['accountLength']);
    }

    /** @param array{number: string, dv: string|null} $field */
    private static function mask(array $field): string
    {
        return $field['dv'] === null ? $field['number'] : $field['number'] . '-' . $field['dv'];
    }
}
