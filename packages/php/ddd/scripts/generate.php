<?php

/*
 * Escreve src/Codes.php a partir de scripts/codigos-nacionais.json.
 *
 * O JSON traz os Códigos Nacionais (DDD) transcritos das tabelas da Anatel, com as URLs de
 * origem e a data da consulta (o mesmo arquivo de packages/js/ddd/scripts). Rode de
 * qualquer diretório:
 *
 *     php packages/php/ddd/scripts/generate.php
 */

declare(strict_types=1);

/** @var array{retrieved: string, sources: list<string>, codes: list<array{ddd: string, uf: string, ufs: list<string>, cities: list<string>}>} $source */
$source = json_decode((string) file_get_contents(__DIR__ . '/codigos-nacionais.json'), true, 512, JSON_THROW_ON_ERROR);
$target = __DIR__ . '/../src/Codes.php';

$quote = fn (string $value): string => "'" . str_replace(['\\', "'"], ['\\\\', "\\'"], $value) . "'";
$list = fn (array $values): string => '[' . implode(', ', array_map($quote, $values)) . ']';

$lines = [
    '<?php',
    '',
    'declare(strict_types=1);',
    '',
    '// Gerado por scripts/generate.php a partir de scripts/codigos-nacionais.json. Não edite.',
    '//',
    '// Fonte: Anatel, Plano Geral de Códigos Nacionais (PGCN) e Áreas Locais, consultados em',
    "// {$source['retrieved']} em:",
];
foreach ($source['sources'] as $url) {
    $lines[] = "//   {$url}";
}
array_push(
    $lines,
    '',
    'namespace Capibr\\Ddd;',
    '',
    '/**',
    ' * Todos os Códigos Nacionais em vigor, em ordem crescente.',
    ' *',
    ' * @internal',
    ' */',
    'final class Codes',
    '{',
    '    /** @var list<array{ddd: string, uf: string, ufs: list<string>, cities: list<string>}> */',
    '    public const ALL = [',
);
foreach ($source['codes'] as $code) {
    $lines[] = '        [';
    $lines[] = "            'ddd' => {$quote($code['ddd'])},";
    $lines[] = "            'uf' => {$quote($code['uf'])},";
    $lines[] = "            'ufs' => {$list($code['ufs'])},";
    $lines[] = "            'cities' => {$list($code['cities'])},";
    $lines[] = '        ],';
}
array_push($lines, '    ];', '}', '');

file_put_contents($target, implode("\n", $lines));
echo 'wrote ' . realpath($target) . ' (' . count($source['codes']) . " codes)\n";
