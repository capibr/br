<?php

declare(strict_types=1);

namespace Capibr\Ncm;

/**
 * A Tabela NCM embutida, lida uma vez do texto de {@see Table}.
 *
 * @internal
 */
final class Data
{
    /** O início do histórico embutido: a entrada em vigor da NCM 2022. */
    public const HISTORY_START = '2022-04-01';

    /** Os tamanhos de código dos níveis acima do subitem: capítulo, posição, subposições e item. */
    private const LEVELS = [2, 4, 5, 6, 7];

    /** As letras que a busca lê em minúsculas e sem o acento, e os acentos que ela tira. */
    private const FOLD = [
        'A' => 'a', 'B' => 'b', 'C' => 'c', 'D' => 'd', 'E' => 'e', 'F' => 'f', 'G' => 'g',
        'H' => 'h', 'I' => 'i', 'J' => 'j', 'K' => 'k', 'L' => 'l', 'M' => 'm', 'N' => 'n',
        'O' => 'o', 'P' => 'p', 'Q' => 'q', 'R' => 'r', 'S' => 's', 'T' => 't', 'U' => 'u',
        'V' => 'v', 'W' => 'w', 'X' => 'x', 'Y' => 'y', 'Z' => 'z',
        'À' => 'a', 'Á' => 'a', 'Â' => 'a', 'Ã' => 'a', 'Ä' => 'a', 'Å' => 'a',
        'à' => 'a', 'á' => 'a', 'â' => 'a', 'ã' => 'a', 'ä' => 'a', 'å' => 'a',
        'Ç' => 'c', 'ç' => 'c',
        'È' => 'e', 'É' => 'e', 'Ê' => 'e', 'Ë' => 'e', 'Ẽ' => 'e',
        'è' => 'e', 'é' => 'e', 'ê' => 'e', 'ë' => 'e', 'ẽ' => 'e',
        'Ì' => 'i', 'Í' => 'i', 'Î' => 'i', 'Ï' => 'i', 'ì' => 'i', 'í' => 'i', 'î' => 'i', 'ï' => 'i',
        'Ñ' => 'n', 'ñ' => 'n',
        'Ò' => 'o', 'Ó' => 'o', 'Ô' => 'o', 'Õ' => 'o', 'Ö' => 'o',
        'ò' => 'o', 'ó' => 'o', 'ô' => 'o', 'õ' => 'o', 'ö' => 'o',
        'Ù' => 'u', 'Ú' => 'u', 'Û' => 'u', 'Ü' => 'u', 'ù' => 'u', 'ú' => 'u', 'û' => 'u', 'ü' => 'u',
        'Ý' => 'y', 'ý' => 'y', 'ÿ' => 'y',
        // Os acentos combinantes, de U+0300 a U+036F, saem do texto.
        "\u{0300}" => '', "\u{0301}" => '', "\u{0302}" => '', "\u{0303}" => '', "\u{0304}" => '', "\u{0305}" => '',
        "\u{0306}" => '', "\u{0307}" => '', "\u{0308}" => '', "\u{0309}" => '', "\u{030A}" => '', "\u{030B}" => '',
        "\u{030C}" => '', "\u{030D}" => '', "\u{030E}" => '', "\u{030F}" => '', "\u{0310}" => '', "\u{0311}" => '',
        "\u{0312}" => '', "\u{0313}" => '', "\u{0314}" => '', "\u{0315}" => '', "\u{0316}" => '', "\u{0317}" => '',
        "\u{0318}" => '', "\u{0319}" => '', "\u{031A}" => '', "\u{031B}" => '', "\u{031C}" => '', "\u{031D}" => '',
        "\u{031E}" => '', "\u{031F}" => '', "\u{0320}" => '', "\u{0321}" => '', "\u{0322}" => '', "\u{0323}" => '',
        "\u{0324}" => '', "\u{0325}" => '', "\u{0326}" => '', "\u{0327}" => '', "\u{0328}" => '', "\u{0329}" => '',
        "\u{032A}" => '', "\u{032B}" => '', "\u{032C}" => '', "\u{032D}" => '', "\u{032E}" => '', "\u{032F}" => '',
        "\u{0330}" => '', "\u{0331}" => '', "\u{0332}" => '', "\u{0333}" => '', "\u{0334}" => '', "\u{0335}" => '',
        "\u{0336}" => '', "\u{0337}" => '', "\u{0338}" => '', "\u{0339}" => '', "\u{033A}" => '', "\u{033B}" => '',
        "\u{033C}" => '', "\u{033D}" => '', "\u{033E}" => '', "\u{033F}" => '', "\u{0340}" => '', "\u{0341}" => '',
        "\u{0342}" => '', "\u{0343}" => '', "\u{0344}" => '', "\u{0345}" => '', "\u{0346}" => '', "\u{0347}" => '',
        "\u{0348}" => '', "\u{0349}" => '', "\u{034A}" => '', "\u{034B}" => '', "\u{034C}" => '', "\u{034D}" => '',
        "\u{034E}" => '', "\u{034F}" => '', "\u{0350}" => '', "\u{0351}" => '', "\u{0352}" => '', "\u{0353}" => '',
        "\u{0354}" => '', "\u{0355}" => '', "\u{0356}" => '', "\u{0357}" => '', "\u{0358}" => '', "\u{0359}" => '',
        "\u{035A}" => '', "\u{035B}" => '', "\u{035C}" => '', "\u{035D}" => '', "\u{035E}" => '', "\u{035F}" => '',
        "\u{0360}" => '', "\u{0361}" => '', "\u{0362}" => '', "\u{0363}" => '', "\u{0364}" => '', "\u{0365}" => '',
        "\u{0366}" => '', "\u{0367}" => '', "\u{0368}" => '', "\u{0369}" => '', "\u{036A}" => '', "\u{036B}" => '',
        "\u{036C}" => '', "\u{036D}" => '', "\u{036E}" => '', "\u{036F}" => '',
    ];

