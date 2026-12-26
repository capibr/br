import { addBusinessDays, businessDaysBetween } from '@capibr/business-days';
import { holidays, type Holiday } from '@capibr/holidays';
import { flag, integer, isoDate, parse, text, uf, UsageError, type Values } from '../args.js';
import { help } from '../help.js';
import type { Io } from '../io.js';
import { json } from '../output.js';

const WEEKDAYS = ['dom', 'seg', 'ter', 'qua', 'qui', 'sex', 'sáb'];

const HOLIDAY_TYPES: Readonly<Record<string, string>> = {
    national: 'nacional',
    state: 'estadual',
    optional: 'ponto facultativo',
};

function holidayLine(holiday: Holiday): string {
    const weekday = WEEKDAYS[new Date(`${holiday.date}T00:00:00Z`).getUTCDay()] as string;
    const type = HOLIDAY_TYPES[holiday.type] as string;
    const where = holiday.uf === null ? type : `${type}, ${holiday.uf}`;
    return `${holiday.date} ${weekday}  ${holiday.name} (${where})`;
}

/** Roda `feriados <ano>`: os feriados e pontos facultativos do ano. */
export function holidaysCommand(args: string[], io: Io): number {
    const { positionals, values } = parse(args, ['help', 'json', 'uf']);
    if (flag(values, 'help')) {
        io.stdout(help('feriados'));
        return 0;
    }
    if (positionals.length !== 1) {
        throw new UsageError('use capibr feriados <ano> [--uf XX]');
    }
    const year = integer(positionals[0] as string, 'o ano', 1950, 9999);
    const state = text(values, 'uf');
    const list = holidays(year, { uf: state === undefined ? null : uf(state) });
    io.stdout(`${flag(values, 'json') ? json(list) : list.map(holidayLine).join('\n')}\n`);
    return 0;
}

function businessOptions(values: Values): { uf: string | null; optional: boolean } {
    const state = text(values, 'uf');
    return { uf: state === undefined ? null : uf(state), optional: flag(values, 'facultativos') };
}

/** Roda `dias-uteis somar <data> <n>` e `dias-uteis contar <de> <ate>`. */
export function businessDaysCommand(args: string[], io: Io): number {
    const { positionals, values } = parse(args, ['help', 'json', 'uf', 'facultativos']);
    if (flag(values, 'help')) {
        io.stdout(help('dias-uteis'));
        return 0;
    }
    const [action, first, second, ...extra] = positionals;
    if (second === undefined || extra.length > 0 || (action !== 'somar' && action !== 'contar')) {
        throw new UsageError('use capibr dias-uteis somar <data> <n> ou contar <de> <ate>');
    }
    const options = businessOptions(values);
    const start = isoDate(first as string);
    if (action === 'somar') {
        const amount = integer(second, 'o número de dias', -100_000, 100_000);
        const result = addBusinessDays(start, amount, options);
        io.stdout(`${flag(values, 'json') ? json({ date: start, amount, result }) : result}\n`);
    } else {
        const end = isoDate(second);
        const count = businessDaysBetween(start, end, options);
        io.stdout(`${flag(values, 'json') ? json({ start, end, businessDays: count }) : count}\n`);
    }
    return 0;
}
