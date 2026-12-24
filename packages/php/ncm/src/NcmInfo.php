<?php

declare(strict_types=1);

namespace Capibr\Ncm;

/**
 * Um item da tabela vigente, com a data de início da vigência e os itens acima dele.
 *
 * Espelha o formato `NcmInfo` do TypeScript, para paridade.
 *
 * @api
 */
final readonly class NcmInfo
{
    /**
     * @param string $code O código só em dígitos, por exemplo '01012100'.
     * @param string $formatted O código com os pontos da tabela oficial, por exemplo '0101.21.00'.
     * @param string $description A descrição do item, sem os travessões do recuo.
     * @param string $startDate O início da vigência do item na tabela atual, Y-m-d.
     * @param list<NcmItem> $hierarchy Os itens acima deste na tabela, do capítulo (2 dígitos) ao
     *                                 item imediatamente acima: posição (4), subposições (5 e 6) e
     *                                 item (7), quando existem. Um capítulo dá [].
     */
    public function __construct(
        public string $code,
        public string $formatted,
        public string $description,
        public string $startDate,
        public array $hierarchy,
    ) {
    }

    /**
     * As chaves do TypeScript, com os itens acima também como arrays.
     *
     * @return array{
     *     code: string,
     *     formatted: string,
     *     description: string,
     *     startDate: string,
     *     hierarchy: list<array{code: string, formatted: string, description: string}>,
     * }
     */
    public function toArray(): array
    {
        return [
            'code' => $this->code,
            'formatted' => $this->formatted,
            'description' => $this->description,
            'startDate' => $this->startDate,
            'hierarchy' => array_map(static fn (NcmItem $item): array => $item->toArray(), $this->hierarchy),
        ];
    }
}
