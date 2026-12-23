<?php

declare(strict_types=1);

namespace Capibr\FakerProvider;

use Capibr\Boleto\Boleto;
use Capibr\Cep\Cep;
use Capibr\ChaveNfe\ChaveNfe;
use Capibr\Cnh\Cnh;
use Capibr\Cnpj\Cnpj;
use Capibr\Cns\Cns;
use Capibr\ContaBancaria\ContaBancaria;
use Capibr\Core\Support\Random;
use Capibr\Cpf\Cpf;
use Capibr\Gerador\Empresa;
use Capibr\Gerador\Gerador;
use Capibr\Gerador\Pessoa;
use Capibr\Gerador\Veiculo;
use Capibr\Ie\Ie;
use Capibr\Ie\StateEnum;
use Capibr\Pis\Pis;
use Capibr\Pix\Pix;
use Capibr\Placa\Placa;
use Capibr\Renavam\Renavam;
use Capibr\Telefone\Telefone;
use Capibr\TituloEleitor\TituloEleitor;
use Faker\Provider\Base;

/**
 * Brazilian document generators for fakerphp/faker, backed by the Capibr packages. Every value
 * passes its own Capibr validator and is drawn from the Faker generator, so after
 * `$faker->seed($n)` the same calls give the same values:
 *
 *     $faker = Faker\Factory::create('pt_BR');
 *     $faker->addProvider(new CapibrProvider($faker));
 *     $faker->seed(42);
 *     $faker->cpf(formatted: true);
 *
 * Added after the pt_BR providers, its `cpf()` and `cnpj()` take their place, unmasked by
 * default like every Capibr generator. The options have the same names as in the TypeScript
 * plugin `@capibr/faker`, whose methods take them as an options object.
 *
 * @api
 */
class CapibrProvider extends Base
{
    /** A valid CPF ({@see Cpf::generate()}). */
    public function cpf(bool $formatted = false): string
    {
        return $this->withFaker(static fn (): string => Cpf::generate($formatted));
    }

    /** A valid CNPJ, numeric or alphanumeric ({@see Cnpj::generate()}). */
    public function cnpj(bool $formatted = false, bool $alphanumeric = false): string
    {
        return $this->withFaker(static fn (): string => Cnpj::generate($formatted, $alphanumeric));
    }

    /**
     * A valid Inscrição Estadual of $uf, or of a state drawn among the 27 ({@see Ie::generate()}).
     *
     * @param StateEnum|int|string|null $uf UF (any case), IBGE code or {@see StateEnum}; drawn when null.
     *
     * @throws \Capibr\Ie\InvalidStateRuleException When $uf is not a Brazilian state.
     */
    public function ie(StateEnum|int|string|null $uf = null): string
    {
        return $this->withFaker(static function () use ($uf): string {
            $states = StateEnum::cases();

            return Ie::generate($uf ?? $states[Random::randomInt(0, count($states) - 1)]);
        });
    }

    /** A valid CNH registration number, 11 digits ({@see Cnh::generate()}). */
    public function cnh(): string
    {
        return $this->withFaker(static fn (): string => Cnh::generate());
    }

    /** A valid RENAVAM, 11 digits ({@see Renavam::generate()}). */
    public function renavam(): string
    {
        return $this->withFaker(static fn (): string => Renavam::generate());
    }

    /** A valid plate, Mercosul or, with $old, the old layout ({@see Placa::generate()}). */
    public function placa(bool $formatted = false, bool $old = false): string
    {
        return $this->withFaker(static fn (): string => Placa::generate($formatted, $old));
    }

    /** A valid PIS/PASEP/NIT ({@see Pis::generate()}). */
    public function pis(bool $formatted = false): string
    {
        return $this->withFaker(static fn (): string => Pis::generate($formatted));
    }

    /** A valid CNS, the Cartão Nacional de Saúde ({@see Cns::generate()}). */
    public function cns(bool $formatted = false): string
    {
        return $this->withFaker(static fn (): string => Cns::generate($formatted));
    }

    /** A valid título de eleitor, 12 digits ({@see TituloEleitor::generate()}). */
    public function tituloEleitor(): string
    {
        return $this->withFaker(static fn (): string => TituloEleitor::generate());
    }

    /** A valid CEP ({@see Cep::generate()}). */
    public function cep(bool $formatted = false): string
    {
        return $this->withFaker(static fn (): string => Cep::generate($formatted));
    }

