import { flag, parse, UsageError, type OptionName } from '../args.js';
import { findDocument, type DocumentKind } from '../documents.js';
import { inputs, type Io } from '../io.js';
import { json, metaText, reasonText } from '../output.js';
import { help } from '../help.js';

type Action = 'validar' | 'formatar' | 'limpar';

const BASE: readonly OptionName[] = ['help', 'json'];
const ALL: readonly OptionName[] = [...BASE, 'uf', 'cin', 'banco', 'e164'];

/** Os valores do comando: os argumentos depois do tipo, ou as linhas da entrada. */
async function values(kind: DocumentKind, args: string[], io: Io) {
    if (kind.words === 2 && args.length === 2) {
        return { values: [args.join(' ')], fromStdin: false };
    }
    if (kind.words === 2 && args.length !== 0 && args[0] !== '-') {
        throw new UsageError('conta-bancaria leva a agência e a conta: <agencia> <conta>');
    }
    return inputs(args, io);
}

/**
 * Roda `validar`, `formatar` ou `limpar`: saída 0, ou 1 quando o `validar` acha um valor inválido.
 */
export async function documentCommand(action: Action, args: string[], io: Io): Promise<number> {
    const { positionals, values: options } = parse(args, ALL);
    if (flag(options, 'help')) {
        io.stdout(help(action));
        return 0;
    }
    const [name, ...rest] = positionals;
    if (name === undefined) {
        throw new UsageError(`falta o tipo (veja capibr ${action} --help)`);
    }
    const kind = findDocument(name, action);
    for (const option of Object.keys(options) as OptionName[]) {
        if (!BASE.includes(option) && !kind.options.includes(option)) {
            throw new UsageError(`a opção --${option} não se aplica a ${kind.name}`);
        }
    }
    const { values: items, fromStdin } = await values(kind, rest, io);
    const many = fromStdin || items.length > 1;
    const asJson = flag(options, 'json');
    let invalid = false;
    const results: unknown[] = [];
    const lines: string[] = [];
    for (const input of items) {
        if (action === 'validar') {
            const check = kind.validate(input, options);
            invalid ||= !check.valid;
            results.push({ input, ...check });
            lines.push(`${input}: ${describe(check)}`);
        } else {
            const output =
                action === 'formatar' ? kind.format(input, options) : kind.strip(input, options);
            results.push({ input, output });
            lines.push(output);
        }
    }
    io.stdout(`${asJson ? json(many ? results : results[0]) : lines.join('\n')}\n`);
    return invalid ? 1 : 0;
}

function describe(check: ReturnType<DocumentKind['validate']>): string {
    if (check.valid) {
        const meta = metaText(check.meta ?? null);
        return meta === '' ? 'válido' : `válido (${meta})`;
    }
    const reason = reasonText(check.reason as string);
    const field = check.field ?? null;
    return `inválido (${field === null ? reason : `${FIELDS[field] as string}: ${reason}`})`;
}

const FIELDS: Readonly<Record<string, string>> = {
    bank: 'banco',
    branch: 'agência',
    account: 'conta',
};
