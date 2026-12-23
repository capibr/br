<?php

declare(strict_types=1);

use Capibr\Feriados\Feriados;
use Capibr\Feriados\Holiday;

/*
 * Cross-language parity: spec/feriados.json at the repository root is read by this file and by
 * packages/js/feriados/tests/parity.test.ts. Add or change cases only in that JSON.
 */

/**
 * Walks up from $start to the nearest spec/$file, so the test works from any copy of the
 * package (Infection runs it from a temporary directory).
 */
function feriadosSpecPath(string $start, string $file): string
{
    $dir = $start;
    while (!is_file($dir . '/spec/' . $file)) {
        $parent = dirname($dir);
        if ($parent === $dir) {
            throw new RuntimeException("spec/{$file} not found above {$start}");
        }
        $dir = $parent;
    }

    return $dir . '/spec/' . $file;
}

/** @return array{date: string, name: string, type: string, uf: string|null} */
function feriadosStrip(Holiday $holiday): array
{
    return ['date' => $holiday->date, 'name' => $holiday->name, 'type' => $holiday->type->value, 'uf' => $holiday->uf];
}

/** @param array{year?: int, date?: string, uf?: string, optional?: bool} $args */
function feriadosRun(string $function, array $args): mixed
{
    $uf = $args['uf'] ?? null;
    $optional = $args['optional'] ?? false;

    return match ($function) {
        'holidays' => array_map(feriadosStrip(...), Feriados::holidays($args['year'] ?? 0, $uf)),
        'isHoliday' => Feriados::isHoliday($args['date'] ?? '', $uf, $optional),
        'nextHoliday' => feriadosStrip(Feriados::nextHoliday($args['date'] ?? '', $uf, $optional)),
        'easter' => Feriados::easter($args['year'] ?? 0),
        default => throw new LogicException("Unknown function {$function}"),
    };
}

/**
 * @var array{
 *     document: string,
 *     cases: list<array{function: string, args: array{year?: int, date?: string, uf?: string, optional?: bool}, expected?: mixed, error?: bool}>,
 * } $spec
 */
$spec = json_decode((string) file_get_contents(feriadosSpecPath(__DIR__, 'feriados.json')), true, 512, JSON_THROW_ON_ERROR);

describe('Parity: spec/feriados.json, same answers in PHP and TypeScript', function () use ($spec) {
    it('is the feriados spec', function () use ($spec) {
        expect($spec['document'])->toBe('feriados')
            ->and(count($spec['cases']))->toBeGreaterThanOrEqual(30);
    });

    foreach ($spec['cases'] as $i => $case) {
        $name = sprintf('case %d %s %s', $i, $case['function'], json_encode($case['args'], JSON_THROW_ON_ERROR));

        it($name, function () use ($case) {
            if (($case['error'] ?? false) === true) {
                expect(fn () => feriadosRun($case['function'], $case['args']))->toThrow(Exception::class);
            } else {
                expect(feriadosRun($case['function'], $case['args']))->toBe($case['expected']);
            }
        });
    }
});