    private static ?self $instance = null;

    /**
     * As linhas da tabela pelo código, em ordem de código: descrição e início da vigência.
     *
     * @var array<string, array{string, string}>
     */
    public readonly array $rows;

    /**
     * Os períodos encerrados de cada código de oito dígitos: início e fim, Y-m-d.
     *
     * @var array<string, list<array{string, string}>>
     */
    public readonly array $periods;

    /**
     * Os códigos de oito dígitos, cada um com o texto em que a busca procura.
     *
     * @var array<string, string>
     */
    public readonly array $leaves;

    private function __construct()
    {
        $rows = [];
        foreach (explode("\n", Table::TABLE) as $line) {
            $fields = explode("\t", $line);
            // As chaves são strings de dígitos; o prefixo 'c' impede o PHP de virá-las inteiros.
            $rows['c' . $fields[0]] = [$fields[1], $fields[2] ?? self::HISTORY_START];
        }
        $this->rows = $rows;

        $periods = [];
        foreach (explode("\n", Table::HISTORY) as $line) {
            [$code, $start, $end] = explode("\t", $line);
            $periods['c' . $code][] = [$start, $end];
        }
        $this->periods = $periods;

        $leaves = [];
        foreach (array_keys($rows) as $key) {
            $code = substr($key, 1);
            if (strlen($code) === 8) {
                // A busca lê a descrição do código e as dos itens acima dele, menos a do capítulo.
                $texts = [];
                foreach ($this->ancestors($code) as $up) {
                    if (strlen($up) > 2) {
                        $texts[] = $rows['c' . $up][0];
                    }
                }
                $texts[] = $rows[$key][0];
                $leaves[$code] = self::fold(implode("\n", $texts));
            }
        }
        $this->leaves = $leaves;
    }

    /** A tabela, lida na primeira chamada e guardada. */
    public static function instance(): self
    {
        return self::$instance ??= new self();
    }

    /**
     * A linha de um código: descrição e início da vigência, ou null fora da tabela.
     *
     * @return array{string, string}|null
     */
    public function row(string $code): ?array
    {
        return $this->rows['c' . $code] ?? null;
    }

    /**
     * Os períodos encerrados de um código de oito dígitos.
     *
     * @return list<array{string, string}>
     */
    public function periodsOf(string $code): array
    {
        return $this->periods['c' . $code] ?? [];
    }

    /**
     * True quando $day cai num dos períodos, com as duas pontas incluídas.
     *
     * @param list<array{string, string}> $periods
     */
    public static function inPeriods(array $periods, string $day): bool
    {
        foreach ($periods as [$start, $end]) {
            if ($start <= $day && $day <= $end) {
                return true;
            }
        }

        return false;
    }

    /**
     * Os códigos da tabela acima de um código, do capítulo para baixo.
     *
     * @return list<string>
     */
    public function ancestors(string $code): array
    {
        $found = [];
        foreach (self::LEVELS as $size) {
            $prefix = substr($code, 0, $size);
            if ($size < strlen($code) && isset($this->rows['c' . $prefix])) {
                $found[] = $prefix;
            }
        }

        return $found;
    }

    /**
     * O texto como a busca o compara: letras ASCII em minúsculas, as letras acentuadas do
     * português (e as do Latin-1) sem o acento e sem os acentos combinantes (U+0300 a U+036F);
     * o resto fica como está.
     */
    public static function fold(string $text): string
    {
        // O strtr() troca os bytes UTF-8 de cada chave, então um texto UTF-8 inválido também passa.
        return strtr($text, self::FOLD);
    }
}
