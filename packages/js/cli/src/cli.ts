import { createRequire } from 'node:module';
import { UsageError } from './args.js';
import { diasUteis, feriados } from './commands/calendar.js';
import { ddd } from './commands/ddd.js';
import { documentCommand } from './commands/documents.js';
import { extenso } from './commands/extenso.js';
import { gerar } from './commands/gerar.js';
import { boletoCommand, nfeCommand, pixCommand, telefoneCommand } from './commands/inspect.js';
import { help } from './help.js';
import type { Io } from './io.js';

type Command = (args: string[], io: Io) => number | Promise<number>;

const COMMANDS: Readonly<Record<string, Command>> = {
    validar: (args, io) => documentCommand('validar', args, io),
    formatar: (args, io) => documentCommand('formatar', args, io),
    limpar: (args, io) => documentCommand('limpar', args, io),
    gerar,
    boleto: boletoCommand,
    pix: pixCommand,
    nfe: nfeCommand,
    feriados,
    'dias-uteis': diasUteis,
    extenso,
    ddd,
    telefone: telefoneCommand,
};

const ALIASES: Readonly<Record<string, string>> = {
    v: 'validar',
    f: 'formatar',
    l: 'limpar',
    g: 'gerar',
    du: 'dias-uteis',
    tel: 'telefone',
};

/** The version in the package.json next to the code (src/ in development, dist/ when built). */
export function version(): string {
    const pkg = createRequire(import.meta.url)('../package.json') as { version: string };
    return pkg.version;
}

/**
 * Runs the CLI with `argv` (the arguments after the program name) and returns the exit code:
 * 0 when everything is valid, 1 when a value is invalid, 2 on a usage error.
 */
export async function run(argv: readonly string[], io: Io): Promise<number> {
    const [first, ...rest] = argv;
    if (first === undefined) {
        io.stderr(help('capibr'));
        return 2;
    }
    if (first === '-h' || first === '--help') {
        io.stdout(help('capibr'));
        return 0;
    }
    if (first === '-v' || first === '--version') {
        io.stdout(`${version()}\n`);
        return 0;
    }
    const name = ALIASES[first] ?? first;
    const command = Object.hasOwn(COMMANDS, name) ? COMMANDS[name] : undefined;
    if (command === undefined) {
        io.stderr(
            `capibr: comando desconhecido: ${first}\nUse capibr --help para ver os comandos.\n`,
        );
        return 2;
    }
    try {
        return await command(rest, io);
    } catch (error) {
        const message = (error as Error).message;
        io.stderr(
            error instanceof UsageError
                ? `capibr ${name}: ${message}\n`
                : `capibr ${name}: entrada inválida (${message})\n`,
        );
        return 2;
    }
}
