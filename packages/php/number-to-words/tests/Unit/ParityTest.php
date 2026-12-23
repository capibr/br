<?php

declare(strict_types=1);

use Capibr\NumberToWords\Extenso;

/*
 * Paridade entre linguagens: spec/number-to-words.json, na raiz do repositório, é lido por este
 * arquivo, por packages/js/number-to-words/tests/parity.test.ts e pelos testes de paridade de Python
 * e Java. Inclua ou altere casos só nesse JSON.
 */

/**
 * Sobe a partir de $start até o spec/$file mais próximo, para o teste funcionar em
 * qualquer cópia do pacote (o Infection o roda a partir de um diretório temporário).
 */
function extensoSpecPath(string $start, string $file): string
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

/** @param array{value: int|string, feminino?: bool, quatorze?: bool} $a */
function extensoRun(string $function, array $a): string
{
    return match ($function) {
        'numero' => Extenso::numero($a['value'], $a['feminino'] ?? false, $a['quatorze'] ?? false),
        'moeda' => Extenso::moeda($a['value'], $a['quatorze'] ?? false),
        'ordinal' => Extenso::ordinal($a['value'], $a['feminino'] ?? false),
        default => throw new LogicException("Unknown function {$function}"),
    };
}

/**
 * @var array{
 *     document: string,
 *     cases: list<array{function: string, args: array{value: int|string, feminino?: bool, quatorze?: bool}, expected?: string, error?: bool}>,
 * } $spec
 */
$spec = json_decode((string) file_get_contents(extensoSpecPath(__DIR__, 'number-to-words.json')), true, 512, JSON_THROW_ON_ERROR);

describe('Parity: spec/number-to-words.json, same answers in PHP and TypeScript', function () use ($spec) {
    it('is the extenso spec', function () use ($spec) {
        expect($spec['document'])->toBe('extenso')
            ->and(count($spec['cases']))->toBeGreaterThanOrEqual(30);
    });

    foreach ($spec['cases'] as $i => $case) {
        $name = sprintf('case %d %s %s', $i, $case['function'], json_encode($case['args'], JSON_THROW_ON_ERROR));

        it($name, function () use ($case) {
            if (($case['error'] ?? false) === true) {
                expect(fn () => extensoRun($case['function'], $case['args']))->toThrow(InvalidArgumentException::class);
            } else {
                expect(extensoRun($case['function'], $case['args']))->toBe($case['expected']);
            }
        });
    }
});
