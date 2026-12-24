<?php

declare(strict_types=1);

namespace Capibr\Banks;

/**
 * Os participantes do STR, pela lista do Banco Central: busca pelo código de três dígitos e
 * pelo ISPB.
 *
 * Funções estáticas que espelham as do TypeScript:
 *
 * | PHP                        | TypeScript         |
 * | -------------------------- | ------------------ |
 * | `Banks::findByCode($code)` | `findByCode(code)` |
 * | `Banks::findByIspb($ispb)` | `findByIspb(ispb)` |
 * | `Banks::all()`             | `all()`            |
 *
 * @api
 */
final class Banks
{
    /**
     * O participante com o código de três dígitos, ou null quando o valor não tem forma de
     * código ou nenhum participante o tem. Um participante sem código (Selic, CIP, B3) só é
     * achado pelo ISPB.
     *
     * @param int|string $code O código como inteiro (1) ou string ('001', ' 341 ').
     */
    public static function findByCode(int|string $code): ?Bank
    {
        // Um valor sem forma de código vira null, que não é o código de nenhuma entrada com
        // código: a busca não pode cair num participante sem código.
        return self::find('code', self::normalize($code, '/^\d{1,3}$/', 3));
    }

    /**
     * O participante com o ISPB, ou null quando o valor não tem forma de ISPB ou nenhum
     * participante o tem.
     *
     * @param int|string $ispb O ISPB como inteiro (60701190) ou string de até 8 dígitos
     *                         ('00000000').
     */
    public static function findByIspb(int|string $ispb): ?Bank
    {
        return self::find('ispb', self::normalize($ispb, '/^\d{1,8}$/', 8));
    }

    /**
     * Todos os participantes da lista, em ordem crescente de ISPB.
     *
     * @return list<Bank>
     */
    public static function all(): array
    {
        return array_map(
            fn (array $entry): Bank => new Bank(
                $entry['ispb'],
                $entry['shortName'],
                $entry['code'],
                $entry['compe'],
                $entry['mainAccess'],
                $entry['fullName'],
                $entry['startDate'],
            ),
            Table::ALL,
        );
    }

    /**
     * A primeira entrada cujo campo $key é $value (sem conversão de tipo), ou null.
     *
     * @param 'code'|'ispb' $key
     */
    private static function find(string $key, ?string $value): ?Bank
    {
        if ($value === null) {
            return null;
        }
        foreach (Table::ALL as $entry) {
            if ($entry[$key] === $value) {
                return new Bank(
                    $entry['ispb'],
                    $entry['shortName'],
                    $entry['code'],
                    $entry['compe'],
                    $entry['mainAccess'],
                    $entry['fullName'],
                    $entry['startDate'],
                );
            }
        }

        return null;
    }

    /**
     * Lê um código ou ISPB como foi digitado: um inteiro, ou uma string de dígitos ASCII com
     * espaços em branco ASCII em qualquer posição (' 1 ', '0 0 1'). Devolve o valor completado
     * com zeros à esquerda até $length dígitos, ou null quando ele não casa com $pattern.
     */
    private static function normalize(int|string $value, string $pattern, int $length): ?string
    {
        $digits = preg_replace('/[\x09-\x0D\x20]/', '', (string) $value) ?? '';

        return preg_match($pattern, $digits, $match) === 1
            ? str_pad($match[0], $length, '0', STR_PAD_LEFT)
            : null;
    }
}
