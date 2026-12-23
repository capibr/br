<?php

declare(strict_types=1);

namespace Capibr\FakerProvider;

use Capibr\Boleto\Boleto;
use Capibr\Cep\Cep;
use Capibr\ChaveNfe\ChaveNfe;
use Capibr\Cnh\Cnh;
use Capibr\Cnpj\Cnpj;
use Capibr\Cns\Cns;
use Capibr\BankAccount\ContaBancaria;
use Capibr\Core\Support\Random;
use Capibr\Cpf\Cpf;
use Capibr\FakeData\Empresa;
use Capibr\FakeData\Gerador;
use Capibr\FakeData\Pessoa;
use Capibr\FakeData\Veiculo;
use Capibr\Ie\Ie;
use Capibr\Ie\StateEnum;
use Capibr\Pis\Pis;
use Capibr\Pix\Pix;
use Capibr\LicensePlate\Placa;
use Capibr\Renavam\Renavam;
use Capibr\Phone\Telefone;
use Capibr\TituloEleitor\TituloEleitor;
use Faker\Provider\Base;

/**
 * Geradores de documentos brasileiros para o fakerphp/faker, apoiados nos pacotes da Capibr.
 * Todo valor passa no próprio validador da Capibr e é sorteado pelo gerador do Faker, então
 * depois de `$faker->seed($n)` as mesmas chamadas dão os mesmos valores:
 *
 *     $faker = Faker\Factory::create('pt_BR');
 *     $faker->addProvider(new CapibrProvider($faker));
 *     $faker->seed(42);
 *     $faker->cpf(formatted: true);
 *
 * Adicionado depois dos providers pt_BR, seus `cpf()` e `cnpj()` tomam o lugar deles, sem
 * máscara por padrão como todo gerador da Capibr. As opções têm os mesmos nomes do plugin
 * TypeScript `@capibr/faker`, cujos métodos as recebem como objeto de opções.
 *
 * @api
 */
class CapibrProvider extends Base
{
    /** Um CPF válido ({@see Cpf::generate()}). */
    public function cpf(bool $formatted = false): string
    {
        return $this->withFaker(static fn (): string => Cpf::generate($formatted));
    }

    /** Um CNPJ válido, numérico ou alfanumérico ({@see Cnpj::generate()}). */
    public function cnpj(bool $formatted = false, bool $alphanumeric = false): string
    {
        return $this->withFaker(static fn (): string => Cnpj::generate($formatted, $alphanumeric));
    }

    /**
     * Uma Inscrição Estadual válida de $uf, ou de um estado sorteado entre os 27
     * ({@see Ie::generate()}).
     *
     * @param StateEnum|int|string|null $uf UF (em qualquer caixa), código IBGE ou {@see StateEnum};
     *                                      sorteado quando null.
     *
     * @throws \Capibr\Ie\InvalidStateRuleException Quando $uf não é um estado brasileiro.
     */
    public function ie(StateEnum|int|string|null $uf = null): string
    {
        return $this->withFaker(static function () use ($uf): string {
            $states = StateEnum::cases();

            return Ie::generate($uf ?? $states[Random::randomInt(0, count($states) - 1)]);
        });
    }

    /** Um número de registro de CNH válido, 11 dígitos ({@see Cnh::generate()}). */
    public function cnh(): string
    {
        return $this->withFaker(static fn (): string => Cnh::generate());
    }

    /** Um RENAVAM válido, 11 dígitos ({@see Renavam::generate()}). */
    public function renavam(): string
    {
        return $this->withFaker(static fn (): string => Renavam::generate());
    }

    /** Uma placa válida, Mercosul ou, com $old, no layout antigo ({@see Placa::generate()}). */
    public function placa(bool $formatted = false, bool $old = false): string
    {
        return $this->withFaker(static fn (): string => Placa::generate($formatted, $old));
    }

    /** Um PIS/PASEP/NIT válido ({@see Pis::generate()}). */
    public function pis(bool $formatted = false): string
    {
        return $this->withFaker(static fn (): string => Pis::generate($formatted));
    }

