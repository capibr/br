import { parseArgs } from 'node:util';
import { normalizeUf } from '@capibr/core';

/** Um erro no jeito de chamar o comando: vai para a saída de erro com código de saída 2. */
export class UsageError extends Error {
    override readonly name = 'UsageError';
}

/** Todas as opções que os comandos conhecem; cada comando aceita só as que lista. */
export const OPTIONS = {
    help: { type: 'boolean', short: 'h' },
    json: { type: 'boolean', short: 'j' },
    uf: { type: 'string' },
    cin: { type: 'boolean' },
    banco: { type: 'string' },
    e164: { type: 'boolean' },
    qtd: { type: 'string', short: 'n' },
    formatado: { type: 'boolean', short: 'f' },
    semente: { type: 'string', short: 's' },
    referencia: { type: 'string' },
    tipo: { type: 'string' },
    bandeira: { type: 'string' },
    ddd: { type: 'string' },
    modelo: { type: 'string' },
    alfanumerico: { type: 'boolean' },
    antiga: { type: 'boolean' },
    sexo: { type: 'string' },
    'idade-min': { type: 'string' },
    'idade-max': { type: 'string' },
    pix: { type: 'string' },
    facultativos: { type: 'boolean' },
    reais: { type: 'boolean' },
    ordinal: { type: 'boolean' },
    feminino: { type: 'boolean' },
    quatorze: { type: 'boolean' },
} as const;

export type OptionName = keyof typeof OPTIONS;

/** As opções que um comando recebeu: `true` para uma flag, o texto para uma opção com valor. */
export type Values = Partial<Record<OptionName, string | boolean>>;

export interface Parsed {
    readonly positionals: string[];
    readonly values: Values;
}

/**
 * Marca um argumento que parece número negativo (`-5`), para que o parseArgs o leia como valor
 * e não como opção curta. A marca é um caractere que nenhum argumento de shell consegue conter.
 */
const MARK = '\u0000';

function unmark(value: string): string {
    return value.startsWith(MARK) ? value.slice(1) : value;
}

/** Transforma um erro do parseArgs numa mensagem em português. */
function usageMessage(error: Error & { code?: string }): string {
    const option = (/'([^']+)'/.exec(error.message) as RegExpExecArray)[1] as string;
    const name = option.replace(' <value>', '');
    if (error.code === 'ERR_PARSE_ARGS_UNKNOWN_OPTION') {
        return `opção desconhecida: ${name}`;
    }
    return error.message.includes('does not take')
        ? `a opção ${name} não leva valor`
        : `a opção ${name} precisa de um valor`;
}

/** Lê `args` com as opções de `names`; qualquer outra coisa é erro de uso. */
export function parse(args: readonly string[], names: readonly OptionName[]): Parsed {
    const options = Object.fromEntries(names.map((name) => [name, OPTIONS[name]]));
    let result;
    try {
        result = parseArgs({
            args: args.map((arg) => (/^-\d/.test(arg) ? MARK + arg : arg)),
            options,
            strict: true,
            allowPositionals: true,
        });
    } catch (error) {
        throw new UsageError(usageMessage(error as Error));
    }
    const values: Values = {};
    for (const [key, value] of Object.entries(result.values)) {
        values[key as OptionName] = typeof value === 'string' ? unmark(value) : (value as boolean);
    }
    return { positionals: result.positionals.map(unmark), values };
}

/** O texto de uma opção de string, ou `undefined` quando ela não foi passada. */
export function text(values: Values, name: OptionName): string | undefined {
    return values[name] as string | undefined;
}

/** `true` quando uma flag foi passada. */
export function flag(values: Values, name: OptionName): boolean {
    return values[name] === true;
}

/**
 * A sigla de um estado, lida pela mesma regra das bibliotecas (`normalizeUf()` do
 * `@capibr/core`): uma das 27 UFs em qualquer caixa (só as letras ASCII), com os caracteres do
 * trim() do PHP permitidos nas pontas.
 */
export function uf(value: string): string {
    const code = normalizeUf(value);
    if (code === null) {
        throw new UsageError(`UF desconhecida: ${value}`);
    }
    return code;
}

/** Um número inteiro escrito em decimal, de `min` a `max`. */
export function integer(value: string, option: string, min: number, max: number): number {
    const number = Number(value);
    if (!/^-?\d+$/.test(value) || number < min || number > max) {
        throw new UsageError(
            `${option} precisa ser um número inteiro de ${min} a ${max}: ${value}`,
        );
    }
    return number;
}

/** Um dos valores de `choices`. */
export function choice<T extends string>(value: string, option: string, choices: readonly T[]): T {
    if (!(choices as readonly string[]).includes(value)) {
        throw new UsageError(`valor inválido para ${option}: ${value} (use ${choices.join(', ')})`);
    }
    return value as T;
}

/** Uma data de calendário como `aaaa-mm-dd`, também aceita como `dd/mm/aaaa`. */
export function isoDate(value: string): string {
    const br = /^(\d{2})\/(\d{2})\/(\d{4})$/.exec(value);
    const iso = br === null ? value : `${br[3]}-${br[2]}-${br[1]}`;
    if (!/^\d{4}-\d{2}-\d{2}$/.test(iso)) {
        throw new UsageError(`data inválida: ${value} (use aaaa-mm-dd ou dd/mm/aaaa)`);
    }
    return iso;
}
