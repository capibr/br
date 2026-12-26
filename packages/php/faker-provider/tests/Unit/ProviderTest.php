<?php

declare(strict_types=1);

use Capibr\BankAccount\BankAccount;
use Capibr\Boleto\Boleto;
use Capibr\Cep\Cep;
use Capibr\ChaveNfe\ChaveNfe;
use Capibr\Cnh\Cnh;
use Capibr\Cnpj\Cnpj;
use Capibr\Cns\Cns;
use Capibr\Core\Support\Random;
use Capibr\Cpf\Cpf;
use Capibr\FakeData\FakeData;
use Capibr\FakerProvider\CapibrProvider;
use Capibr\Ie\Ie;
use Capibr\Ie\InvalidStateRuleException;
use Capibr\Ie\StateEnum;
use Capibr\LicensePlate\LicensePlate;
use Capibr\Phone\Phone;
use Capibr\Pis\Pis;
use Capibr\Pix\Pix;
use Capibr\Renavam\Renavam;
use Capibr\Rg\Rg;
use Capibr\TituloEleitor\TituloEleitor;
use Faker\Factory;
use Faker\Generator;

afterEach(function (): void {
    Random::useSource(null);
});

function newFaker(string $locale = Factory::DEFAULT_LOCALE): Generator
{
    $faker = Factory::create($locale);
    $faker->addProvider(new CapibrProvider($faker));

    return $faker;
}

/**
 * Um gerador cujo primeiro numberBetween() dá $first ('min' ou 'max' do intervalo pedido) e
 * cujos sorteios seguintes são os de sempre (um sorteio fixo para sempre faria os geradores
 * que sorteiam de novo entrarem em laço).
 */
function firstDraw(string $first): Generator
{
    return new class ($first) extends Generator {
        private bool $used = false;

        public function __construct(private readonly string $first)
        {
            parent::__construct();
        }

        public function numberBetween($int1 = 0, $int2 = 2147483647): int
        {
            if ($this->used) {
                return parent::numberBetween($int1, $int2);
            }
            $this->used = true;

            return $this->first === 'min' ? $int1 : $int2;
        }
    };
}

test('withFaker draws Random::randomInt() from the generator', function (): void {
    $faker = newFaker();
    $faker->seed(42);
    $expected = [$faker->numberBetween(0, 9), $faker->numberBetween(5, 500), $faker->numberBetween(-3, 3)];
    $faker->seed(42);
    $drawn = $faker->withFaker(static fn (): array => [
        Random::randomInt(0, 9),
        Random::randomInt(5, 500),
        Random::randomInt(-3, 3),
    ]);

    expect($drawn)->toBe($expected);
});

test('withFaker returns what $fn returns and puts the previous source back', function (): void {
    $previous = static fn (int $min, int $max): int => $max;
    Random::useSource($previous);

    expect(newFaker()->withFaker(static fn (): string => 'done'))->toBe('done')
        ->and(Random::randomInt(1, 9))->toBe(9);
});

test('withFaker puts the previous source back when $fn throws', function (): void {
    Random::useSource(static fn (int $min, int $max): int => $max);
    $faker = newFaker();

    expect(fn () => $faker->withFaker(static function (): never {
        throw new RuntimeException('boom');
    }))->toThrow(RuntimeException::class, 'boom')
        ->and(Random::randomInt(1, 9))->toBe(9);
});

test('withFaker leaves no source when there was none', function (): void {
    newFaker()->cpf();
    $source = (new ReflectionProperty(Random::class, 'source'))->getValue();

    expect($source)->toBeNull();
});

test('inside FakeData::withSeed(), the seeded sequence goes on after a faker call', function (): void {
    $faker = newFaker();
    [$first, , $third] = FakeData::withSeed(5, static fn (): array => [Cpf::generate(), $faker->cpf(), Cpf::generate()]);
    [$a, $b] = FakeData::withSeed(5, static fn (): array => [Cpf::generate(), Cpf::generate()]);

    expect($first)->toBe($a)->and($third)->toBe($b);
});

test('inside withFaker, the Faker draws go on after a seeded FakeData call', function (): void {
    $faker = newFaker();
    $run = static fn (): array => $faker->withFaker(static fn (): array => [
        FakeData::paymentCard(seed: 1)->number,
        Cpf::generate(),
    ]);
    $faker->seed(7);
    $first = $run();
    $faker->seed(7);

    expect($run())->toBe($first);
});

test('gives the same values after the same seed, and others after another seed', function (): void {
    $faker = newFaker();
    $run = static fn (): array => [
        $faker->cpf(), $faker->cnpj(alphanumeric: true), $faker->ie(), $faker->licensePlate(),
        $faker->phone(), $faker->bankAccount(), $faker->person()->toArray(),
        $faker->company()->toArray(), $faker->vehicle()->toArray(), $faker->chaveNfe(),
    ];
    $faker->seed(123);
    $first = $run();
    $faker->seed(123);
    $again = $run();
    $faker->seed(124);

    expect($again)->toBe($first)->and($run())->not->toBe($first);
});

