import { withSeed } from '@capibr/fake-data';
import { flag, integer, parse, text, UsageError, type OptionName } from '../args.js';
import { findGenerator, MAX_COUNT, type Generated } from '../generators.js';
import { help } from '../help.js';
import type { Io } from '../io.js';
import { json } from '../output.js';

const BASE: readonly OptionName[] = ['help', 'json', 'qtd', 'semente'];
const ALL: readonly OptionName[] = [
    ...BASE,
    'formatado',
    'uf',
    'tipo',
    'bandeira',
    'ddd',
    'modelo',
    'banco',
    'alfanumerico',
    'antiga',
    'cin',
    'sexo',
    'idade-min',
    'idade-max',
    'pix',
    'referencia',
];

/**
 * Roda `gerar`: imprime `--qtd` itens (um por padrão), com semente quando `--semente` é passado.
 */
export function generateCommand(args: string[], io: Io): number {
    const { positionals, values } = parse(args, ALL);
    if (flag(values, 'help')) {
        io.stdout(help('gerar'));
        return 0;
    }
    const [name, ...extra] = positionals;
    if (name === undefined) {
        throw new UsageError('falta o tipo (veja capibr gerar --help)');
    }
    if (extra.length > 0) {
        throw new UsageError(`argumento a mais: ${extra.join(' ')}`);
    }
    const kind = findGenerator(name);
    for (const option of Object.keys(values) as OptionName[]) {
        if (!BASE.includes(option) && !kind.options.includes(option)) {
            throw new UsageError(`a opção --${option} não se aplica a ${kind.name}`);
        }
    }
    const countText = text(values, 'qtd');
    const count = countText === undefined ? 1 : integer(countText, '--qtd', 1, MAX_COUNT);
    const seedText = text(values, 'semente');
    const seed =
        seedText === undefined
            ? undefined
            : integer(seedText, '--semente', -Number.MAX_SAFE_INTEGER, Number.MAX_SAFE_INTEGER);
    const make = kind.prepare(values);
    const draw = () => Array.from({ length: count }, make);
    const items = seed === undefined ? draw() : withSeed(seed, draw);
    if (flag(values, 'json')) {
        io.stdout(`${json(items.map((item) => item.json))}\n`);
    } else {
        const record = (items[0] as Generated).text.includes('\n');
        io.stdout(`${items.map((item) => item.text).join(record ? '\n\n' : '\n')}\n`);
    }
    return 0;
}
