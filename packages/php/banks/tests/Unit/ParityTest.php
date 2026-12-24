<?php

declare(strict_types=1);

use Capibr\Banks\Bank;
use Capibr\Banks\Banks;

/*
 * Paridade entre linguagens: spec/banks.json, na raiz do repositório, é lido por este
 * arquivo, por packages/js/banks/tests/parity.test.ts e pelos testes de paridade de Python
 * e Java. Inclua ou altere casos só nesse JSON.
 */

/**
 * Sobe a partir de $start até o spec/$file mais próximo, para o teste funcionar em
 * qualquer cópia do pacote (o Infection o roda a partir de um diretório temporário).
 */
function banksSpecPath(string $start, string $file): string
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
 *     count: int,
 *     withCode: int,
 *     first: array<string, mixed>,
 *     last: array<string, mixed>,
 *     codeCases: list<array{input: string|int, bank: array<string, mixed>|null}>,
 *     ispbCases: list<array{input: string|int, bank: array<string, mixed>|null}>,
 * } $spec
 */
$spec = json_decode((string) file_get_contents(banksSpecPath(__DIR__, 'banks.json')), true, 512, JSON_THROW_ON_ERROR);

describe('Parity: spec/banks.json, same answers in every language', function () use ($spec) {
    it('is the banks spec', function () use ($spec) {
        expect($spec['document'])->toBe('banks')
            ->and($spec['codeCases'])->not->toBeEmpty()
            ->and($spec['ispbCases'])->not->toBeEmpty();
    });

    it("lists {$spec['count']} participants, {$spec['withCode']} of them with a code", function () use ($spec) {
        $list = Banks::all();
        $withCode = array_filter($list, fn (Bank $bank): bool => $bank->code !== null);
        expect($list)->toHaveCount($spec['count'])
            ->and($withCode)->toHaveCount($spec['withCode'])
            ->and($list[0]->toArray())->toBe($spec['first'])
            ->and($list[count($list) - 1]->toArray())->toBe($spec['last']);
    });

    it('finds every participant by its ISPB, and those with a code by the code', function () {
        foreach (Banks::all() as $bank) {
            expect(Banks::findByIspb($bank->ispb))->toEqual($bank);
            if ($bank->code !== null) {
                expect(Banks::findByCode($bank->code))->toEqual($bank);
            }
        }
    });

    foreach ($spec['codeCases'] as $i => $case) {
        $name = sprintf('code case %d reads %s', $i, json_encode($case['input'], JSON_THROW_ON_ERROR));

        it($name, function () use ($case) {
            expect(Banks::findByCode($case['input'])?->toArray())->toBe($case['bank']);
        });
    }

    foreach ($spec['ispbCases'] as $i => $case) {
        $name = sprintf('ISPB case %d reads %s', $i, json_encode($case['input'], JSON_THROW_ON_ERROR));

        it($name, function () use ($case) {
            expect(Banks::findByIspb($case['input'])?->toArray())->toBe($case['bank']);
        });
    }
});
