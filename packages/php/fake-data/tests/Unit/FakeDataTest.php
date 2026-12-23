<?php

declare(strict_types=1);

use Capibr\Cep\Cep;
use Capibr\Cnh\Cnh;
use Capibr\Cnpj\Cnpj;
use Capibr\Cns\Cns;
use Capibr\Core\Contracts\ReasonCode;
use Capibr\Core\Exceptions\ValidationException;
use Capibr\Core\Support\Random;
use Capibr\Cpf\Cpf;
use Capibr\FakeData\Gerador;
use Capibr\FakeData\Pessoa;
use Capibr\FakeData\Tables;
use Capibr\Ie\Ie;
use Capibr\LicensePlate\Placa;
use Capibr\PaymentCard\Cartao;
use Capibr\Phone\Telefone;
use Capibr\Pis\Pis;
use Capibr\Pix\Pix;
use Capibr\Renavam\Renavam;
use Capibr\Rg\Rg;
use Capibr\TituloEleitor\TituloEleitor;

const GERADOR_REFERENCE = '2026-12-23';

/** @return list<int> */
function geradorSeeds(): array
{
    return array_map(static fn (int $i): int => $i * 7919 - 1000, range(0, 299));
}

/** Anos completos entre uma data de nascimento ISO e uma data de referência ISO. */
function geradorAgeOn(string $birth, string $reference): int
{
    return (int) (new DateTimeImmutable($birth))->diff(new DateTimeImmutable($reference))->format('%y');
}

/** True quando os cinco primeiros dígitos de $cep caem numa faixa de $uf. */
function geradorCepInState(string $cep, string $uf): bool
{
    $prefix = (int) substr(str_replace('-', '', $cep), 0, 5);
    foreach (Tables::CEP_RANGES[$uf] as [$low, $high]) {
        if ($prefix >= $low && $prefix <= $high) {
            return true;
        }
    }

    return false;
}

/** Forma ASCII de um nome, escrita sem depender do código testado. */
function geradorAscii(string $name): string
{
    return strtolower(strtr($name, ['á' => 'a', 'â' => 'a', 'ã' => 'a', 'é' => 'e', 'ê' => 'e', 'í' => 'i', 'ó' => 'o', 'ô' => 'o', 'õ' => 'o', 'ú' => 'u', 'ç' => 'c']));
}

function geradorCheckPessoa(Pessoa $p, string $reference): void
{
    $words = explode(' ', $p->name);
    expect($words)->toHaveCount(3);
    [$first, $middle, $last] = $words;
    expect(Tables::FIRST_NAMES[$p->sex])->toContain($first)
        ->and(Tables::SURNAMES)->toContain($middle)
        ->and(Tables::SURNAMES)->toContain($last)
        ->and($middle)->not->toBe($last)
        ->and(Tables::UFS)->toContain($p->uf)
        ->and(geradorAgeOn($p->birthDate, $reference))->toBe($p->age)
        ->and(Cpf::isValidValue($p->cpf))->toBeTrue()
        ->and(Rg::isValidValue($p->rg))->toBeTrue()
        ->and($p->rg)->toMatch('/^\d{9}$/')
        ->and(Cnh::isValidValue($p->cnh))->toBeTrue()
        ->and(TituloEleitor::isValidValue($p->tituloEleitor))->toBeTrue()
        ->and(substr($p->tituloEleitor, 8, 2))->toBe(Tables::TITULO_UF_CODES[$p->uf])
        ->and(Pis::isValidValue($p->pis))->toBeTrue()
        ->and(Cns::isValidValue($p->cns))->toBeTrue()
        ->and(Cep::isValidValue($p->cep))->toBeTrue()
        ->and(geradorCepInState($p->cep, $p->uf))->toBeTrue();

    $phone = Telefone::infoValue($p->phone);
    $mobile = Telefone::infoValue($p->mobile);
    expect($phone?->type)->toBe('landline')
        ->and($phone?->uf)->toBe($p->uf)
        ->and($mobile?->type)->toBe('mobile')
        ->and($mobile?->ddd)->toBe($phone?->ddd)
        ->and($p->email)->toMatch(
            '/^' . geradorAscii($first) . '\.' . geradorAscii($last) . '[1-9][0-9]@example\.(com|net|org)$/',
        );
}

