<?php

declare(strict_types=1);

namespace Capibr\Gerador;

use Capibr\Cartao\Cartao;
use Capibr\Cep\Cep;
use Capibr\Cnh\Cnh;
use Capibr\Cnpj\Cnpj;
use Capibr\Cns\Cns;
use Capibr\Core\Contracts\ReasonCode;
use Capibr\Core\Exceptions\ValidationException;
use Capibr\Core\Support\Random;
use Capibr\Cpf\Cpf;
use Capibr\Ddd\Ddd;
use Capibr\Ie\Ie;
use Capibr\Pis\Pis;
use Capibr\Pix\Pix;
use Capibr\Placa\Placa;
use Capibr\Renavam\Renavam;
use Capibr\Rg\Rg;
use Capibr\Telefone\Telefone;
use Capibr\TituloEleitor\TituloEleitor;

/**
 * Coherent fake data for tests: people, companies, vehicles and payment cards whose documents
 * pass their own package's validation and agree with the chosen state.
 *
 * Every generator takes $seed (same seed, same data, in PHP and in TypeScript), $formatted
 * (documents with a mask come masked) and $referenceDate (the day dates and ages are counted
 * from, YYYY-MM-DD; today in UTC when null).
 *
 * TypeScript equivalents (package `@capibr/gerador`):
 *
 * | PHP                         | TypeScript              |
 * |-----------------------------|-------------------------|
 * | `Gerador::pessoa(...)`      | `pessoa({...})`         |
 * | `Gerador::empresa(...)`     | `empresa({...})`        |
 * | `Gerador::veiculo(...)`     | `veiculo({...})`        |
 * | `Gerador::cartao(...)`      | `cartao({...})`         |
 * | `Gerador::withSeed($s, $f)` | `withSeed(s, f)`        |
 *
 * @api
 */
final class Gerador
{
    private const PESSOA_PIX_TYPES = ['cpf', 'email', 'phone', 'evp'];

    /**
     * A fake person: name, sex, birth date and age, CPF, RG, CNH, título de eleitor of the
     * state, PIS, CNS, CEP inside the state's ranges, landline and mobile with an area code of
     * the state, e-mail on a reserved domain and, when asked, a PIX key built from the same
     * data. Every document passes its own package's validation.
     *
     * @param string|null $uf State of residence (UF, any case); drawn when null.
     * @param string|null $sex 'F' or 'M'; drawn when null.
     * @param int $minAge Youngest age (18 to 100).
     * @param int $maxAge Oldest age (18 to 100, not below $minAge).
     * @param string|null $pix Kind of PIX key to add ('cpf', 'email', 'phone' or 'evp'); none when null.
     *
     * @throws ValidationException (reason unknown_uf) When $uf is not a Brazilian state.
     * @throws \InvalidArgumentException When another argument is out of range.
     */
    public static function pessoa(
        ?string $uf = null,
        ?string $sex = null,
        int $minAge = 18,
        int $maxAge = 80,
        ?string $pix = null,
        ?int $seed = null,
        bool $formatted = false,
        ?string $referenceDate = null,
    ): Pessoa {
        if ($sex !== null && $sex !== 'F' && $sex !== 'M') {
            throw new \InvalidArgumentException("gerador: sex must be 'F' or 'M', got \"{$sex}\"");
        }
        self::checkAge($minAge);
        self::checkAge($maxAge);
        if ($minAge > $maxAge) {
            throw new \InvalidArgumentException("gerador: minAge ({$minAge}) is above maxAge ({$maxAge})");
        }
        if ($pix !== null && !in_array($pix, self::PESSOA_PIX_TYPES)) {
            throw new \InvalidArgumentException(
                "gerador: pix must be 'cpf', 'email', 'phone' or 'evp', got \"{$pix}\"",
            );
        }
        $reference = self::referenceDay($referenceDate);

        return self::seeded($seed, static function () use ($uf, $sex, $minAge, $maxAge, $pix, $formatted, $reference): Pessoa {
            $uf = self::resolveUf($uf);
            $sex ??= Random::randomInt(0, 1) === 0 ? 'F' : 'M';
            $firstName = self::pick(Tables::FIRST_NAMES[$sex]);
            $middle = Random::randomInt(0, count(Tables::SURNAMES) - 1);
            $last = Random::randomInt(0, count(Tables::SURNAMES) - 2);
            if ($last >= $middle) {
                $last++;
            }
            $lastName = Tables::SURNAMES[$last];

            $age = Random::randomInt($minAge, $maxAge);
            $latest = Dates::minusYears($reference, $age);
            $earliest = Dates::minusYears($reference, $age + 1) + 1;
            $birth = $earliest + Random::randomInt(0, $latest - $earliest);

            $cpf = Cpf::generate($formatted);
            $rg = Rg::generate();
            $cnh = Cnh::generate();
            $tituloEleitor = self::tituloFor($uf);
            $pis = Pis::generate($formatted);
            $cns = Cns::generate($formatted);
            $cep = self::cepFor($uf, $formatted);
            $ddd = self::pick(self::dddsOf($uf));
            $phone = Telefone::generate('landline', $ddd, $formatted);
            $mobile = Telefone::generate('mobile', $ddd, $formatted);
            $email = self::fold($firstName) . '.' . self::fold($lastName) . Random::randomInt(10, 99)
                . '@' . self::pick(Tables::EMAIL_DOMAINS);

            $pixKey = $pix === null ? null : new PixKey($pix, match ($pix) {
                'cpf' => Cpf::stripValue($cpf),
                'email' => $email,
                'phone' => '+55' . Telefone::stripValue($mobile),
                default => Pix::generate('evp'),
            });

            return new Pessoa(
                name: $firstName . ' ' . Tables::SURNAMES[$middle] . ' ' . $lastName,
                sex: $sex,
                birthDate: Dates::toIso($birth),
                age: $age,
                cpf: $cpf,
                rg: $rg,
                cnh: $cnh,
                tituloEleitor: $tituloEleitor,
                pis: $pis,
                cns: $cns,
                uf: $uf,
                cep: $cep,
                phone: $phone,
                mobile: $mobile,
                email: $email,
                pix: $pixKey,
            );
        });
    }

