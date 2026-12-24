<?php

declare(strict_types=1);

use Capibr\Ncm\Data;
use Capibr\Ncm\Ncm;
use Capibr\Ncm\NcmInfo;

/*
 * Paridade entre linguagens: spec/ncm.json, na raiz do repositório, é lido por este
 * arquivo, por packages/js/ncm/tests/parity.test.ts e pelos testes de paridade de Python
 * e Java. Inclua ou altere casos só nesse JSON.
 */

/**
 * Sobe a partir de $start até o spec/$file mais próximo, para o teste funcionar em
 * qualquer cópia do pacote (o Infection o roda a partir de um diretório temporário).
 */
function ncmSpecPath(string $start, string $file): string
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
 *     counts: array{items: int, codes: int, chapters: int, endedPeriods: int},
 *     cases: list<array{input: string, valid: bool, find?: array<string, mixed>}>,
 *     format: list<array{input: string, formatted: string|null}>,
 *     chapter: list<array{input: string, chapter: array<string, string>|null}>,
 *     search: list<array{text: string, limit?: int, codes: list<string>}>,
 *     searchLimitErrors: list<int>,
 *     isValidOn: list<array{input: string, date: string, valid: bool}>,
 *     dateErrors: list<string>,
 * } $spec
 */
$spec = json_decode((string) file_get_contents(ncmSpecPath(__DIR__, 'ncm.json')), true, 512, JSON_THROW_ON_ERROR);

describe('Parity: spec/ncm.json, same answers in every language', function () use ($spec) {
    it('is the NCM spec, with the counts of the embedded data', function () use ($spec) {
        $data = Data::instance();
        $chapters = array_filter(array_keys($data->rows), static fn (string $key): bool => strlen($key) === 3);
        $ended = array_sum(array_map(count(...), $data->periods));
        expect($spec['document'])->toBe('ncm')
            ->and($data->rows)->toHaveCount($spec['counts']['items'])
            ->and($data->leaves)->toHaveCount($spec['counts']['codes'])
            ->and($chapters)->toHaveCount($spec['counts']['chapters'])
            ->and($ended)->toBe($spec['counts']['endedPeriods']);
    });

    foreach ($spec['cases'] as $i => $case) {
        $name = sprintf('case %d reads %s', $i, json_encode($case['input'], JSON_THROW_ON_ERROR));

        it($name, function () use ($case) {
            $found = Ncm::find($case['input']);
            expect(Ncm::isValid($case['input']))->toBe($case['valid'])
                ->and($found?->toArray())->toBe($case['find'] ?? null);
            if ($found !== null) {
                expect($found)->toBeInstanceOf(NcmInfo::class);
            }
        });
    }

    foreach ($spec['format'] as $i => $case) {
        $name = sprintf('format case %d reads %s', $i, json_encode($case['input'], JSON_THROW_ON_ERROR));

        it($name, function () use ($case) {
            expect(Ncm::format($case['input']))->toBe($case['formatted']);
        });
    }

    foreach ($spec['chapter'] as $i => $case) {
        $name = sprintf('chapter case %d reads %s', $i, json_encode($case['input'], JSON_THROW_ON_ERROR));

        it($name, function () use ($case) {
            expect(Ncm::chapter($case['input'])?->toArray())->toBe($case['chapter']);
        });
    }

    foreach ($spec['search'] as $i => $case) {
        $name = sprintf('search case %d looks for %s', $i, json_encode($case['text'], JSON_THROW_ON_ERROR));

        it($name, function () use ($case) {
            $found = array_key_exists('limit', $case)
                ? Ncm::search($case['text'], $case['limit'])
                : Ncm::search($case['text']);
            expect(array_map(static fn (NcmInfo $info): string => $info->code, $found))->toBe($case['codes']);
        });
    }

    it('rejects the limits of searchLimitErrors', function () use ($spec) {
        foreach ($spec['searchLimitErrors'] as $limit) {
            expect(fn () => Ncm::search('cavalos', $limit))->toThrow(InvalidArgumentException::class);
        }
    });

    foreach ($spec['isValidOn'] as $i => $case) {
        $name = sprintf(
            'isValidOn case %d reads %s on %s',
            $i,
            json_encode($case['input'], JSON_THROW_ON_ERROR),
            $case['date'],
        );

        it($name, function () use ($case) {
            expect(Ncm::isValidOn($case['input'], $case['date']))->toBe($case['valid']);
        });
    }

    it('rejects the dates of dateErrors', function () use ($spec) {
        foreach ($spec['dateErrors'] as $date) {
            expect(fn () => Ncm::isValidOn('01012100', $date))->toThrow(InvalidArgumentException::class);
        }
    });
});