afterEach(function () {
    Random::useSource(null);
});

describe('Gerador::pessoa()', function () {
    it('gives documents that pass their validators and agree with the state', function () {
        foreach (geradorSeeds() as $seed) {
            geradorCheckPessoa(Gerador::pessoa(seed: $seed, referenceDate: GERADOR_REFERENCE), GERADOR_REFERENCE);
        }
    });

    it('draws without a seed too, and the draws differ', function () {
        $people = array_map(static fn (): Pessoa => Gerador::pessoa(referenceDate: GERADOR_REFERENCE), range(1, 50));
        foreach ($people as $p) {
            geradorCheckPessoa($p, GERADOR_REFERENCE);
        }
        expect(count(array_unique(array_map(static fn (Pessoa $p): string => $p->cpf, $people))))->toBeGreaterThan(45)
            ->and(count(array_unique(array_map(static fn (Pessoa $p): string => $p->uf, $people))))->toBeGreaterThan(10)
            ->and(count(array_unique(array_map(static fn (Pessoa $p): string => $p->sex, $people))))->toBe(2);
    });

    it('keeps every state, sex and age range asked for', function () {
        foreach (Tables::UFS as $i => $uf) {
            foreach (['F', 'M'] as $sex) {
                $p = Gerador::pessoa(
                    uf: strtolower($uf),
                    sex: $sex,
                    minAge: 20 + $i,
                    maxAge: 22 + $i,
                    seed: $i,
                    referenceDate: GERADOR_REFERENCE,
                );
                geradorCheckPessoa($p, GERADOR_REFERENCE);
                expect([$p->uf, $p->sex])->toBe([$uf, $sex])
                    ->and($p->age)->toBeGreaterThanOrEqual(20 + $i)
                    ->and($p->age)->toBeLessThanOrEqual(22 + $i);
            }
        }
    });

    it('reaches both ends of the age range and of the birth date window', function () {
        $ages = [];
        for ($seed = 0; $seed < 100; $seed++) {
            $ages[Gerador::pessoa(minAge: 40, maxAge: 41, seed: $seed, referenceDate: GERADOR_REFERENCE)->age] = true;
        }
        ksort($ages);
        expect(array_keys($ages))->toBe([40, 41]);

        $births = [];
        for ($seed = 0; $seed < 3000; $seed++) {
            $births[] = Gerador::pessoa(minAge: 40, maxAge: 40, seed: $seed, referenceDate: '2025-03-01')->birthDate;
        }
        sort($births);
        // Em 2025-03-01, quem nasceu em 1984-03-02 tem 40 anos, e quem nasceu em 1985-03-01 também.
        expect($births[0])->toBe('1984-03-02')
            ->and($births[count($births) - 1])->toBe('1985-03-01');
    });

    it('counts ages across 29 February', function () {
        for ($seed = 0; $seed < 200; $seed++) {
            foreach (['2024-02-29', '2025-02-28', '2025-03-01'] as $reference) {
                $p = Gerador::pessoa(minAge: 30, maxAge: 31, seed: $seed, referenceDate: $reference);
                expect(geradorAgeOn($p->birthDate, $reference))->toBe($p->age);
            }
        }
    });

    it('masks the documents that have a mask when formatted', function () {
        $p = Gerador::pessoa(uf: 'SP', seed: 5, formatted: true, referenceDate: GERADOR_REFERENCE);
        geradorCheckPessoa($p, GERADOR_REFERENCE);
        expect($p->cpf)->toMatch('/^\d{3}\.\d{3}\.\d{3}-\d{2}$/')
            ->and($p->pis)->toMatch('/^\d{3}\.\d{5}\.\d{2}-\d$/')
            ->and($p->cns)->toMatch('/^\d{3} \d{4} \d{4} \d{4}$/')
            ->and($p->cep)->toMatch('/^\d{5}-\d{3}$/')
            ->and($p->phone)->toMatch('/^\(\d{2}\) \d{4}-\d{4}$/')
            ->and($p->mobile)->toMatch('/^\(\d{2}\) 9\d{4}-\d{4}$/');
        $plain = Gerador::pessoa(uf: 'SP', seed: 5, referenceDate: GERADOR_REFERENCE);
        expect($plain->cpf)->toBe(preg_replace('/\D/', '', $p->cpf))
            ->and($plain->cep)->toMatch('/^\d{8}$/')
            ->and($plain->mobile)->toMatch('/^\d{11}$/');
    });

    it('builds the PIX key from the person', function () {
        foreach ([false, true] as $formatted) {
            for ($seed = 0; $seed < 20; $seed++) {
                $byCpf = Gerador::pessoa(pix: 'cpf', seed: $seed, formatted: $formatted, referenceDate: GERADOR_REFERENCE);
                $byEmail = Gerador::pessoa(pix: 'email', seed: $seed, formatted: $formatted, referenceDate: GERADOR_REFERENCE);
                $byPhone = Gerador::pessoa(pix: 'phone', seed: $seed, formatted: $formatted, referenceDate: GERADOR_REFERENCE);
                $byEvp = Gerador::pessoa(pix: 'evp', seed: $seed, formatted: $formatted, referenceDate: GERADOR_REFERENCE);
                expect($byCpf->pix?->toArray())->toBe(['type' => 'cpf', 'key' => preg_replace('/\D/', '', $byCpf->cpf)])
                    ->and($byEmail->pix?->toArray())->toBe(['type' => 'email', 'key' => $byEmail->email])
                    ->and($byPhone->pix?->toArray())->toBe(['type' => 'phone', 'key' => '+55' . preg_replace('/\D/', '', $byPhone->mobile)])
                    ->and($byEvp->pix?->type)->toBe('evp');
                foreach ([$byCpf, $byEmail, $byPhone, $byEvp] as $p) {
                    $result = Pix::validateValue($p->pix->key ?? '');
                    expect($result->valid)->toBeTrue()
                        ->and($result->meta?->keyType)->toBe($p->pix?->type);
                }
                expect(Gerador::pessoa(seed: $seed, formatted: $formatted, referenceDate: GERADOR_REFERENCE)->pix)->toBeNull();
            }
        }
    });

    it('takes today (UTC) as the reference date by default', function () {
        $today = gmdate('Y-m-d');
        expect(Gerador::pessoa(seed: 1)->toArray())->toBe(Gerador::pessoa(seed: 1, referenceDate: $today)->toArray())
            ->and(Gerador::empresa(seed: 1)->toArray())->toBe(Gerador::empresa(seed: 1, referenceDate: $today)->toArray())
            ->and(Gerador::veiculo(seed: 1)->toArray())->toBe(Gerador::veiculo(seed: 1, referenceDate: $today)->toArray())
            ->and(Gerador::cartao(seed: 1)->toArray())->toBe(Gerador::cartao(seed: 1, referenceDate: $today)->toArray());
    });

    it('rejects an unknown state with unknown_uf', function () {
        foreach (['XX', 'ZZ', 'S P', '', 'Sp ', ' SP'] as $uf) {
            expect(fn () => Gerador::pessoa(uf: $uf))->toThrow(ValidationException::class);
        }
        try {
            Gerador::pessoa(uf: 'xx');
            $this->fail('no exception');
        } catch (ValidationException $e) {
            expect($e->reason)->toBe(ReasonCode::UnknownUf)
                ->and($e->normalized)->toBe('XX')
                ->and($e->document)->toBe('fake-data');
        }
    });

    it('rejects arguments out of range with an InvalidArgumentException', function () {
        expect(fn () => Gerador::pessoa(sex: 'X'))->toThrow(InvalidArgumentException::class, "gerador: sex must be 'F' or 'M', got \"X\"")
            ->and(fn () => Gerador::pessoa(sex: 'm'))->toThrow(InvalidArgumentException::class)
            ->and(fn () => Gerador::pessoa(minAge: 17))->toThrow(InvalidArgumentException::class, 'gerador: ages must be integers from 18 to 100, got 17')
            ->and(fn () => Gerador::pessoa(minAge: 101, maxAge: 101))->toThrow(InvalidArgumentException::class, 'got 101')
            ->and(fn () => Gerador::pessoa(maxAge: 17))->toThrow(InvalidArgumentException::class, 'got 17')
            ->and(fn () => Gerador::pessoa(maxAge: 101))->toThrow(InvalidArgumentException::class, 'gerador: ages must be integers from 18 to 100, got 101')
            ->and(fn () => Gerador::pessoa(minAge: 41, maxAge: 40))->toThrow(InvalidArgumentException::class, 'gerador: minAge (41) is above maxAge (40)')
            ->and(fn () => Gerador::pessoa(pix: 'cnpj'))->toThrow(InvalidArgumentException::class, "gerador: pix must be 'cpf', 'email', 'phone' or 'evp', got \"cnpj\"")
            ->and(fn () => Gerador::pessoa(seed: 9007199254740992))->toThrow(InvalidArgumentException::class, 'gerador: the seed must be an integer from -9007199254740991 to 9007199254740991')
            ->and(fn () => Gerador::pessoa(seed: PHP_INT_MIN))->toThrow(InvalidArgumentException::class)
            ->and(fn () => Gerador::pessoa(referenceDate: '2026-1-01'))->toThrow(InvalidArgumentException::class, 'gerador: the reference date must be a YYYY-MM-DD date from 1900 on, got "2026-1-01"')
            ->and(fn () => Gerador::pessoa(referenceDate: '2026/01/01'))->toThrow(InvalidArgumentException::class, 'got "2026/01/01"')
            ->and(fn () => Gerador::pessoa(referenceDate: '2026-01-01-01'))->toThrow(InvalidArgumentException::class)
            ->and(fn () => Gerador::pessoa(referenceDate: '2026-ab-01'))->toThrow(InvalidArgumentException::class);
    });

    it('accepts the age bounds 18 and 100 and the largest seeds', function () {
        expect(Gerador::pessoa(minAge: 18, maxAge: 18, referenceDate: GERADOR_REFERENCE)->age)->toBe(18)
            ->and(Gerador::pessoa(minAge: 100, maxAge: 100, referenceDate: GERADOR_REFERENCE)->age)->toBe(100)
            ->and(Gerador::pessoa(referenceDate: '1900-01-01')->age)->toBeGreaterThanOrEqual(18);
        foreach ([9007199254740991, -9007199254740991] as $seed) {
            geradorCheckPessoa(Gerador::pessoa(seed: $seed, referenceDate: GERADOR_REFERENCE), GERADOR_REFERENCE);
        }
    });
});

