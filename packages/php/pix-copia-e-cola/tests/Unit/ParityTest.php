<?php

declare(strict_types=1);

use Capibr\Core\Contracts\DocumentMeta;
use Capibr\PixCopiaECola\PixCopiaECola;

/*
 * Paridade entre linguagens: spec/pix-copia-e-cola.json, na raiz do repositório, é lido por este
 * arquivo, por packages/js/pix-copia-e-cola/tests/parity.test.ts e pelos testes de paridade de Python
 * e Java. Inclua ou altere casos só nesse JSON.
 */

/**
 * Sobe a partir de $start até o spec/$file mais próximo, para o teste funcionar em
 * qualquer cópia do pacote (o Infection o roda a partir de um diretório temporário).
 */
function pixCopiaEColaSpecPath(string $start, string $file): string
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

/**
 * @var array{
 *     document: string,
 *     cases: list<array{
 *         input: string,
 *         valid: bool,
 *         reason?: string,
 *         normalized?: string,
 *         formatted?: string,
 *         meta?: array<string, string|bool|null>|null,
 *         details?: array<string, string|int|null>|null,
 *     }>,
 *     buildCases: list<array{
 *         options: array<string, string|int|bool>,
 *         output?: string,
 *         error?: bool,
 *     }>,
 * } $spec
 */
$spec = json_decode((string) file_get_contents(pixCopiaEColaSpecPath(__DIR__, 'pix-copia-e-cola.json')), true, 512, JSON_THROW_ON_ERROR);

describe('Parity: spec/pix-copia-e-cola.json, same answers in PHP and TypeScript', function () use ($spec) {
    it('is the PIX copia e cola spec', function () use ($spec) {
        expect($spec['document'])->toBe('pix-copia-e-cola')
            ->and($spec['cases'])->not->toBeEmpty();
    });

    foreach ($spec['cases'] as $i => $case) {
        $verb = $case['valid'] ? 'accepts' : 'rejects';
        // O número do caso mantém os nomes únicos: o Pest descarta a pontuação, então duas
        // entradas que só diferem nos separadores colidiriam.
        $name = sprintf('case %d %s %s', $i, $verb, json_encode($case['input'], JSON_THROW_ON_ERROR));

        it($name, function () use ($case) {
            $result = PixCopiaECola::validateValue($case['input']);

            expect($result->valid)->toBe($case['valid'])
                ->and($result->reason?->value)->toBe($case['reason'] ?? null);
            if (array_key_exists('normalized', $case)) {
                expect($result->normalized)->toBe($case['normalized'])
                    ->and(PixCopiaECola::stripValue($case['input']))->toBe($case['normalized']);
            }
            if (array_key_exists('formatted', $case)) {
                expect(PixCopiaECola::formatValue($case['input']))->toBe($case['formatted']);
            }
            if (!$case['valid']) {
                expect($result->meta)->toBeNull();
            } elseif (array_key_exists('meta', $case)) {
                // Um campo que o spec omite deve ser null.
                $expected = $case['meta'] === null ? null : new DocumentMeta(...$case['meta']);
                expect($result->meta)->toEqual($expected);
            }
            if (array_key_exists('details', $case)) {
                $details = $case['details'];
                expect(PixCopiaECola::parseValue($case['input'])?->toArray())->toBe($details);
            }
        });
    }

    foreach ($spec['buildCases'] as $i => $case) {
        $verb = array_key_exists('error', $case) ? 'throws for' : 'builds';
        $name = sprintf('build case %d %s %s', $i, $verb, json_encode($case['options'], JSON_THROW_ON_ERROR));

        it($name, function () use ($case) {
            if (array_key_exists('error', $case)) {
                expect(fn () => PixCopiaECola::build(...$case['options']))->toThrow(InvalidArgumentException::class);
            } else {
                expect(PixCopiaECola::build(...$case['options']))->toBe($case['output']);
            }
        });
    }
});
