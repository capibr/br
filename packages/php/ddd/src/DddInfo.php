<?php

declare(strict_types=1);

namespace Capibr\Ddd;

/**
 * One Código Nacional (DDD) of Anatel's numbering plan.
 *
 * Mirrors the TypeScript `DddInfo` shape for parity.
 *
 * @api
 */
final readonly class DddInfo
{
    /**
     * @param string $ddd The two-digit code, e.g. '11'.
     * @param string $uf The state (UF) the code belongs to, e.g. 'SP'.
     * @param list<string> $ufs Every state with a municipality under the code in Anatel's
     *                          table. Usually just $uf; '61' also covers municipalities of
     *                          Goiás around Brasília.
     * @param list<string> $cities Municipalities under the code, as read in Anatel's tables:
     *                             the state capital first when the code covers it, then other
     *                             large or regional seats. Not a full list.
     */
    public function __construct(
        public string $ddd,
        public string $uf,
        public array $ufs,
        public array $cities,
    ) {
    }
}
