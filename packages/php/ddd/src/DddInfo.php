<?php

declare(strict_types=1);

namespace Capibr\Ddd;

/**
 * Um Código Nacional (DDD) do plano de numeração da Anatel.
 *
 * Espelha o formato `DddInfo` do TypeScript, para paridade.
 *
 * @api
 */
final readonly class DddInfo
{
    /**
     * @param string $ddd O código de dois dígitos, por exemplo '11'.
     * @param string $uf O estado (UF) a que o código pertence, por exemplo 'SP'.
     * @param list<string> $ufs Todo estado com algum município sob o código na tabela da Anatel.
     *                          Em geral só $uf; o '61' também cobre municípios de Goiás em volta
     *                          de Brasília.
     * @param list<string> $cities Municípios sob o código, como lidos nas tabelas da Anatel: a
     *                             capital do estado primeiro, quando o código a cobre, depois
     *                             outras sedes grandes ou regionais. Não é uma lista completa.
     */
    public function __construct(
        public string $ddd,
        public string $uf,
        public array $ufs,
        public array $cities,
    ) {
    }
}
