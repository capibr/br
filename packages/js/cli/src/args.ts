import { parseArgs } from 'node:util';
import { UFS } from '@capibr/feriados';

/** A mistake in how the command was called: reported on stderr with exit code 2. */
export class UsageError extends Error {
    override readonly name = 'UsageError';
}

/** Every option the commands know; each command accepts only the ones it lists. */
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

/** The options a command got: `true` for a flag, the text for an option with a value. */
export type Values = Partial<Record<OptionName, string | boolean>>;

export interface Parsed {
    readonly positionals: string[];
    readonly values: Values;
}

/**
 * Marks an argument that looks like a negative number (`-5`), so that parseArgs reads it as a
 * value and not as a short option. The mark is a character no shell argument can hold.
 */
const MARK = '\u0000';

function unmark(value: string): string {
    return value.startsWith(MARK) ? value.slice(1) : value;
}

/** Turns an error of parseArgs into a message in Portuguese. */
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

/** Reads `args` with the options in `names`; anything else is a usage error. */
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

/** The text of a string option, or `undefined` when it was not given. */
export function text(values: Values, name: OptionName): string | undefined {
    return values[name] as string | undefined;
}

/** True when a flag was given. */
export function flag(values: Values, name: OptionName): boolean {
    return values[name] === true;
}

/** A state abbreviation, checked against the 27 UFs (any case, spaces around allowed). */
export function uf(value: string): string {
    const code = value.trim().toUpperCase();
    if (!(UFS as readonly string[]).includes(code)) {
        throw new UsageError(`UF desconhecida: ${value}`);
    }
    return code;
}

/** A whole number written in decimal, from `min` to `max`. */
export function integer(value: string, option: string, min: number, max: number): number {
    const number = Number(value);
    if (!/^-?\d+$/.test(value) || number < min || number > max) {
        throw new UsageError(
            `${option} precisa ser um número inteiro de ${min} a ${max}: ${value}`,
        );
    }
    return number;
}

/** One of the values in `choices`. */
export function choice<T extends string>(value: string, option: string, choices: readonly T[]): T {
    if (!(choices as readonly string[]).includes(value)) {
        throw new UsageError(`valor inválido para ${option}: ${value} (use ${choices.join(', ')})`);
    }
    return value as T;
}

/** A calendar date as `aaaa-mm-dd`, also accepted as `dd/mm/aaaa`. */
export function isoDate(value: string): string {
    const br = /^(\d{2})\/(\d{2})\/(\d{4})$/.exec(value);
    const iso = br === null ? value : `${br[3]}-${br[2]}-${br[1]}`;
    if (!/^\d{4}-\d{2}-\d{2}$/.test(iso)) {
        throw new UsageError(`data inválida: ${value} (use aaaa-mm-dd ou dd/mm/aaaa)`);
    }
    return iso;
}
