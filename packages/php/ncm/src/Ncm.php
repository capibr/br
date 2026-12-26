<?php

declare(strict_types=1);

namespace Capibr\Ncm;

use DateTimeInterface;
use InvalidArgumentException;

/**
 * A Nomenclatura Comum do Mercosul (NCM): a tabela vigente embutida e as vigências desde
 * 2022-04-01.
 *
 * Funções estáticas que espelham as do TypeScript:
 *
 * | PHP                             | TypeScript                |
 * | ------------------------------- | ------------------------- |
 * | `Ncm::isValid($code)`           | `isValid(code)`           |
 * | `Ncm::find($code)`              | `find(code)`              |
 * | `Ncm::format($code)`            | `format(code)`            |
 * | `Ncm::chapter($code)`           | `chapter(code)`           |
 * | `Ncm::search($text, $limit)`    | `search(text, limit)`     |
 * | `Ncm::isValidOn($code, $date)`  | `isValidOn(code, date)`   |
 *
 * @api
 */
final class Ncm
{
    /**
     * True quando $code é um código de oito dígitos (subitem) da tabela vigente: o código que
     * vai na nota fiscal. Aceita só dígitos ('01012100') ou os pontos da tabela ('0101.21.00').
     */
    public static function isValid(string $code): bool
    {
        $digits = self::normalize($code);

        return strlen($digits) === 8 && Data::instance()->row($digits) !== null;
    }

    /**
     * O item da tabela vigente, de qualquer nível (capítulo, posição, subposição, item ou
     * subitem), com a descrição, o início da vigência e os itens acima dele; null quando o
     * código não está na tabela.
     *
     * @param string $code Só dígitos ('01012100', '0101') ou com os pontos da tabela
     *                     ('0101.21.00', '0101.2').
     */
    public static function find(string $code): ?NcmInfo
    {
        $digits = self::normalize($code);
        $data = Data::instance();

        return $data->row($digits) === null ? null : self::info($digits, $data);
    }

    /**
     * O código com os pontos da tabela ('0101.21.00', '0101.2'), ou null quando o valor não tem
     * a forma de um código da NCM. Não consulta a tabela: formata também um código que não
     * existe.
     */
    public static function format(string $code): ?string
    {
        $digits = self::normalize($code);

        return $digits === '' ? null : self::mask($digits);
    }

    /**
     * O capítulo (os dois primeiros dígitos) de um código com a forma de um código da NCM, ou
     * null quando a forma não é de código ou o capítulo não está na tabela (como 77). Não
     * confere se o código inteiro existe.
     */
    public static function chapter(string $code): ?NcmItem
    {
        $chapter = substr(self::normalize($code), 0, 2);
        $data = Data::instance();

        return $data->row($chapter) === null ? null : self::item($chapter, $data);
    }

    /**
     * Os códigos de oito dígitos cuja descrição, somada às dos itens acima dele (menos a do
     * capítulo), contém todas as palavras de $text, em ordem de código, até $limit deles. A
     * comparação ignora a caixa e os acentos; as palavras são separadas por espaços em branco
     * ASCII. Um texto sem palavras dá [].
     *
     * @param int $limit Quantos códigos devolver no máximo, um inteiro positivo.
     * @return list<NcmInfo>
     * @throws InvalidArgumentException Quando $limit é menor que 1.
     */
    public static function search(string $text, int $limit = 20): array
    {
        if ($limit < 1) {
            throw new InvalidArgumentException(sprintf('The limit must be a positive integer, got %d.', $limit));
        }
        // Os espaços em branco ASCII viram espaço, e o texto se divide nos espaços.
        $words = [];
        foreach (explode(' ', strtr(Data::fold($text), "\t\n\x0B\f\r", '     ')) as $word) {
            if ($word !== '') {
                $words[] = $word;
            }
        }
        $found = [];
        if ($words === []) {
            return $found;
        }
        $data = Data::instance();
        foreach ($data->leaves as $code => $haystack) {
            if (self::containsAll($haystack, $words)) {
                // Uma chave só de dígitos que não começa com 0 vira inteiro no array do PHP.
                $found[] = self::info((string) $code, $data);
                if (count($found) === $limit) {
                    break;
                }
            }
        }

        return $found;
    }

