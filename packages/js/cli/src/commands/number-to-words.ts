import { moeda, numero, ordinal } from '@capibr/number-to-words';
import { flag, parse, UsageError } from '../args.js';
import { help } from '../help.js';
import { inputs, type Io } from '../io.js';
import { json } from '../output.js';

/** Roda `extenso`: números, valores em reais (--reais) e ordinais (--ordinal) por extenso. */
export async function extenso(args: string[], io: Io): Promise<number> {
    const { positionals, values } = parse(args, [
        'help',
        'json',
        'reais',
        'ordinal',
        'feminino',
        'quatorze',
    ]);
    if (flag(values, 'help')) {
        io.stdout(help('extenso'));
        return 0;
    }
    const reais = flag(values, 'reais');
    const isOrdinal = flag(values, 'ordinal');
    const feminino = flag(values, 'feminino');
    const quatorze = flag(values, 'quatorze');
    if (reais && (isOrdinal || feminino)) {
        throw new UsageError('--reais não combina com --ordinal nem com --feminino');
    }
    if (isOrdinal && quatorze) {
        throw new UsageError('--ordinal não combina com --quatorze');
    }
    const write = reais
        ? (value: string) => moeda(value, { quatorze })
        : isOrdinal
          ? (value: string) => ordinal(value, { feminino })
          : (value: string) => numero(value, { feminino, quatorze });
    const { values: items, fromStdin } = await inputs(positionals, io);
    const results = items.map((input) => ({ input, text: write(input.trim()) }));
    const many = fromStdin || items.length > 1;
    io.stdout(
        `${flag(values, 'json') ? json(many ? results : results[0]) : results.map((r) => r.text).join('\n')}\n`,
    );
    return 0;
}
