<?php

declare(strict_types=1);

use Capibr\BusinessDays\BusinessDays;

/*
 * Paridade entre linguagens: spec/business-days.json, na raiz do repositório, é lido por este
 * arquivo, por packages/js/business-days/tests/parity.test.ts e pelos testes de paridade de Python
 * e Java. Inclua ou altere casos só nesse JSON.
 */

/**
 * Sobe a partir de $start até o spec/$file mais próximo, para o teste funcionar em
 * qualquer cópia do pacote (o Infection o roda a partir de um diretório temporário).
 */
function businessDaysSpecPath(string $start, string $file): string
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

/** @param array{date?: string, start?: string, end?: string, amount?: int, uf?: string, optional?: bool} $a */
function businessDaysRun(string $function, array $a): mixed
{
    $uf = $a['uf'] ?? null;
    $optional = $a['optional'] ?? false;

    return match ($function) {
        'isBusinessDay' => BusinessDays::isBusinessDay($a['date'] ?? '', $uf, $optional),
        'addBusinessDays' => BusinessDays::addBusinessDays($a['date'] ?? '', $a['amount'] ?? 0, $uf, $optional),
        'businessDaysBetween' => BusinessDays::businessDaysBetween($a['start'] ?? '', $a['end'] ?? '', $uf, $optional),
        'nextBusinessDay' => BusinessDays::nextBusinessDay($a['date'] ?? '', $uf, $optional),
        default => throw new LogicException("Unknown function {$function}"),
    };
}

/**
 * @var array{
 *     document: string,
 *     cases: list<array{function: string, args: array{date?: string, start?: string, end?: string, amount?: int, uf?: string, optional?: bool}, expected?: mixed, error?: bool}>,
 * } $spec
 */
$spec = json_decode((string) file_get_contents(businessDaysSpecPath(__DIR__, 'business-days.json')), true, 512, JSON_THROW_ON_ERROR);

describe('Parity: spec/business-days.json, same answers in PHP and TypeScript', function () use ($spec) {
    it('is the business-days spec', function () use ($spec) {
        expect($spec['document'])->toBe('business-days')
            ->and(count($spec['cases']))->toBeGreaterThanOrEqual(30);
    });

    foreach ($spec['cases'] as $i => $case) {
        $name = sprintf('case %d %s %s', $i, $case['function'], json_encode($case['args'], JSON_THROW_ON_ERROR));

        it($name, function () use ($case) {
            if (($case['error'] ?? false) === true) {
                expect(fn () => businessDaysRun($case['function'], $case['args']))->toThrow(Exception::class);
            } else {
                expect(businessDaysRun($case['function'], $case['args']))->toBe($case['expected']);
            }
        });
    }
});
