import {
    CLASSES,
    HUNDREDS,
    ORDINAL_HUNDREDS,
    ORDINAL_TENS,
    ORDINAL_UNITS,
    TENS,
    UNITS,
} from './words.js';

/** Opções de `numero()`. */
export interface NumeroOptions {
    /** Formas femininas (uma, duas, duzentas) até os milhares; os milhões ficam no masculino. */
    readonly feminino?: boolean;
    /** Escreve 14 como "quatorze" em vez de "catorze" (as duas formas estão certas). */
    readonly quatorze?: boolean;
}

/** Opções de `moeda()`. */
export interface MoedaOptions {
    /** Escreve 14 como "quatorze" em vez de "catorze" (as duas formas estão certas). */
    readonly quatorze?: boolean;
}

/** Opções de `ordinal()`. */
export interface OrdinalOptions {
    /** Formas femininas: primeira, vigésima primeira. */
    readonly feminino?: boolean;
}

/** Um número inteiro como sinal e algarismos decimais, sem zeros à esquerda. */
interface Whole {
    readonly negative: boolean;
    readonly digits: string;
}

/** Até 999 quatrilhões (18 dígitos). */
const MAX_DIGITS = 18;

/** Até 1.999 (milésimo nonagésimo nono): acima disso as fontes consultadas não dão regra. */
const MAX_ORDINAL = 1999;

/**
 * Um número inteiro por extenso em português do Brasil, de zero a 999 quatrilhões
 * (10^18 - 1), os negativos com "menos". Aceita um `number` inteiro seguro, um `bigint` ou uma
 * string de dígitos ASCII com um sinal de menos opcional na frente.
 */
export function numero(value: number | bigint | string, options: NumeroOptions = {}): string {
    const whole = readWhole(value);
    if (whole.digits.length > MAX_DIGITS) {
        throw new RangeError('Up to 999 quatrilhões (18 digits).');
    }
    const words = cardinal(whole.digits, options.feminino === true, options.quatorze === true);
    return whole.negative ? `menos ${words}` : words;
}

/**
 * Um valor em reais por extenso. Um `number` ou `bigint` é um valor inteiro em centavos
 * (`moeda(150)` é "um real e cinquenta centavos"); uma string é um valor em reais com até duas
 * casas decimais depois de ponto ou vírgula (`moeda('1.50')`, `moeda('1,5')`).
 */
export function moeda(value: number | bigint | string, options: MoedaOptions = {}): string {
    const { negative, reais, centavos } = readMoney(value);
    const quatorze = options.quatorze === true;
    const parts: string[] = [];
    if (reais !== '0') {
        // Um milhão, bilhão... redondo é substantivo: "um milhão de reais". reais não tem zeros à
        // esquerda, então terminar em seis zeros quer dizer um número inteiro de milhões.
        const unit = reais === '1' ? 'real' : reais.endsWith('000000') ? 'de reais' : 'reais';
        parts.push(`${cardinal(reais, false, quatorze)} ${unit}`);
    }
    if (centavos !== '0') {
        parts.push(
            `${cardinal(centavos, false, quatorze)} ${centavos === '1' ? 'centavo' : 'centavos'}`,
        );
    }
    const words = parts.length === 0 ? 'zero reais' : parts.join(' e ');
    return negative ? `menos ${words}` : words;
}

/** Um número ordinal por extenso, de 1 (primeiro) a 1.999 (milésimo nonagésimo nono). */
export function ordinal(value: number | bigint | string, options: OrdinalOptions = {}): string {
    const whole = readWhole(value);
    const n = Number(whole.digits);
    if (whole.negative || n < 1 || n > MAX_ORDINAL) {
        throw new RangeError(`An ordinal goes from 1 to ${MAX_ORDINAL}.`);
    }
    const words = [
        n >= 1000 ? 'milésimo' : '',
        ORDINAL_HUNDREDS[Math.floor(n / 100) % 10] as string,
        ORDINAL_TENS[Math.floor(n / 10) % 10] as string,
        ORDINAL_UNITS[n % 10] as string,
    ].filter((word) => word !== '');
    // Toda palavra ordinal termina em "o"; a feminina termina em "a".
    const gendered =
        options.feminino === true ? words.map((word) => `${word.slice(0, -1)}a`) : words;
    return gendered.join(' ');
}