    /** Um CNS válido, o Cartão Nacional de Saúde ({@see Cns::generate()}). */
    public function cns(bool $formatted = false): string
    {
        return $this->withFaker(static fn (): string => Cns::generate($formatted));
    }

    /** Um título de eleitor válido, 12 dígitos ({@see TituloEleitor::generate()}). */
    public function tituloEleitor(): string
    {
        return $this->withFaker(static fn (): string => TituloEleitor::generate());
    }

    /** Um CEP válido ({@see Cep::generate()}). */
    public function cep(bool $formatted = false): string
    {
        return $this->withFaker(static fn (): string => Cep::generate($formatted));
    }

    /**
     * Um telefone válido do tipo $type, celular por padrão, com $ddd quando tem código de área
     * ({@see Telefone::generate()}).
     */
    public function telefone(string $type = 'mobile', int|string|null $ddd = null, bool $formatted = false): string
    {
        return $this->withFaker(static fn (): string => Telefone::generate($type, $ddd, $formatted));
    }

    /** A linha digitável de um boleto válido, bancário por padrão ({@see Boleto::generate()}). */
    public function boleto(string $type = 'bancario', bool $formatted = false): string
    {
        return $this->withFaker(static fn (): string => Boleto::generate($type, $formatted));
    }

    /** Uma chave PIX válida do tipo $type, chave aleatória (EVP) por padrão ({@see Pix::generate()}). */
    public function pixKey(string $type = 'evp'): string
    {
        return $this->withFaker(static fn (): string => Pix::generate($type));
    }

    /** Uma chave de acesso válida de NF-e ou de outro documento fiscal ({@see ChaveNfe::generate()}). */
    public function chaveNfe(string $model = '55', bool $formatted = false, bool $alphanumeric = false): string
    {
        return $this->withFaker(static fn (): string => ChaveNfe::generate($model, $formatted, $alphanumeric));
    }

    /**
     * Uma agência e uma conta válidas, dígitos verificadores incluídos, de $bank ou de um banco
     * sorteado entre {@see ContaBancaria::supportedBanks()}, com o código de três dígitos do banco.
     *
     * @return array{bank: string, agencia: string, conta: string}
     *
     * @throws \InvalidArgumentException Quando $bank não é um banco suportado.
     */
    public function contaBancaria(int|string|null $bank = null, bool $formatted = false): array
    {
        return $this->withFaker(static function () use ($bank, $formatted): array {
            $banks = ContaBancaria::supportedBanks();
            $bank ??= $banks[Random::randomInt(0, count($banks) - 1)];
            $account = ContaBancaria::generate($bank, $formatted);
            // O código de três dígitos, como o conta-bancaria lê o banco informado (1 é '001').
            /** @var string $code */
            $code = ContaBancaria::validate($bank, $account->agencia, $account->conta)->bank;

            return ['bank' => $code, 'agencia' => $account->agencia, 'conta' => $account->conta];
        });
    }

    /**
     * Uma pessoa cujos documentos concordam entre si e com o estado ({@see Gerador::pessoa()}).
     * As idades são contadas a partir de $referenceDate, ou de hoje (UTC): informe-a para dados
     * que não mudam com o tempo.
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

    /** Uma empresa cujos documentos concordam entre si e com o estado ({@see Gerador::empresa()}). */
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

    /** Um veículo: placa, RENAVAM e ano do modelo ({@see Gerador::veiculo()}). */
    public function veiculo(bool $oldPlate = false, bool $formatted = false, ?string $referenceDate = null): Veiculo
    {
        return $this->withFaker(static fn (): Veiculo => Gerador::veiculo(
            oldPlate: $oldPlate,
            formatted: $formatted,
            referenceDate: $referenceDate,
        ));
    }

    /**
     * Roda $fn com todo sorteio dos geradores da Capibr tirado deste gerador do Faker, para que
     * `$faker->seed($n)` os torne reproduzíveis: `$faker->withFaker(fn () => Rg::generate())`.
     * A fonte de {@see Random::randomInt()} passa a ser o `numberBetween()` do gerador enquanto
     * $fn roda, e a fonte que havia antes (a de uma chamada externa ou de `Gerador::withSeed()`,
     * ou nenhuma) volta depois, mesmo quando $fn lança exceção.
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