    /**
     * A fake company: razão social and nome fantasia, CNPJ (numeric or alphanumeric),
     * Inscrição Estadual valid for the state, opening date, CEP and landline of the state and
     * an e-mail on a subdomain of example.com.
     *
     * @param string|null $uf State of the head office (UF, any case); drawn when null.
     * @param bool $alphanumeric When true, the CNPJ is alphanumeric.
     *
     * @throws ValidationException (reason unknown_uf) When $uf is not a Brazilian state.
     * @throws \InvalidArgumentException When another argument is out of range.
     */
    public static function empresa(
        ?string $uf = null,
        bool $alphanumeric = false,
        ?int $seed = null,
        bool $formatted = false,
        ?string $referenceDate = null,
    ): Empresa {
        $reference = self::referenceDay($referenceDate);

        return self::seeded($seed, static function () use ($uf, $alphanumeric, $formatted, $reference): Empresa {
            $uf = self::resolveUf($uf);
            $surname = self::pick(Tables::SURNAMES);
            $activity = self::pick(Tables::ACTIVITIES);
            $legalName = $surname . ' ' . $activity['legal'] . ' ' . self::pick(Tables::COMPANY_SUFFIXES);
            $tradeName = $activity['trade'] . ' ' . $surname;
            $cnpj = Cnpj::generate($formatted, $alphanumeric);
            $ie = Ie::generate($uf);
            $openingDate = Dates::toIso($reference - Random::randomInt(30, 14600));
            $cep = self::cepFor($uf, $formatted);
            $phone = Telefone::generate('landline', self::pick(self::dddsOf($uf)), $formatted);

            return new Empresa(
                legalName: $legalName,
                tradeName: $tradeName,
                cnpj: $cnpj,
                ie: $ie,
                uf: $uf,
                openingDate: $openingDate,
                cep: $cep,
                phone: $phone,
                email: 'contato@' . str_replace(' ', '-', self::fold($tradeName)) . '.example.com',
            );
        });
    }

    /**
     * A fake vehicle: plate (Mercosul or old layout), RENAVAM and model year.
     *
     * @param bool $oldPlate When true, the plate uses the old layout (ABC1234) instead of
     *                       Mercosul (ABC1D23).
     *
     * @throws \InvalidArgumentException When an argument is out of range.
     */
    public static function veiculo(
        bool $oldPlate = false,
        ?int $seed = null,
        bool $formatted = false,
        ?string $referenceDate = null,
    ): Veiculo {
        $year = Dates::yearOf(self::referenceDay($referenceDate));

        return self::seeded($seed, static fn (): Veiculo => new Veiculo(
            placa: Placa::generate($formatted, $oldPlate),
            renavam: Renavam::generate(),
            modelYear: Random::randomInt($year - 20, $year + 1),
        ));
    }