describe('Gerador::empresa()', function () {
    it('gives documents that pass their validators and agree with the state', function () {
        foreach (geradorSeeds() as $seed) {
            $alphanumeric = $seed % 2 === 0;
            $e = Gerador::empresa(alphanumeric: $alphanumeric, seed: $seed, referenceDate: GERADOR_REFERENCE);
            $words = explode(' ', $e->tradeName);
            $surname = $words[count($words) - 1];
            $activity = null;
            foreach (Tables::ACTIVITIES as $candidate) {
                if ($e->tradeName === $candidate['trade'] . ' ' . $surname) {
                    $activity = $candidate;
                }
            }
            expect(Tables::SURNAMES)->toContain($surname)
                ->and($activity)->not->toBeNull()
                ->and(array_map(static fn (string $s): string => $surname . ' ' . ($activity['legal'] ?? '') . ' ' . $s, Tables::COMPANY_SUFFIXES))->toContain($e->legalName)
                ->and(Cnpj::isValidValue($e->cnpj))->toBeTrue()
                ->and(preg_match('/[A-Z]/', $e->cnpj) === 1)->toBe($alphanumeric)
                ->and(Ie::isValidValue($e->ie, $e->uf))->toBeTrue()
                ->and(Cep::isValidValue($e->cep))->toBeTrue()
                ->and(geradorCepInState($e->cep, $e->uf))->toBeTrue()
                ->and(Telefone::infoValue($e->phone)?->type)->toBe('landline')
                ->and(Telefone::infoValue($e->phone)?->uf)->toBe($e->uf)
                ->and($e->email)->toBe('contato@' . str_replace(' ', '-', geradorAscii($e->tradeName)) . '.example.com')
                ->and($e->email)->toMatch('/^contato@[a-z]+-[a-z]+\.example\.com$/')
                ->and($e->openingDate >= '1986-12-29')->toBeTrue()
                ->and($e->openingDate <= '2026-11-23')->toBeTrue();
        }
    });

    it('reaches both ends of the opening date range', function () {
        $dates = [];
        for ($seed = 0; $seed < 3000; $seed++) {
            $dates[] = Gerador::withSeed($seed, static fn (): string => Gerador::empresa(uf: 'SP', referenceDate: GERADOR_REFERENCE)->openingDate);
        }
        sort($dates);
        expect($dates[0] >= '1986-12-29')->toBeTrue()
            ->and($dates[count($dates) - 1] <= '2026-11-23')->toBeTrue();
    });

    it('keeps the state asked for, masks when formatted and draws without a seed', function () {
        foreach (Tables::UFS as $uf) {
            $e = Gerador::empresa(uf: $uf, formatted: true, referenceDate: GERADOR_REFERENCE);
            expect($e->uf)->toBe($uf)
                ->and(Ie::isValidValue($e->ie, $uf))->toBeTrue()
                ->and($e->cnpj)->toMatch('/^\d{2}\.\d{3}\.\d{3}\/\d{4}-\d{2}$/')
                ->and($e->cep)->toMatch('/^\d{5}-\d{3}$/')
                ->and($e->phone)->toMatch('/^\(\d{2}\) \d{4}-\d{4}$/');
        }
        expect(Gerador::empresa()->cnpj)->toMatch('/^\d{14}$/');
    });

    it('rejects an unknown state and a bad reference date', function () {
        expect(fn () => Gerador::empresa(uf: 'XX'))->toThrow(ValidationException::class)
            ->and(fn () => Gerador::empresa(referenceDate: '1899-12-31'))->toThrow(InvalidArgumentException::class);
    });
});

