<?php

declare(strict_types=1);

namespace Capibr\Ddd;

use Capibr\Core\Support\Uf;

/**
 * Os Códigos Nacionais (DDD) do plano de numeração da Anatel.
 *
 * Funções estáticas que espelham as do TypeScript:
 *
 * | PHP                   | TypeScript      |
 * | --------------------- | --------------- |
 * | `Ddd::info($ddd)`     | `info(ddd)`     |
 * | `Ddd::isValid($ddd)`  | `isValid(ddd)`  |
 * | `Ddd::byUf($uf)`      | `byUf(uf)`      |
 * | `Ddd::all()`          | `all()`         |
 *
 * @api
 */
final class Ddd
{
    /**
     * A entrada do código, ou null quando ele não é um Código Nacional em vigor.
     *
     * @param int|string $ddd O código como inteiro (11) ou string ('11', '(11)', '011').
     */
    public static function info(int|string $ddd): ?DddInfo
    {
        $code = self::normalize($ddd);
        foreach (Codes::ALL as $entry) {
            if ($entry['ddd'] === $code) {
                return new DddInfo($entry['ddd'], $entry['uf'], $entry['ufs'], $entry['cities']);
            }
        }

        return null;
    }

    /** True quando $ddd é um Código Nacional em vigor ('11', '(61)', '011', 11). */
    public static function isValid(int|string $ddd): bool
    {
        return self::info($ddd) !== null;
    }

    /**
     * Os códigos usados num estado, em ordem crescente: todo código com algum município do
     * estado na tabela da Anatel (byUf('GO') inclui '61'). Um estado desconhecido dá [].
     *
     * @param string $uf A sigla da UF, lida por {@see Uf::normalize()}: só o que trim() remove
     *                   sai das pontas e só as letras ASCII mudam de caixa (' sp ' é SP, 'S P'
     *                   não é estado).
     * @return list<string>
     */
    public static function byUf(string $uf): array
    {
        // Um estado desconhecido vira null, que não está em nenhuma lista de UFs: sai [].
        $target = Uf::normalize($uf);
        $codes = [];
        foreach (Codes::ALL as $entry) {
            if (in_array($target, $entry['ufs'], true)) {
                $codes[] = $entry['ddd'];
            }
        }

        return $codes;
    }

    /**
     * Todos os Códigos Nacionais em vigor, em ordem crescente do código.
     *
     * @return list<DddInfo>
     */
    public static function all(): array
    {
        return array_map(
            fn (array $entry): DddInfo => new DddInfo($entry['ddd'], $entry['uf'], $entry['ufs'], $entry['cities']),
            Codes::ALL,
        );
    }

    /**
     * Lê um DDD como foi digitado: um inteiro, ou uma string com espaços em branco ASCII e
     * parênteses opcionais em volta (' (11) ') e o prefixo nacional 0 opcional no início ('011').
     * Devolve os dois dígitos, ou null quando o valor não tem formato de DDD.
     */
    private static function normalize(int|string $ddd): ?string
    {
        $value = preg_replace('/[\x09-\x0D\x20()]/', '', (string) $ddd) ?? '';

        return preg_match('/^0?(\d{2})$/', $value, $match) === 1 ? $match[1] : null;
    }
}
