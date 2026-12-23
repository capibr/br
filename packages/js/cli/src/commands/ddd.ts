import { byUf, info, type DddInfo } from '@capibr/ddd';
import { flag, parse, text, uf, UsageError } from '../args.js';
import { help } from '../help.js';
import { inputs, type Io } from '../io.js';
import { json, record } from '../output.js';

/** A code as people read it: its state, the other states it reaches and its cities. */
export function describeDdd(entry: DddInfo): string {
    const others = entry.ufs.filter((state) => state !== entry.uf);
    return record([
        ['DDD', entry.ddd],
        ['UF', entry.uf],
        ['também atende', others.length === 0 ? null : others.join(', ')],
        ['cidades', entry.cities.join(', ')],
    ]);
}

/** Runs `ddd <codigo>` (exit 1 when a code is not in force) or `ddd --uf XX`. */
export async function ddd(args: string[], io: Io): Promise<number> {
    const { positionals, values } = parse(args, ['help', 'json', 'uf']);
    if (flag(values, 'help')) {
        io.stdout(help('ddd'));
        return 0;
    }
    const asJson = flag(values, 'json');
    const state = text(values, 'uf');
    if (state !== undefined) {
        if (positionals.length > 0) {
            throw new UsageError('use capibr ddd <codigo> ou capibr ddd --uf XX, não os dois');
        }
        const codes = byUf(uf(state));
        io.stdout(`${asJson ? json(codes) : codes.join('\n')}\n`);
        return 0;
    }
    const { values: items, fromStdin } = await inputs(positionals, io);
    const results = items.map((input) => ({ input, info: info(input) }));
    const texts = results.map(({ input, info: entry }) =>
        entry === null ? `${input}: DDD inválido` : describeDdd(entry),
    );
    const many = fromStdin || items.length > 1;
    io.stdout(`${asJson ? json(many ? results : results[0]) : texts.join('\n\n')}\n`);
    return results.some((result) => result.info === null) ? 1 : 0;
}
