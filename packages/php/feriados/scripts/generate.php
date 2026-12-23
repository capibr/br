<?php

declare(strict_types=1);

/*
 * Generates src/Rules.php from packages/js/feriados/scripts/regras.json, the single list of
 * holiday rules shared with the TypeScript package. Run with `composer generate`, then
 * `composer format` and review the diff.
 */

$source = __DIR__ . '/../../../js/feriados/scripts/regras.json';
$target = __DIR__ . '/../src/Rules.php';

/** @var array{retrieved: string, rules: list<array<string, mixed>>} $data */
$data = json_decode((string) file_get_contents($source), true, 512, JSON_THROW_ON_ERROR);

$export = static fn (mixed $value): string => match (true) {
    $value === null => 'null',
    is_int($value) => (string) $value,
    default => "'" . str_replace(['\\', "'"], ['\\\\', "\\'"], (string) $value) . "'",
};

$urls = array_values(array_unique(array_map(static fn (array $rule): string => (string) $rule['url'], $data['rules'])));
$rows = [];
foreach ($data['rules'] as $rule) {
    $fields = [
        "'id' => " . $export($rule['id']),
        "'name' => " . $export($rule['name']),
        "'type' => " . $export($rule['type']),
        "'uf' => " . $export($rule['uf']),
        "'month' => " . $export($rule['month'] ?? 0),
        "'day' => " . $export($rule['day'] ?? 0),
        "'easter' => " . $export($rule['easter'] ?? null),
        "'since' => " . $export($rule['since'] ?? 0),
        "'law' => " . $export($rule['law']),
    ];
    $rows[] = '        [' . implode(', ', $fields) . '],';
}

$header = implode("\n", array_map(static fn (string $url): string => ' * - ' . $url, $urls));
$body = implode("\n", $rows);

$php = <<<PHP
<?php

declare(strict_types=1);

namespace Capibr\Feriados;

/**
 * GENERATED FILE, do not edit: run `composer generate` (scripts/generate.php) instead.
 * Source: packages/js/feriados/scripts/regras.json, read from these official pages on {$data['retrieved']}:
{$header}
 *
 * @internal
 */
final class Rules
{
    /**
     * One rule per holiday: a fixed month and day, or `easter` days after (negative: before)
     * Easter Sunday, with month and day 0. `since` is the first year the rule applies to, or 0
     * when it applies to every year.
     *
     * @var list<array{id: string, name: string, type: string, uf: string|null, month: int, day: int, easter: int|null, since: int, law: string}>
     */
    public const ALL = [
{$body}
    ];
}

PHP;

file_put_contents($target, $php);
echo 'wrote ' . $target . ' (' . count($data['rules']) . " rules)\n";