describe('Gerador::veiculo()', function () {
    it('gives a valid plate and RENAVAM and a model year around the reference year', function () {
        $years = [];
        foreach (geradorSeeds() as $seed) {
            $oldPlate = $seed % 3 === 0;
            $v = Gerador::veiculo(oldPlate: $oldPlate, seed: $seed, referenceDate: GERADOR_REFERENCE);
            $placa = Placa::validateValue($v->placa);
            expect($placa->valid)->toBeTrue()
                ->and($placa->meta?->pattern)->toBe($oldPlate ? 'old' : 'mercosul')
                ->and(Renavam::isValidValue($v->renavam))->toBeTrue()
                ->and($v->modelYear)->toBeGreaterThanOrEqual(2006)
                ->and($v->modelYear)->toBeLessThanOrEqual(2027);
            $years[] = $v->modelYear;
        }
        expect(min($years))->toBe(2006)
            ->and(max($years))->toBe(2027);
    });

    it('masks the plate when formatted and draws without a seed', function () {
        expect(Gerador::veiculo(oldPlate: true, seed: 1, formatted: true)->placa)->toMatch('/^[A-Z]{3}-\d{4}$/')
            ->and(Gerador::veiculo()->placa)->toMatch('/^[A-Z]{3}\d[A-Z]\d{2}$/');
    });
});