    /**
     * True quando $code era um código de oito dígitos em vigor na data: pela tabela vigente (a
     * partir do início da vigência de cada código) ou pelo histórico, que começa em 2022-04-01.
     *
     * @param string|DateTimeInterface $date Uma string Y-m-d ou um DateTimeInterface, lido com o
     *                                       próprio ano, mês e dia.
     * @throws InvalidArgumentException Quando a data não é uma data Y-m-d do calendário ou é
     *                                  anterior a 2022-04-01, que o histórico embutido não cobre.
     */
    public static function isValidOn(string $code, string|DateTimeInterface $date): bool
    {
        $day = self::parseDate($date);
        $digits = self::normalize($code);
        if (strlen($digits) !== 8) {
            return false;
        }
        $data = Data::instance();
        $row = $data->row($digits);
        if ($row !== null && $row[1] <= $day) {
            return true;
        }

        return Data::inPeriods($data->periodsOf($digits), $day);
    }

    /**
     * Lê um código como foi digitado: só dígitos ('01012100') ou com os pontos da tabela
     * ('0101.21.00'), com o que o trim() tira nas pontas. Devolve os dígitos, ou '' quando o
     * valor não tem a forma de um código da NCM ('' não é código da tabela).
     */
    private static function normalize(string $value): string
    {
        $text = trim($value);
        $digits = str_replace('.', '', $text);
        if (preg_match('/^(?:\d{2}|\d{4,8})$/D', $digits) !== 1) {
            return '';
        }

        return $text === $digits || $text === self::mask($digits) ? $digits : '';
    }

    /** O código com os pontos da tabela: 0101, 0101.2, 0101.21, 0101.21.1, 0101.21.00. */
    private static function mask(string $digits): string
    {
        if (strlen($digits) <= 4) {
            return $digits;
        }
        $heading = substr($digits, 0, 4) . '.' . substr($digits, 4, 2);

        return strlen($digits) <= 6 ? $heading : $heading . '.' . substr($digits, 6);
    }

    private static function item(string $code, Data $data): NcmItem
    {
        return new NcmItem($code, self::mask($code), $data->rows['c' . $code][0]);
    }

    /** O item de um código da tabela, com o início da vigência e os itens acima dele. */
    private static function info(string $code, Data $data): NcmInfo
    {
        [$description, $startDate] = $data->rows['c' . $code];

        return new NcmInfo(
            $code,
            self::mask($code),
            $description,
            $startDate,
            array_map(
                static fn (string $up): NcmItem => self::item($up, $data),
                $data->ancestors($code),
            ),
        );
    }

    /** @param list<string> $words */
    private static function containsAll(string $haystack, array $words): bool
    {
        foreach ($words as $word) {
            if (!str_contains($haystack, $word)) {
                return false;
            }
        }

        return true;
    }

    /**
     * Lê uma data e a devolve como Y-m-d.
     *
     * @throws InvalidArgumentException
     */
    private static function parseDate(string|DateTimeInterface $value): string
    {
        $text = $value instanceof DateTimeInterface ? $value->format('Y-m-d') : $value;
        if (preg_match('/^(\d{4})-(\d{2})-(\d{2})$/D', $text, $match) !== 1) {
            throw new InvalidArgumentException(sprintf('Expected a date as Y-m-d, got "%s".', $text));
        }
        if ($text < Data::HISTORY_START) {
            throw new InvalidArgumentException(sprintf('The history starts on %s, got %s.', Data::HISTORY_START, $text));
        }
        if (!checkdate((int) $match[2], (int) $match[3], (int) $match[1])) {
            throw new InvalidArgumentException(sprintf('%s is not a calendar date.', $text));
        }

        return $text;
    }
}
