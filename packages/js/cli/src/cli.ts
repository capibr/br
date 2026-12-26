import { createRequire } from 'node:module';
import { UsageError } from './args.js';
import { businessDaysCommand, holidaysCommand } from './commands/calendar.js';
import { ddd } from './commands/ddd.js';
import { documentCommand } from './commands/documents.js';
import { numberToWordsCommand } from './commands/number-to-words.js';
import { generateCommand } from './commands/generate.js';
import { boletoCommand, nfeCommand, pixCommand, phoneCommand } from './commands/inspect.js';
import { help } from './help.js';
import type { Io } from './io.js';

type Command = (args: string[], io: Io) => number | Promise<number>;

const COMMANDS: Readonly<Record<string, Command>> = {
    validar: (args, io) => documentCommand('validar', args, io),
    formatar: (args, io) => documentCommand('formatar', args, io),
    limpar: (args, io) => documentCommand('limpar', args, io),
    gerar: generateCommand,
    boleto: boletoCommand,
    pix: pixCommand,
    nfe: nfeCommand,
    feriados: holidaysCommand,
    'dias-uteis': businessDaysCommand,
    extenso: numberToWordsCommand,
    ddd,
    telefone: phoneCommand,
};

const ALIASES: Readonly<Record<string, string>> = {
    v: 'validar',
    f: 'formatar',
    l: 'limpar',
    g: 'gerar',
    du: 'dias-uteis',
    tel: 'telefone',
};

/** A versão do package.json ao lado do código (src/ em desenvolvimento, dist/ depois do build). */
export function version(): string {
    const pkg = createRequire(import.meta.url)('../package.json') as { version: string };
    return pkg.version;
}

/**
 * Roda a CLI com `argv` (os argumentos depois do nome do programa) e devolve o código de
 * saída: 0 quando tudo é válido, 1 quando algum valor é inválido, 2 em erro de uso.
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