    /**
     * A valid phone number of $type, a mobile by default, with $ddd when it has an area code
     * ({@see Telefone::generate()}).
     */
    public function telefone(string $type = 'mobile', int|string|null $ddd = null, bool $formatted = false): string
    {
        return $this->withFaker(static fn (): string => Telefone::generate($type, $ddd, $formatted));
    }

    /** The typeable line of a valid boleto, bancário by default ({@see Boleto::generate()}). */
    public function boleto(string $type = 'bancario', bool $formatted = false): string
    {
        return $this->withFaker(static fn (): string => Boleto::generate($type, $formatted));
    }

    /** A valid PIX key of $type, a random key (EVP) by default ({@see Pix::generate()}). */
    public function pixKey(string $type = 'evp'): string
    {
        return $this->withFaker(static fn (): string => Pix::generate($type));
    }

    /** A valid access key of an NF-e or another fiscal document ({@see ChaveNfe::generate()}). */
    public function chaveNfe(string $model = '55', bool $formatted = false, bool $alphanumeric = false): string
    {
        return $this->withFaker(static fn (): string => ChaveNfe::generate($model, $formatted, $alphanumeric));
    }

    /**
     * A valid agency and account, check digits included, of $bank or of a bank drawn among
     * {@see ContaBancaria::supportedBanks()}, with the bank's three-digit code.
     *
     * @return array{bank: string, agencia: string, conta: string}
     *
     * @throws \InvalidArgumentException When $bank is not a supported bank.
     */
    public function contaBancaria(int|string|null $bank = null, bool $formatted = false): array
    {
        return $this->withFaker(static function () use ($bank, $formatted): array {
            $banks = ContaBancaria::supportedBanks();
            $bank ??= $banks[Random::randomInt(0, count($banks) - 1)];
            $account = ContaBancaria::generate($bank, $formatted);
            // The three-digit code, as conta-bancaria reads the bank given (1 is '001').
            /** @var string $code */
            $code = ContaBancaria::validate($bank, $account->agencia, $account->conta)->bank;

            return ['bank' => $code, 'agencia' => $account->agencia, 'conta' => $account->conta];
        });
    }

    /**
     * A person whose documents agree with each other and with the state
     * ({@see Gerador::pessoa()}). Ages are counted from $referenceDate, or from today (UTC):
     * give it for data that does not change over time.
     */
    public function pessoa(
        ?string $uf = null,
        ?string $sex = null,
        int $minAge = 18,
        int $maxAge = 80,
        ?string $pix = null,
        bool $formatted = false,
        ?string $referenceDate = null,
    ): Pessoa {
        return $this->withFaker(static fn (): Pessoa => Gerador::pessoa(
            uf: $uf,
            sex: $sex,
            minAge: $minAge,
            maxAge: $maxAge,
            pix: $pix,
            formatted: $formatted,
            referenceDate: $referenceDate,
        ));
    }

    /** A company whose documents agree with each other and with the state ({@see Gerador::empresa()}). */
    public function empresa(
        ?string $uf = null,
        bool $alphanumeric = false,
        bool $formatted = false,
        ?string $referenceDate = null,
    ): Empresa {
        return $this->withFaker(static fn (): Empresa => Gerador::empresa(
            uf: $uf,
            alphanumeric: $alphanumeric,
            formatted: $formatted,
            referenceDate: $referenceDate,
        ));
    }

    /** A vehicle: plate, RENAVAM and model year ({@see Gerador::veiculo()}). */
    public function veiculo(bool $oldPlate = false, bool $formatted = false, ?string $referenceDate = null): Veiculo
    {
        return $this->withFaker(static fn (): Veiculo => Gerador::veiculo(
            oldPlate: $oldPlate,
            formatted: $formatted,
            referenceDate: $referenceDate,
        ));
    }

    /**
     * Runs $fn with every draw of the Capibr generators taken from this Faker generator, so
     * that `$faker->seed($n)` makes them reproducible: `$faker->withFaker(fn () => Rg::generate())`.
     * The source of {@see Random::randomInt()} is set to the generator's `numberBetween()` while
     * $fn runs, and the source that was there before (the one of an outer call or of
     * `Gerador::withSeed()`, or none) is put back afterwards, even when $fn throws.
     *
     * @template T
     *
     * @param \Closure(): T $fn
     * @return T
     */
    public function withFaker(\Closure $fn): mixed
    {
        $generator = $this->generator;
        /** @var (\Closure(int, int): int)|null $previous */
        $previous = (new \ReflectionProperty(Random::class, 'source'))->getValue();
        Random::useSource(static fn (int $min, int $max): int => $generator->numberBetween($min, $max));
        try {
            return $fn();
        } finally {
            Random::useSource($previous);
        }
    }
}
