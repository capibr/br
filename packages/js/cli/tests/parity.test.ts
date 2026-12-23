import { describe, expect, it } from 'vitest';
import { run } from '../src/cli.js';
import { fakeIo, readSpec } from './helpers.js';

/** Os arquivos de spec/ cujos casos são um valor cada, pelo nome do tipo na CLI. */
const DOCUMENTS = [
    'cpf',
    'cnpj',
    'pix',
    'ie',
    'cnh',
    'renavam',
    'placa',
    'pis',
    'cns',
    'titulo-eleitor',
    'certidao',
    'cartao',
    'cep',
    'boleto',
    'pix-copia-e-cola',
    'chave-nfe',
    'telefone',
    'rg',
];

/** O arquivo de spec de um tipo da CLI cujo nome não é o do pacote. */
const SPEC_FILES: Readonly<Record<string, string>> = {
    placa: 'license-plate',
    cartao: 'payment-card',
    telefone: 'phone',
};

/** O campo do spec (branch, account) como a API de @capibr/bank-account ainda o chama. */
const ACCOUNT_FIELDS: Readonly<Record<string, string>> = { branch: 'agencia', account: 'conta' };

interface Case {
    readonly input: unknown;
    readonly valid: boolean;
    readonly reason?: string;
    readonly normalized?: string;
    readonly formatted?: string;
    readonly e164?: string;
    readonly state?: unknown;
    readonly uf?: unknown;
    readonly cin?: boolean;
}

/** Roda a CLI com `--json`, o valor depois de `--` para nunca ser lido como opção. */
async function json(args: string[], value: string): Promise<Record<string, unknown>> {
    const io = fakeIo();
    await run([...args, '--json', '--', value], io);
    return JSON.parse(io.out.join('')) as Record<string, unknown>;
}

/** As opções que um caso pede: o estado de uma IE, a UF e a flag CIN de um RG. */
function options(c: Case): string[] {
    return [
        ...(c.state === undefined ? [] : ['--uf', String(c.state)]),
        ...(typeof c.uf === 'string' ? ['--uf', c.uf] : []),
        ...(c.cin === true ? ['--cin'] : []),
    ];
}

describe('Parity: the CLI answers as the packages do in spec/', () => {
    for (const name of DOCUMENTS) {
        const { cases } = readSpec<{ cases: Case[] }>(`${SPEC_FILES[name] ?? name}.json`);
        // Só o que um shell consegue passar: uma string que não é `-` (que lê a entrada).
        const usable = cases.filter((c) => typeof c.input === 'string' && c.input !== '-');

        it(`${name}: ${usable.length} cases`, async () => {
            expect(usable.length).toBeGreaterThan(0);
            for (const c of usable) {
                const input = c.input as string;
                const label = `${name} ${JSON.stringify(input)}`;
                if (name === 'ie' && c.reason === 'unknown_uf') {
                    // O @capibr/ie lança exceção num estado que não conhece; a CLI chama isso de
                    // erro de uso,
                    // como faz para qualquer outro --uf.
                    const io = fakeIo();
                    expect(
                        await run(['validar', 'ie', ...options(c), '--', input], io),
                        label,
                    ).toBe(2);
                    expect(io.err.join(''), label).toBe(
                        `capibr validar: UF desconhecida: ${String(c.state)}\n`,
                    );
                    continue;
                }
                const result = await json(['validar', name, ...options(c)], input);
                expect(result.valid, label).toBe(c.valid);
                expect(result.reason, label).toBe(c.reason ?? null);
                if (c.normalized !== undefined) {
                    expect(result.normalized, label).toBe(c.normalized);
                    expect((await json(['limpar', name, ...options(c)], input)).output, label).toBe(
                        c.normalized,
                    );
                }
                if (c.formatted !== undefined) {
                    expect(
                        (await json(['formatar', name, ...options(c)], input)).output,
                        label,
                    ).toBe(c.formatted);
                }
                if (c.e164 !== undefined) {
                    expect((await json(['formatar', name, '--e164'], input)).output, label).toBe(
                        c.e164,
                    );
                }
            }
        });
    }

    it('conta-bancaria: the cases a shell can pass', async () => {
        interface Account {
            readonly bank: unknown;
            readonly branch: unknown;
            readonly account: unknown;
            readonly valid: boolean;
            readonly reason?: string;
            readonly field?: string;
            readonly formatted?: { branch: string; account: string };
        }
        const { cases } = readSpec<{ cases: Account[] }>('bank-account.json');
        const word = (value: unknown) =>
            typeof value === 'string' && /^\S+$/.test(value) && value !== '-';
        const usable = cases.filter(
            (c) =>
                (typeof c.bank === 'string' || typeof c.bank === 'number') &&
                word(c.branch) &&
                word(c.account),
        );
        expect(usable.length).toBeGreaterThan(0);
        for (const c of usable) {
            const args = ['--banco', String(c.bank), '--', c.branch as string, c.account as string];
            const label = JSON.stringify(c);
            const io = fakeIo();
            await run(['validar', 'conta-bancaria', '--json', ...args], io);
            const result = JSON.parse(io.out.join('')) as Record<string, unknown>;
            expect(result.valid, label).toBe(c.valid);
            expect(result.reason, label).toBe(c.reason ?? null);
            expect(result.field, label).toBe(
                c.field === undefined ? null : (ACCOUNT_FIELDS[c.field] ?? c.field),
            );
            if (c.formatted !== undefined) {
                const out = fakeIo();
                await run(['formatar', 'conta-bancaria', ...args], out);
                expect(out.out.join(''), label).toBe(
                    `${c.formatted.branch} ${c.formatted.account}\n`,
                );
            }
        }
    });
});
