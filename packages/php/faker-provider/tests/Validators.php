<?php

declare(strict_types=1);

namespace Capibr\FakerProvider\Tests;

use Capibr\BankAccount\BankAccount;
use Capibr\Boleto\Boleto;
use Capibr\Cep\Cep;
use Capibr\ChaveNfe\ChaveNfe;
use Capibr\Cnh\Cnh;
use Capibr\Cnpj\Cnpj;
use Capibr\Cns\Cns;
use Capibr\Cpf\Cpf;
use Capibr\FakeData\Company;
use Capibr\FakeData\Person;
use Capibr\FakeData\Vehicle;
use Capibr\Ie\Ie;
use Capibr\Ie\StateEnum;
use Capibr\LicensePlate\LicensePlate;
use Capibr\Phone\Phone;
use Capibr\Pis\Pis;
use Capibr\Pix\Pix;
use Capibr\Renavam\Renavam;
use Capibr\Rg\Rg;
use Capibr\TituloEleitor\TituloEleitor;

/**
 * O validador da saída de cada método: o próprio pacote da Capibr do método. Espelha
 * packages/js/faker/tests/validators.ts.
 */
final class Validators
{
    /** Os nomes dos métodos, como {@see check()} os conhece. */
    public const NAMES = [
        'cpf', 'cnpj', 'ie', 'cnh', 'renavam', 'licensePlate', 'pis', 'cns', 'tituloEleitor', 'cep',
        'phone', 'boleto', 'pixKey', 'chaveNfe', 'bankAccount', 'person', 'company', 'vehicle',
    ];

    /**
     * True quando $value é o que $method deve dar para $options.
     *
     * @param array<string, mixed> $options
     */
    public static function check(string $method, mixed $value, array $options): bool
    {
        $formatted = ($options['formatted'] ?? false) === true;

        return match ($method) {
            'cpf' => Cpf::isValidValue($value) && self::masked($value) === $formatted,
            'cnpj' => Cnpj::isValidValue($value) && self::masked($value) === $formatted
                && self::hasLetter($value) === (($options['alphanumeric'] ?? false) === true),
            'ie' => isset($options['uf'])
                ? Ie::isValidValue($value, $options['uf'])
                : array_filter(StateEnum::cases(), static fn (StateEnum $uf): bool => Ie::isValidValue($value, $uf)) !== [],
            'cnh' => Cnh::isValidValue($value) && preg_match('/^\d{11}$/', $value) === 1,
            'renavam' => Renavam::isValidValue($value) && preg_match('/^\d{11}$/', $value) === 1,
            'licensePlate' => LicensePlate::validateValue($value)->meta?->pattern === (($options['old'] ?? false) ? 'old' : 'mercosul')
                && (!($options['old'] ?? false) || self::masked($value) === $formatted),
            'pis' => Pis::isValidValue($value) && self::masked($value) === $formatted,
            'cns' => Cns::isValidValue($value) && self::masked($value) === $formatted,
            'tituloEleitor' => TituloEleitor::isValidValue($value) && preg_match('/^\d{12}$/', $value) === 1,
            'cep' => Cep::isValidValue($value) && self::masked($value) === $formatted,
            'phone' => Phone::isValidValue($value)
                && Phone::infoValue($value)?->type === ($options['type'] ?? 'mobile')
                && (!isset($options['ddd']) || Phone::infoValue($value)?->ddd === $options['ddd']),
            'boleto' => Boleto::validateValue($value)->meta?->type === ($options['type'] ?? 'bank')
                && self::masked($value) === $formatted,
            'pixKey' => Pix::validateValue($value)->meta?->keyType === ($options['type'] ?? 'evp'),
            'chaveNfe' => ChaveNfe::parseValue($value)?->model === ($options['model'] ?? '55')
                && self::hasLetter(ChaveNfe::parseValue($value)->issuer) === (($options['alphanumeric'] ?? false) === true)
                && self::masked($value) === $formatted,
            'bankAccount' => self::checkAccount($value, $options, $formatted),
            'person' => self::checkPerson($value, $options, $formatted),
            'company' => self::checkCompany($value, $options, $formatted),
            'vehicle' => $value instanceof Vehicle
                && LicensePlate::validateValue($value->licensePlate)->meta?->pattern === (($options['oldPlate'] ?? false) ? 'old' : 'mercosul')
                && Renavam::isValidValue($value->renavam),
        };
    }

    /** True quando $value tem algum caractere que não é letra nem dígito. */
    private static function masked(string $value): bool
    {
        return preg_match('/[^0-9A-Z]/i', $value) === 1;
    }

    private static function hasLetter(string $value): bool
    {
        return preg_match('/[A-Z]/', $value) === 1;
    }

    /** @param array<string, mixed> $options */
    private static function checkAccount(mixed $value, array $options, bool $formatted): bool
    {
        return is_array($value)
            && array_keys($value) === ['bank', 'branch', 'account']
            && BankAccount::isValid($value['bank'], $value['branch'], $value['account'])
            && preg_match('/^\d{3}$/', $value['bank']) === 1
            && (!isset($options['bank']) || (int) $value['bank'] === (int) $options['bank'])
            && str_contains($value['account'], '-') === $formatted;
    }

    /** @param array<string, mixed> $options */
    private static function checkPerson(mixed $p, array $options, bool $formatted): bool
    {
        if (!$p instanceof Person) {
            return false;
        }
        $pix = $options['pix'] ?? null;
        $keyOk = $pix === null
            ? $p->pix === null
            : $p->pix !== null && $p->pix->type === $pix && Pix::validateValue($p->pix->key)->meta?->keyType === $pix;

        return Cpf::isValidValue($p->cpf)
            && Rg::isValidValue($p->rg)
            && Cnh::isValidValue($p->cnh)
            && TituloEleitor::isValidValue($p->tituloEleitor)
            && Pis::isValidValue($p->pis)
            && Cns::isValidValue($p->cns)
            && Cep::isValidValue($p->cep)
            && Phone::infoValue($p->phone)?->uf === $p->uf
            && Phone::infoValue($p->mobile)?->type === 'mobile'
            && (!isset($options['uf']) || $p->uf === $options['uf'])
            && (!isset($options['sex']) || $p->sex === $options['sex'])
            && (!isset($options['minAge']) || $p->age >= $options['minAge'])
            && (!isset($options['maxAge']) || $p->age <= $options['maxAge'])
            && self::masked($p->cpf) === $formatted
            && $keyOk;
    }

    /** @param array<string, mixed> $options */
    private static function checkCompany(mixed $e, array $options, bool $formatted): bool
    {
        return $e instanceof Company
            && Cnpj::isValidValue($e->cnpj)
            && Ie::isValidValue($e->ie, $e->uf)
            && Cep::isValidValue($e->cep)
            && Phone::infoValue($e->phone)?->uf === $e->uf
            && (!isset($options['uf']) || $e->uf === $options['uf'])
            && self::hasLetter($e->cnpj) === (($options['alphanumeric'] ?? false) === true)
            && self::masked($e->cnpj) === $formatted;
    }
}
