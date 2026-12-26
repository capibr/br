import { currency, cardinal, ordinal } from '@capibr/number-to-words';
import { flag, parse, UsageError } from '../args.js';
import { help } from '../help.js';
import { inputs, type Io } from '../io.js';
import { json } from '../output.js';

/** Roda `extenso`: números, valores em reais (--reais) e ordinais (--ordinal) por extenso. */
export async function numberToWordsCommand(args: string[], io: Io): Promise<number> {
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
    const asCurrency = flag(values, 'reais');
    const isOrdinal = flag(values, 'ordinal');
    const feminine = flag(values, 'feminino');
    const alternateFourteen = flag(values, 'quatorze');
    if (asCurrency && (isOrdinal || feminine)) {
        throw new UsageError('--reais não combina com --ordinal nem com --feminino');
    }
    if (isOrdinal && alternateFourteen) {
        throw new UsageError('--ordinal não combina com --quatorze');
    }
    const write = asCurrency
        ? (value: string) => currency(value, { alternateFourteen })
        : isOrdinal
          ? (value: string) => ordinal(value, { feminine })
          : (value: string) => cardinal(value, { feminine, alternateFourteen });
    const { values: items, fromStdin } = await inputs(positionals, io);
    const results = items.map((input) => ({ input, text: write(input.trim()) }));
    const many = fromStdin || items.length > 1;
    io.stdout(
        `${flag(values, 'json') ? json(many ? results : results[0]) : results.map((r) => r.text).join('\n')}\n`,
    );
    return 0;
}
