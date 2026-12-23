<?php

declare(strict_types=1);

use Capibr\Feriados\Feriados;
use Capibr\Feriados\Holiday;
use Capibr\Feriados\Rules;

/** Finds packages/js/feriados/scripts/regras.json above $start (Infection copies the package). */
function feriadosRegrasPath(string $start): string
{
    $dir = $start;
    while (!is_file($dir . '/packages/js/feriados/scripts/regras.json')) {
        $parent = dirname($dir);
        if ($parent === $dir) {
            throw new RuntimeException("regras.json not found above {$start}");
        }
        $dir = $parent;
    }

    return $dir . '/packages/js/feriados/scripts/regras.json';
}

it('is regras.json, regenerated (composer generate)', function () {
    /** @var array{rules: list<array<string, mixed>>} $data */
    $data = json_decode((string) file_get_contents(feriadosRegrasPath(__DIR__)), true, 512, JSON_THROW_ON_ERROR);
    $expected = array_map(static fn (array $rule): array => [
        'id' => $rule['id'],
        'name' => $rule['name'],
        'type' => $rule['type'],
        'uf' => $rule['uf'],
        'month' => $rule['month'] ?? 0,
        'day' => $rule['day'] ?? 0,
        'easter' => $rule['easter'] ?? null,
        'since' => $rule['since'] ?? 0,
        'law' => $rule['law'],
    ], $data['rules']);

    expect(Rules::ALL)->toBe($expected);
});

it('names a known UF in every state rule', function () {
    foreach (Rules::ALL as $rule) {
        if ($rule['type'] === 'state') {
            expect(Feriados::UFS)->toContain($rule['uf']);
        } else {
            expect($rule['uf'])->toBeNull();
        }
    }
});

it('applies every rule from its first year on, and not the year before', function () {
    foreach (Rules::ALL as $rule) {
        $has = fn (int $year): bool => array_filter(
            Feriados::holidays($year, $rule['uf']),
            fn (Holiday $h) => $h->name === $rule['name'] && $h->uf === $rule['uf'],
        ) !== [];
        if ($rule['since'] > 1950) {
            expect($has($rule['since'] - 1))->toBeFalse();
        }
        $first = max($rule['since'], 1950);
        // Consciência Negra of AP and MT gives way to the national one from 2024 on.
        if ($first < 2024 || $rule['id'] === 'consciencia-negra' || $rule['month'] !== 11 || $rule['day'] !== 20) {
            expect($has($first))->toBeTrue();
        }
    }
});
