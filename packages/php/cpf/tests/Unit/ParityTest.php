<?php

declare(strict_types=1);

use Capibr\Cpf\Cpf;

/*
 * Cross-language parity: spec/cpf.json at the repository root is read by this file
 * and by packages/js/cpf/tests/parity.test.ts. Add or change cases only in that JSON.
 */

/**
 * Walks up from $start to the nearest spec/$file, so the test works from any copy of the
 * package (Infection runs it from a temporary directory).
 */
function cpfSpecPath(string $start, string $file): string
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

/** @var array{document: string, cases: list<array{input: string, valid: bool, reason?: string}>} $spec */
$spec = json_decode((string) file_get_contents(cpfSpecPath(__DIR__, 'cpf.json')), true, 512, JSON_THROW_ON_ERROR);

describe('Parity: spec/cpf.json, same answers in PHP and TypeScript', function () use ($spec) {
    it('is the CPF spec', function () use ($spec) {
        expect($spec['document'])->toBe('cpf')
            ->and($spec['cases'])->not->toBeEmpty();
    });

    foreach ($spec['cases'] as $case) {
        $verb = $case['valid'] ? 'accepts' : 'rejects';

        it("{$verb} {$case['input']}", function () use ($case) {
            $result = Cpf::validateValue($case['input']);

            expect($result->valid)->toBe($case['valid']);
            if (array_key_exists('reason', $case)) {
                expect($result->reason?->value)->toBe($case['reason']);
            }
        });
    }
});