describe('Gerador::cartao()', function () {
    it('gives a number of the brand that passes Luhn and a future expiry', function () {
        $brands = ['visa', 'mastercard', 'amex', 'elo', 'hipercard'];
        $months = [];
        $years = [];
        foreach (geradorSeeds() as $seed) {
            $brand = $brands[abs($seed) % count($brands)];
            $c = Gerador::cartao(brand: $brand, seed: $seed, referenceDate: GERADOR_REFERENCE);
            $result = Cartao::validateValue($c->number);
            expect($result->valid)->toBeTrue()
                ->and($result->meta?->brand)->toBe($brand)
                ->and($c->brand)->toBe($brand)
                ->and($c->expiry)->toMatch('/^(0[1-9]|1[0-2])\/(2[7-9]|3[0-4])$/');
            $months[substr($c->expiry, 0, 2)] = true;
            $years[substr($c->expiry, 3)] = true;
        }
        ksort($years);
        expect($months)->toHaveCount(12)
            ->and(array_map('strval', array_keys($years)))->toBe(['27', '28', '29', '30', '31', '32', '33', '34']);
    });

    it('defaults to Visa, masks when formatted, pads the year and rejects other brands', function () {
        expect(Gerador::cartao()->brand)->toBe('visa')
            ->and(Gerador::cartao(formatted: true)->number)->toMatch('/^4\d{3} \d{4} \d{4} \d{4}$/')
            ->and(Gerador::cartao(seed: 1, referenceDate: '2099-01-01')->expiry)->toMatch('/^\d{2}\/0\d$/')
            ->and(fn () => Gerador::cartao(brand: 'diners'))->toThrow(InvalidArgumentException::class);
    });
});