test('each method with no option gives what its package gives with the same draws', function (): void {
    $faker = newFaker();
    $date = '2026-12-23';
    $pairs = [
        [static fn () => $faker->cpf(), static fn () => Cpf::generate()],
        [static fn () => $faker->cnpj(), static fn () => Cnpj::generate()],
        [static fn () => $faker->ie('SP'), static fn () => Ie::generate('SP')],
        [static fn () => $faker->cnh(), static fn () => Cnh::generate()],
        [static fn () => $faker->renavam(), static fn () => Renavam::generate()],
        [static fn () => $faker->licensePlate(), static fn () => LicensePlate::generate()],
        [static fn () => $faker->pis(), static fn () => Pis::generate()],
        [static fn () => $faker->cns(), static fn () => Cns::generate()],
        [static fn () => $faker->tituloEleitor(), static fn () => TituloEleitor::generate()],
        [static fn () => $faker->cep(), static fn () => Cep::generate()],
        [static fn () => $faker->phone(), static fn () => Phone::generate()],
        [static fn () => $faker->boleto(), static fn () => Boleto::generate()],
        [static fn () => $faker->pixKey(), static fn () => Pix::generate()],
        [static fn () => $faker->chaveNfe(), static fn () => ChaveNfe::generate()],
        [
            static fn () => $faker->bankAccount('237'),
            static function (): array {
                $generated = BankAccount::generate('237');

                return ['bank' => '237', 'branch' => $generated->branch, 'account' => $generated->account];
            },
        ],
        [
            static fn () => $faker->person(referenceDate: $date)->toArray(),
            static fn () => FakeData::person(referenceDate: $date)->toArray(),
        ],
        [
            static fn () => $faker->company(referenceDate: $date)->toArray(),
            static fn () => FakeData::company(referenceDate: $date)->toArray(),
        ],
        [
            static fn () => $faker->vehicle(referenceDate: $date)->toArray(),
            static fn () => FakeData::vehicle(referenceDate: $date)->toArray(),
        ],
    ];
    foreach ($pairs as [$method, $package]) {
        for ($seed = 0; $seed < 20; $seed++) {
            $faker->seed($seed);
            $value = $method();
            $faker->seed($seed);
            expect($faker->withFaker($package))->toBe($value);
        }
    }
});

test('the provider can be called directly, positionally or by name', function (): void {
    $provider = new CapibrProvider(Factory::create());

    expect(Cpf::isValidValue($provider->cpf(true)))->toBeTrue()
        ->and($provider->cpf(formatted: true))->toMatch('/^\d{3}\.\d{3}\.\d{3}-\d{2}$/')
        ->and(Phone::infoValue($provider->phone('landline', '65'))?->uf)->toBe('MT');
});

test('added after the pt_BR providers, its cpf() and cnpj() take their place', function (): void {
    $faker = newFaker('pt_BR');

    expect($faker->cpf())->toMatch('/^\d{11}$/')
        ->and($faker->cnpj())->toMatch('/^\d{14}$/')
        ->and(Rg::isValidValue($faker->withFaker(static fn (): string => Rg::generate())))->toBeTrue();
});

test('works with unique()', function (): void {
    $faker = newFaker();
    $values = array_map(static fn (): string => $faker->unique()->cnh(), range(1, 100));

    expect(array_unique($values))->toHaveCount(100);
});

test('draws the state of ie() among the 27, the first and the last included', function (): void {
    $states = StateEnum::cases();

    expect(Ie::isValidValue((new CapibrProvider(firstDraw('min')))->ie(), $states[0]))->toBeTrue()
        ->and(Ie::isValidValue((new CapibrProvider(firstDraw('max')))->ie(), $states[26]))->toBeTrue()
        ->and($states)->toHaveCount(27);
});

test('passes the state given to ie() through, and rejects one that is not a UF', function (): void {
    $faker = newFaker();

    expect(Ie::isValidValue($faker->ie('rs'), 'RS'))->toBeTrue()
        ->and(Ie::isValidValue($faker->ie(51), 'MT'))->toBeTrue()
        ->and(Ie::isValidValue($faker->ie(StateEnum::BA), 'BA'))->toBeTrue()
        ->and(fn () => $faker->ie('XX'))->toThrow(InvalidStateRuleException::class);
});

test('draws the bank of bankAccount() among the supported ones, the last included', function (): void {
    expect((new CapibrProvider(firstDraw('min')))->bankAccount()['bank'])->toBe('001')
        ->and((new CapibrProvider(firstDraw('max')))->bankAccount()['bank'])->toBe('341');
});

test('writes the bank given to bankAccount() as its three-digit code', function (): void {
    $faker = newFaker();

    expect($faker->bankAccount(1)['bank'])->toBe('001')
        ->and($faker->bankAccount(' 237 ')['bank'])->toBe('237')
        ->and(fn () => $faker->bankAccount('999'))->toThrow(InvalidArgumentException::class);
});

test('counts ages and dates from the reference date given', function (): void {
    $faker = newFaker();
    $p = $faker->person(minAge: 20, maxAge: 20, referenceDate: '2000-06-15');

    expect($p->age)->toBe(20)
        ->and(substr($p->birthDate, 0, 4))->toBeIn(['1979', '1980'])
        ->and($faker->company(referenceDate: '2000-06-15')->openingDate < '2000-06-15')->toBeTrue()
        ->and($faker->vehicle(referenceDate: '2000-06-15')->modelYear)->toBeLessThanOrEqual(2001);
});
