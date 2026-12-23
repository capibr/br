<?php

declare(strict_types=1);

use Capibr\FakerProvider\CapibrProvider;
use Capibr\FakerProvider\Tests\Validators;
use Faker\Factory;
use Faker\Generator;

/** Sobe a partir de $start até o spec/$file mais próximo, como faz o teste de paridade do JS. */
function fakerSpecPath(string $start, string $file): string
{
    $dir = $start;
    while (true) {
        $candidate = $dir . '/spec/' . $file;
        if (is_file($candidate)) {
            return $candidate;
        }
        $parent = dirname($dir);
        if ($parent === $dir) {
            throw new RuntimeException("spec/{$file} not found above {$start}");
        }
        $dir = $parent;
    }
}

/** @return array{document: string, seeds: int, methods: list<array{name: string, calls: list<array<string, mixed>>}>} */
function fakerSpec(): array
{
    /** @var array{document: string, seeds: int, methods: list<array{name: string, calls: list<array<string, mixed>>}>} */
    return json_decode((string) file_get_contents(fakerSpecPath(__DIR__, 'faker.json')), true, flags: JSON_THROW_ON_ERROR);
}

function fakerWithProvider(): Generator
{
    $faker = Factory::create();
    $faker->addProvider(new CapibrProvider($faker));

    return $faker;
}

/** O valor na forma em que é comparado entre duas execuções. */
function comparable(mixed $value): mixed
{
    return is_object($value) && method_exists($value, 'toArray') ? $value->toArray() : $value;
}

test('spec/faker.json is the faker spec', function (): void {
    expect(fakerSpec()['document'])->toBe('faker')
        ->and(fakerSpec()['seeds'])->toBeGreaterThan(0);
});

/** O método do provider que um nome do spec ainda chama, até a API ser renomeada. */
function fakerMethod(string $name): string
{
    return [
        'licensePlate' => 'placa',
        'phone' => 'telefone',
        'bankAccount' => 'contaBancaria',
        'person' => 'pessoa',
        'company' => 'empresa',
        'vehicle' => 'veiculo',
    ][$name] ?? $name;
}

test('spec/faker.json lists exactly the methods of the provider', function (): void {
    $declared = array_map(
        static fn (ReflectionMethod $m): string => $m->getName(),
        array_filter(
            (new ReflectionClass(CapibrProvider::class))->getMethods(ReflectionMethod::IS_PUBLIC),
            static fn (ReflectionMethod $m): bool => $m->getDeclaringClass()->getName() === CapibrProvider::class
                && $m->getName() !== 'withFaker',
        ),
    );
    $names = array_map(fakerMethod(...), array_column(fakerSpec()['methods'], 'name'));
    sort($declared);
    sort($names);
    $validators = Validators::NAMES;
    sort($validators);

    expect($names)->toBe($declared)->and($validators)->toBe($declared);
});

// Um teste por método, não um dataset: o Infection lê o relatório JUnit, em que um dataset
// aninha os casos de teste um nível abaixo dos outros testes do arquivo.
foreach (fakerSpec()['methods'] as ['name' => $specName, 'calls' => $calls]) {
    $name = fakerMethod($specName);
    test("{$name}() gives values its validator accepts, over every seed", function () use ($name, $calls): void {
        $faker = fakerWithProvider();
        $seeds = fakerSpec()['seeds'];
        foreach ($calls as $options) {
            for ($seed = 0; $seed < $seeds; $seed++) {
                $faker->seed($seed);
                $value = $faker->{$name}(...$options);
                $context = json_encode($options) . " seed {$seed}: " . json_encode(comparable($value));
                expect(Validators::check($name, $value, $options))->toBeTrue($context);
                // A mesma semente dá o mesmo valor.
                $faker->seed($seed);
                expect(comparable($faker->{$name}(...$options)))->toBe(comparable($value));
            }
        }
    });
}