function cardinal(digits: string, feminino: boolean, quatorze: boolean): string {
    if (digits === '0') {
        return 'zero';
    }
    // Seis classes de três dígitos, dos quatrilhões até as unidades.
    const classes = digits.padStart(MAX_DIGITS, '0').match(/\d{3}/g) as string[];
    let words = '';
    classes.forEach((text, i) => {
        const group = Number(text);
        if (group === 0) {
            return;
        }
        // 0 para as unidades, 1 para os milhares, 2 para os milhões...
        const scale = classes.length - 1 - i;
        let part: string;
        if (scale === 0) {
            part = upToThousand(group, feminino, quatorze);
        } else if (scale === 1) {
            part = group === 1 ? 'mil' : `${upToThousand(group, feminino, quatorze)} mil`;
        } else {
            const [singular, plural] = CLASSES[scale - 2] as readonly [string, string];
            part = `${upToThousand(group, false, quatorze)} ${group === 1 ? singular : plural}`;
        }
        // "e" antes de uma classe menor que cem ou de uma centena redonda (o algarismo das centenas
        // ou os dois últimos algarismos são zero): "mil e cem", "mil e cinquenta", "um milhão e
        // duzentos mil"; nos outros casos, nada: "mil duzentos e um".
        const joint = text[0] === '0' || text.slice(1) === '00' ? ' e ' : ' ';
        words = words === '' ? part : words + joint + part;
    });
    return words;
}

/** De 1 a 999. */
function upToThousand(n: number, feminino: boolean, quatorze: boolean): string {
    if (n === 100) {
        return 'cem';
    }
    const hundreds = Math.floor(n / 100);
    const rest = n % 100;
    const words: string[] = [];
    if (hundreds > 0) {
        const word = HUNDREDS[hundreds] as string;
        // duzentos -> duzentas; cento não muda.
        words.push(feminino && hundreds > 1 ? `${word.slice(0, -2)}as` : word);
    }
    if (rest > 0) {
        words.push(belowHundred(rest, feminino, quatorze));
    }
    return words.join(' e ');
}

/** De 1 a 99. */
function belowHundred(n: number, feminino: boolean, quatorze: boolean): string {
    if (n < 20) {
        return unit(n, feminino, quatorze);
    }
    const tens = TENS[Math.floor(n / 10)] as string;
    const units = n % 10;
    return units === 0 ? tens : `${tens} e ${unit(units, feminino, quatorze)}`;
}

function unit(n: number, feminino: boolean, quatorze: boolean): string {
    if (feminino && (n === 1 || n === 2)) {
        return n === 1 ? 'uma' : 'duas';
    }
    if (quatorze && n === 14) {
        return 'quatorze';
    }
    return UNITS[n] as string;
}

function readWhole(value: unknown): Whole {
    let text: string;
    if (typeof value === 'number') {
        if (!Number.isSafeInteger(value)) {
            throw new RangeError(`Expected a safe integer, got ${value}.`);
        }
        text = String(value);
    } else if (typeof value === 'bigint') {
        text = value.toString();
    } else if (typeof value === 'string') {
        text = value;
    } else {
        throw new TypeError('Expected a number, a bigint or a string of digits.');
    }
    const match = /^(-?)(\d+)$/.exec(text);
    if (match === null) {
        throw new RangeError(`Expected an integer, got ${JSON.stringify(text)}.`);
    }
    return whole(match[1] === '-', match[2] as string);
}

function readMoney(value: unknown): Whole & { reais: string; centavos: string } {
    if (typeof value === 'string') {
        const match = /^(-?)(\d+)(?:[.,](\d{1,2}))?$/.exec(value);
        if (match === null) {
            throw new RangeError(
                `Expected an amount like 1234.56 or 1234,56, got ${JSON.stringify(value)}.`,
            );
        }
        const { negative, digits } = whole(
            match[1] === '-',
            `${match[2]}${(match[3] ?? '').padEnd(2, '0')}`,
        );
        return { negative, digits, ...split(digits) };
    }
    const { negative, digits } = readWhole(value);
    return { negative, digits, ...split(digits) };
}

function split(digits: string): { reais: string; centavos: string } {
    const padded = digits.padStart(3, '0');
    // digits não tem zeros à esquerda, então reais também não tem.
    const reais = padded.slice(0, -2);
    if (reais.length > MAX_DIGITS) {
        throw new RangeError('Up to 999 quatrilhões de reais (18 digits).');
    }
    return { reais, centavos: String(Number(padded.slice(-2))) };
}

function whole(negative: boolean, raw: string): Whole {
    const digits = raw.replace(/^0+(?=\d)/, '');
    return { negative: negative && digits !== '0', digits };
}
