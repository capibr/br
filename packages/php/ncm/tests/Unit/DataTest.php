<?php

declare(strict_types=1);

use Capibr\Ncm\Data;

describe('the embedded table', function () {
    it('is read once and kept', function () {
        expect(Data::instance())->toBe(Data::instance());
    });

    it('reads every row in code order, with the start date or 2022-04-01', function () {
        $data = Data::instance();
        $keys = array_keys($data->rows);
        $sorted = $keys;
        sort($sorted, SORT_STRING);
        expect(Data::HISTORY_START)->toBe('2022-04-01')
            ->and($data->rows['c01'])->toBe(['Animais vivos.', '2022-04-01'])
            ->and($keys[0])->toBe('c01')
            ->and($keys[count($keys) - 1])->toBe('c97069000')
            ->and($keys)->toBe($sorted)
            ->and($data->row('02071210'))->toBe(['Com miudezas', '2023-04-01'])
            ->and($data->row('38249983')[1] ?? null)->toBe('2026-11-01')
            ->and($data->row('0101.21.00'))->toBeNull()
            ->and($data->row(''))->toBeNull();
    });

    it('reads the ended periods of each code, in date order', function () {
        $data = Data::instance();
        expect($data->periodsOf('29309051'))->toBe([
            ['2022-04-01', '2024-03-31'],
            ['2024-04-01', '2026-01-31'],
        ])
            ->and($data->periodsOf('02071200'))->toBe([['2022-04-01', '2023-03-31']])
            ->and($data->periodsOf('01012100'))->toBe([]);
    });

    it('tells whether a day falls in a period, both ends included', function () {
        $periods = [['2023-01-01', '2023-06-30'], ['2024-04-01', '2026-01-31']];
        expect(Data::inPeriods($periods, '2022-12-31'))->toBeFalse()
            ->and(Data::inPeriods($periods, '2023-01-01'))->toBeTrue()
            ->and(Data::inPeriods($periods, '2023-06-30'))->toBeTrue()
            ->and(Data::inPeriods($periods, '2023-07-01'))->toBeFalse()
            ->and(Data::inPeriods($periods, '2024-03-31'))->toBeFalse()
            ->and(Data::inPeriods($periods, '2024-04-01'))->toBeTrue()
            ->and(Data::inPeriods($periods, '2026-02-01'))->toBeFalse()
            ->and(Data::inPeriods([], '2024-04-01'))->toBeFalse();
    });

    it('finds the rows above a code, from the chapter down', function () {
        $data = Data::instance();
        expect($data->ancestors('01012100'))->toBe(['01', '0101', '01012'])
            ->and($data->ancestors('01022911'))->toBe(['01', '0102', '01022', '010229', '0102291'])
            ->and($data->ancestors('04090000'))->toBe(['04'])
            ->and($data->ancestors('0101'))->toBe(['01'])
            ->and($data->ancestors('01'))->toBe([]);
    });

    it('keeps the text each 8-digit code is searched in, without the chapter', function () {
        $leaves = Data::instance()->leaves;
        expect($leaves)->toHaveCount(10516)
            ->and(array_key_first($leaves))->toBe('01012100')
            ->and($leaves['01012100'])->toBe("cavalos, asininos e muares, vivos.\ncavalos:\nreprodutores de raca pura")
            ->and($leaves['04090000'])->toBe('mel natural.')
            ->and($leaves[84713012])->toBeString();
        foreach (array_keys($leaves) as $code) {
            expect(strlen((string) $code))->toBe(8);
        }
    });
});

describe('Data::fold()', function () {
    it('lowercases ASCII letters and takes the accent off the Latin-1 letters', function () {
        expect(Data::fold('ABCDEFGHIJKLMNOPQRSTUVWXYZ'))->toBe('abcdefghijklmnopqrstuvwxyz')
            ->and(Data::fold('ÀÁÂÃÄÅàáâãäå'))->toBe('aaaaaaaaaaaa')
            ->and(Data::fold('Çç'))->toBe('cc')
            ->and(Data::fold('ÈÉÊËẼèéêëẽ'))->toBe('eeeeeeeeee')
            ->and(Data::fold('ÌÍÎÏìíîï'))->toBe('iiiiiiii')
            ->and(Data::fold('Ññ'))->toBe('nn')
            ->and(Data::fold('ÒÓÔÕÖòóôõö'))->toBe('oooooooooo')
            ->and(Data::fold('ÙÚÛÜùúûü'))->toBe('uuuuuuuu')
            ->and(Data::fold('Ýýÿ'))->toBe('yyy');
    });

    it('drops the combining marks from U+0300 to U+036F only', function () {
        $marks = '';
        for ($cp = 0x300; $cp <= 0x36F; $cp++) {
            $marks .= chr(0xC0 | ($cp >> 6)) . chr(0x80 | ($cp & 0x3F));
        }
        expect(Data::fold("e\u{301}a\u{300}o\u{303}c\u{327}"))->toBe('eaoc')
            ->and(Data::fold("a{$marks}b"))->toBe('ab')
            ->and(Data::fold("a\u{2FF}b\u{370}c"))->toBe("a\u{2FF}b\u{370}c");
    });

    it('keeps everything else as it is', function () {
        expect(Data::fold('abc 123 .,;:-/()'))->toBe('abc 123 .,;:-/()')
            ->and(Data::fold('ßÆæØøÐÞ×÷µ°ºª³ΩΣЖ'))->toBe('ßÆæØøÐÞ×÷µ°ºª³ΩΣЖ')
            ->and(Data::fold("𝐀\u{A0}\t"))->toBe("𝐀\u{A0}\t")
            ->and(Data::fold("\xC3"))->toBe("\xC3")
            ->and(Data::fold(''))->toBe('');
    });
});