describe('Gerador::withSeed()', function () {
    it('gives the same data for the same seed and other data for another seed', function () {
        $draw = static fn (): array => [
            Gerador::pessoa()->toArray(),
            Gerador::empresa()->toArray(),
            Gerador::veiculo()->toArray(),
            Gerador::cartao()->toArray(),
        ];
        $a = Gerador::withSeed(42, $draw);
        expect(Gerador::withSeed(42, $draw))->toBe($a)
            ->and(Gerador::withSeed(43, $draw))->not->toBe($a);
    });

    it('puts the source back afterwards, even when the callback throws', function () {
        $first = Gerador::withSeed(5, static fn (): int => Random::randomInt(0, 4294967295));
        $second = Gerador::withSeed(5, static fn (): array => [Random::randomInt(0, 4294967295), Random::randomInt(0, 4294967295)])[1];
        expect(fn () => Gerador::withSeed(5, static function (): never {
            throw new RuntimeException('boom');
        }))->toThrow(RuntimeException::class, 'boom');
        // Se a semente ficasse, o próximo sorteio seria o primeiro número da semente 5.
        expect(Random::randomInt(0, 4294967295))->not->toBe($first);
        Gerador::withSeed(5, static fn (): int => Random::randomInt(0, 4294967295));
        // Se a semente ficasse, o próximo sorteio seria o segundo número da semente 5.
        expect(Random::randomInt(0, 4294967295))->not->toBe($second);
    });

    it('puts back a source installed outside it, as TypeScript puts back Math.random', function () {
        Random::useSource(static fn (int $min, int $max): int => $max);
        Gerador::withSeed(5, static fn (): int => Random::randomInt(0, 9));
        expect(Random::randomInt(0, 9))->toBe(9);
        expect(fn () => Gerador::withSeed(5, static function (): never {
            throw new RuntimeException('boom');
        }))->toThrow(RuntimeException::class, 'boom');
        expect(Random::randomInt(0, 7))->toBe(7);
    });

    it('lets a seeded call inside go on with the outer sequence afterwards', function () {
        $outer = Gerador::withSeed(9, static fn (): array => [
            Gerador::cartao()->toArray(),
            Gerador::cartao(seed: 3)->toArray(),
            Gerador::cartao(seed: 4)->toArray(),
            Gerador::cartao()->toArray(),
        ]);
        $plain = Gerador::withSeed(9, static fn (): array => [Gerador::cartao()->toArray(), Gerador::cartao()->toArray()]);
        expect($outer[1])->toBe(Gerador::cartao(seed: 3)->toArray())
            ->and($outer[2])->toBe(Gerador::cartao(seed: 4)->toArray())
            ->and([$outer[0], $outer[3]])->toBe($plain);
    });

    it('turns a seed into numbers within the range asked for', function () {
        $values = Gerador::withSeed(7, static fn (): array => array_map(static fn (): int => Random::randomInt(-3, 3), range(1, 1000)));
        expect(min($values))->toBe(-3)
            ->and(max($values))->toBe(3);
    });

    it('checks the seed', function () {
        expect(fn () => Gerador::withSeed(-9007199254740992, static fn (): int => 1))->toThrow(InvalidArgumentException::class);
    });
});

describe('Tables', function () {
    it('fold every accented letter of the names into ASCII', function () {
        $names = [...Tables::FIRST_NAMES['F'], ...Tables::FIRST_NAMES['M'], ...Tables::SURNAMES, ...array_column(Tables::ACTIVITIES, 'trade')];
        foreach ($names as $name) {
            $folded = strtr(strtolower($name), Tables::FOLD);
            expect($folded)->toMatch('/^[a-z ]+$/')
                ->and($folded)->toBe(geradorAscii($name));
        }
    });

    it('cover every state', function () {
        $states = array_keys(Tables::CEP_RANGES);
        sort($states);
        $codes = array_keys(Tables::TITULO_UF_CODES);
        sort($codes);
        expect($states)->toBe(Tables::UFS)
            ->and($codes)->toBe(Tables::UFS)
            ->and(array_unique(Tables::TITULO_UF_CODES))->toHaveCount(27);
    });
});
