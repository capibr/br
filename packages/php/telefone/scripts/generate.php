<?php

/*
 * Escreve src/ShortCodes.php a partir de scripts/codigos-utilidade-publica.json.
 *
 * O JSON traz os códigos de acesso a Serviços de Utilidade Pública transcritos da página
 * da Anatel, com a URL e a data da consulta (o mesmo arquivo de
 * packages/js/telefone/scripts). Rode de qualquer diretório:
 *
 *     php packages/php/telefone/scripts/generate.php
 */

declare(strict_types=1);

/** @var array{retrieved: string, source: string, codes: list<array{code: string, type: string}>} $source */
$source = json_decode((string) file_get_contents(__DIR__ . '/codigos-utilidade-publica.json'), true, 512, JSON_THROW_ON_ERROR);
$target = __DIR__ . '/../src/ShortCodes.php';

$lines = [
    '<?php',
    '',
    'declare(strict_types=1);',
    '',
    '// Gerado por scripts/generate.php a partir de scripts/codigos-utilidade-publica.json. Não edite.',
    '//',
    '// Fonte: Anatel, Serviços de Utilidade Pública e de Emergência, consultados em',
    "// {$source['retrieved']} em:",
    "//   {$source['source']}",
    '',
    'namespace Capibr\\Telefone;',
    '',
    '/**',
    ' * Todos os códigos curtos designados, por tipo, em ordem crescente.',
    ' *',
    ' * @internal',
    ' */',
    'final class ShortCodes',
    '{',
];
foreach (['emergency' => 'EMERGENCY', 'public_utility' => 'PUBLIC_UTILITY'] as $type => $constant) {
    $lines[] = "    /** @var list<string> Códigos do tipo {$type}. */";
    $lines[] = "    public const {$constant} = [";
    foreach ($source['codes'] as $code) {
        if ($code['type'] === $type) {
            $lines[] = "        '{$code['code']}',";
        }
    }
    $lines[] = '    ];';
    $lines[] = '';
}
array_pop($lines);
array_push($lines, '}', '');

file_put_contents($target, implode("\n", $lines));
echo 'wrote ' . realpath($target) . ' (' . count($source['codes']) . " codes)\n";
