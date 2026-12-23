import type { DocumentMeta } from '@capibr/core';

/** The reason codes of the packages, explained in Portuguese. */
const REASONS: Readonly<Record<string, string>> = {
    invalid_format: 'formato inválido',
    wrong_length: 'tamanho errado',
    bad_check_digit: 'dígito verificador não confere',
    unknown_uf: 'UF desconhecida',
    known_invalid: 'sequência que nunca é emitida',
    denied: 'valor bloqueado',
    unsupported_bank: 'banco não suportado',
};

/** Why a value is not valid, in Portuguese. */
export function reasonText(reason: string): string {
    return REASONS[reason] as string;
}

/** What the metadata of a valid document says, as `UF SP, tipo definitive`, or ''. */
export function metaText(meta: DocumentMeta | null): string {
    if (meta === null) {
        return '';
    }
    const parts: string[] = [];
    if (meta.uf !== null) parts.push(`UF ${meta.uf}`);
    if (meta.type !== null) parts.push(`tipo ${meta.type}`);
    if (meta.brand !== null) parts.push(`bandeira ${meta.brand}`);
    if (meta.keyType !== null) parts.push(`chave ${meta.keyType}`);
    if (meta.isMatriz !== null) parts.push(meta.isMatriz ? 'matriz' : 'filial');
    if (meta.isAlphanumeric !== null) parts.push(meta.isAlphanumeric ? 'alfanumérico' : 'numérico');
    if (meta.pattern !== null) parts.push(`padrão ${meta.pattern}`);
    return parts.join(', ');
}

/** An amount in cents as Brazilian money: `R$ 1.818,28`. */
export function money(cents: number): string {
    const reais = String(Math.trunc(cents / 100)).replace(/\B(?=(\d{3})+$)/g, '.');
    return `R$ ${reais},${String(cents % 100).padStart(2, '0')}`;
}

/** Label and value pairs as aligned lines; pairs whose value is null are left out. */
export function record(pairs: readonly (readonly [string, string | number | null])[]): string {
    const shown = pairs.filter(([, value]) => value !== null);
    const width = Math.max(...shown.map(([label]) => label.length));
    return shown.map(([label, value]) => `${`${label}:`.padEnd(width + 1)} ${value}`).join('\n');
}

/** JSON as the commands print it: indented with two spaces. */
export function json(value: unknown): string {
    return JSON.stringify(value, null, 2);
}