    /**
     * A fake payment card for tests: a number of the brand that passes Luhn, and an expiry
     * date. No issuer made it, so it pays for nothing; use it only where a test needs a
     * well-formed number.
     *
     * @param 'visa'|'mastercard'|'amex'|'elo'|'hipercard' $brand
     *
     * @throws \InvalidArgumentException When $brand is not a supported brand or another
     *                                   argument is out of range.
     */
    public static function cartao(
        string $brand = 'visa',
        ?int $seed = null,
        bool $formatted = false,
        ?string $referenceDate = null,
    ): CartaoTeste {
        $year = Dates::yearOf(self::referenceDay($referenceDate));

        return self::seeded($seed, static function () use ($brand, $formatted, $year): CartaoTeste {
            $number = Cartao::generate($brand, $formatted);
            $month = str_pad((string) Random::randomInt(1, 12), 2, '0', STR_PAD_LEFT);
            $expiryYear = str_pad((string) (($year + Random::randomInt(1, 8)) % 100), 2, '0', STR_PAD_LEFT);

            return new CartaoTeste($number, $brand, $month . '/' . $expiryYear);
        });
    }

    /**
     * Runs $fn with every draw of the Capibr generators taken from the sequence of $seed, so
     * that the same seed gives the same data, in PHP and in TypeScript. The number source of
     * {@see Random} is replaced while $fn runs and put back afterwards, even when $fn throws
     * (a source that a test set through Random::useSource() is not put back).
     *
     * @template T
     *
     * @param \Closure(): T $fn
     * @return T
     *
     * @throws \InvalidArgumentException When $seed is not within ±(2^53 - 1).
     */
    public static function withSeed(int $seed, \Closure $fn): mixed
    {
        return Seed::run($seed, $fn);
    }

    /**
     * Runs $fn with the draws of $seed, or with fresh draws when there is no seed.
     *
     * @template T
     *
     * @param \Closure(): T $fn
     * @return T
     */
    private static function seeded(?int $seed, \Closure $fn): mixed
    {
        return $seed === null ? $fn() : Seed::run($seed, $fn);
    }

    /**
     * One item of $list, drawn.
     *
     * @template T
     *
     * @param list<T> $list
     * @return T
     */
    private static function pick(array $list): mixed
    {
        return $list[Random::randomInt(0, count($list) - 1)];
    }

    /** The day dates are counted from: the given ISO date, or today. */
    private static function referenceDay(?string $value): int
    {
        return $value === null ? Dates::today() : Dates::parse($value);
    }

    /** The given state, checked, or one drawn. */
    private static function resolveUf(?string $uf): string
    {
        if ($uf === null) {
            return self::pick(Tables::UFS);
        }
        // strtoupper() changes ASCII letters only, as the TypeScript side does.
        $value = strtoupper($uf);
        if (!in_array($value, Tables::UFS)) {
            throw new ValidationException('gerador', ReasonCode::UnknownUf, $value);
        }

        return $value;
    }

    /** Lowercase ASCII form of a name of the tables, for e-mail addresses. */
    private static function fold(string $value): string
    {
        return strtr(strtolower($value), Tables::FOLD);
    }

    /** A CEP inside the ranges of $uf: each five-digit prefix of the ranges is equally likely. */
    private static function cepFor(string $uf, bool $formatted): string
    {
        $ranges = Tables::CEP_RANGES[$uf];
        $total = 0;
        foreach ($ranges as [$low, $high]) {
            $total += $high - $low + 1;
        }
        $offset = Random::randomInt(0, $total - 1);
        foreach ($ranges as [$low, $high]) {
            if ($offset <= $high - $low) {
                break;
            }
            $offset -= $high - $low + 1;
        }
        $cep = str_pad((string) ($low + $offset), 5, '0', STR_PAD_LEFT) . Random::randomDigits(3);

        return $formatted ? Cep::formatValue($cep) : $cep;
    }

    /**
     * The area codes whose own state is $uf (61 belongs to DF, though it reaches Goiás too).
     *
     * @return list<string>
     */
    private static function dddsOf(string $uf): array
    {
        $codes = [];
        foreach (Ddd::all() as $entry) {
            if ($entry->uf === $uf) {
                $codes[] = $entry->ddd;
            }
        }

        return $codes;
    }

    /** A título de eleitor issued in $uf: titles are drawn until one carries the state's code. */
    private static function tituloFor(string $uf): string
    {
        $code = Tables::TITULO_UF_CODES[$uf];
        do {
            $titulo = TituloEleitor::generate();
        } while (substr($titulo, 8, 2) !== $code);

        return $titulo;
    }

    private static function checkAge(int $age): void
    {
        if ($age < 18 || $age > 100) {
            throw new \InvalidArgumentException("gerador: ages must be integers from 18 to 100, got {$age}");
        }
    }
}
