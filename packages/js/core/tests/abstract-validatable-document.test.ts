import { describe, it, expect } from 'vitest';
import {
    AbstractValidatableDocument,
    type ValidatableDocument,
} from '../src/contracts/abstract-validatable-document.js';
import { ReasonCode } from '../src/contracts/reason-code.js';
import { documentMeta, type DocumentMeta } from '../src/contracts/validation-result.js';
import { ValidationException } from '../src/exceptions/validation-exception.js';

/**
 * Documento cujo resultado da regra é fixo em `reason` (`null` = válido).
 * `sanitize()` é a identidade, para que os testes de lista usem valores simples ('x', 'foo').
 */
class FixedDoc extends AbstractValidatableDocument {
    constructor(
        value: string,
        private readonly reason: ReasonCode | null,
    ) {
        super(value);
    }

    protected documentName(): string {
        return 'test';
    }

    protected sanitize(value: string): string {
        return value;
    }

    protected doValidate(): ReasonCode | null {
        return this.reason;
    }
}

/** Mantém o sanitize (só dígitos) e o mask (identidade) padrão da classe base. */
class DigitsDoc extends AbstractValidatableDocument {
    constructor(
        value: string,
        private readonly reason: ReasonCode | null = null,
    ) {
        super(value);
    }

    protected documentName(): string {
        return 'digits';
    }

    protected doValidate(): ReasonCode | null {
        return this.reason;
    }
}

/** Sobrescreve extractMeta e mask, como faz um documento de verdade. */
class MetaDoc extends AbstractValidatableDocument {
    protected documentName(): string {
        return 'meta';
    }

    protected doValidate(): ReasonCode | null {
        return null;
    }

    protected extractMeta(normalized: string): DocumentMeta {
        return documentMeta({ type: `len-${normalized.length}` });
    }

    protected mask(stripped: string): string {
        return `<${stripped}>`;
    }
}

const make = (raw: string, reason: ReasonCode | null): FixedDoc => new FixedDoc(raw, reason);

describe(AbstractValidatableDocument.name, () => {
    it('returns the raw value unchanged', () => {
        expect(make('  X-123  ', null).raw()).toBe('  X-123  ');
    });

    it('validate() calls the domain logic when the lists are empty', () => {
        expect(make('ok', null).validate()).toEqual({
            valid: true,
            reason: null,
            normalized: 'ok',
            meta: null,
        });
        expect(make('nope', ReasonCode.BadCheckDigit).validate()).toEqual({
            valid: false,
            reason: 'bad_check_digit',
            normalized: 'nope',
            meta: null,
        });
    });

    it('validate() surfaces the domain reason on failure', () => {
        expect(make('nope', ReasonCode.WrongLength).validate().reason).toBe('wrong_length');
    });

    it('isValid() is a boolean shortcut for validate().valid', () => {
        expect(make('ok', null).isValid()).toBe(true);
        expect(make('nope', ReasonCode.BadCheckDigit).isValid()).toBe(false);
    });

    it('validate() returns valid with no meta when the raw value is allow-listed', () => {
        expect(make('x', ReasonCode.BadCheckDigit).allowList(['x']).validate()).toEqual({
            valid: true,
            reason: null,
            normalized: 'x',
            meta: null,
        });
    });

    it('validate() returns denied when the raw value is deny-listed', () => {
        expect(make('y', null).denyList(['y']).validate()).toEqual({
            valid: false,
            reason: 'denied',
            normalized: 'y',
            meta: null,
        });
    });

    it('the allow list wins over the deny list when both hold the value', () => {
        expect(
            make('z', ReasonCode.BadCheckDigit).denyList(['z']).allowList(['z']).validate().valid,
        ).toBe(true);
    });

    it('lists that do not hold the value change nothing', () => {
        expect(make('a', null).denyList(['b']).isValid()).toBe(true);
        expect(make('a', ReasonCode.BadCheckDigit).allowList(['b']).isValid()).toBe(false);
    });

    it('matches the lists after sanitizing both sides (format-agnostic)', () => {
        expect(
            new DigitsDoc('529.982.247-25', ReasonCode.BadCheckDigit)
                .allowList(['52998224725'])
                .isValid(),
        ).toBe(true);
        expect(new DigitsDoc('52998224725').denyList(['529.982.247-25']).validate().reason).toBe(
            'denied',
        );
    });

    it('default sanitize() keeps only digits and default mask() is the identity', () => {
        const doc = new DigitsDoc(' 52a9.98-2 ');
        expect(doc.strip()).toBe('529982');
        expect(doc.format()).toBe('529982');
        expect(doc.validate().normalized).toBe('529982');
    });

    it('default extractMeta() returns null for a valid value', () => {
        expect(new DigitsDoc('123').validate().meta).toBeNull();
    });

    it('a subclass extractMeta() and mask() are used', () => {
        const doc = new MetaDoc('1-2-3');
        expect(doc.validate().meta?.type).toBe('len-3');
        expect(doc.format()).toBe('<123>');
        expect(doc.strip()).toBe('123');
    });

    it('validateOrFail() returns void when the value is valid', () => {
        expect(make('ok', null).validateOrFail()).toBeUndefined();
    });

    it('validateOrFail() throws a ValidationException carrying document, reason and normalized', () => {
        try {
            make('bad', ReasonCode.BadCheckDigit).validateOrFail();
            expect.unreachable();
        } catch (e) {
            expect(e).toBeInstanceOf(ValidationException);
            const ve = e as ValidationException;
            expect(ve.document).toBe('test');
            expect(ve.reason).toBe('bad_check_digit');
            expect(ve.normalized).toBe('bad');
            expect(ve.message).toBe('test: bad_check_digit');
        }
    });

    it('validateOrFail() respects the allow and deny lists', () => {
        expect(
            make('white', ReasonCode.BadCheckDigit).allowList(['white']).validateOrFail(),
        ).toBeUndefined();
        expect(() => make('black', null).denyList(['black']).validateOrFail()).toThrow(
            'test: denied',
        );
    });

    it('the lists are chainable and each call replaces the previous one', () => {
        const doc = make('foo', ReasonCode.BadCheckDigit);
        const same = doc.denyList(['a', 'b']).allowList(['foo']);
        expect(same).toBe(doc);
        expect(doc.validate().valid).toBe(true);

        doc.allowList([]);
        expect(doc.validate().valid).toBe(false);
        expect(doc.validate().reason).toBe('bad_check_digit');

        doc.denyList(['foo']);
        expect(doc.validate().reason).toBe('denied');

        doc.denyList([]);
        expect(doc.validate().reason).toBe('bad_check_digit');
    });

    it('can be used through the ValidatableDocument contract', () => {
        const doc: ValidatableDocument = make('ok', null);
        expect(doc.isValid()).toBe(true);
    });
});

describe('non-string input', () => {
    const inputs: Array<[string, unknown]> = [
        ['null', null],
        ['undefined', undefined],
        ['a number', 52998224725],
        ['a boolean', true],
        ['an object', { value: '52998224725' }],
        ['an array', ['52998224725']],
    ];

    for (const [label, input] of inputs) {
        it(`reports ${label} as invalid_format`, () => {
            const doc = new DigitsDoc(input as string);
            expect(doc.validate()).toEqual({
                valid: false,
                reason: 'invalid_format',
                normalized: '',
                meta: null,
            });
            expect(doc.isValid()).toBe(false);
            expect(doc.raw()).toBe('');
            expect(doc.strip()).toBe('');
            expect(doc.format()).toBe('');
        });
    }

    it('validateOrFail() throws a ValidationException, not a TypeError', () => {
        expect(() => new DigitsDoc(null as unknown as string).validateOrFail()).toThrow(
            'digits: invalid_format',
        );
    });

    it('is not rescued by an allow list that holds an empty value', () => {
        const result = new DigitsDoc(123 as unknown as string).allowList(['']).validate();
        expect(result.valid).toBe(false);
        expect(result.reason).toBe('invalid_format');
    });

    it('an empty string is still a string', () => {
        expect(new DigitsDoc('').validate().valid).toBe(true);
        expect(new DigitsDoc('', ReasonCode.WrongLength).validate().reason).toBe('wrong_length');
    });

    it('ignores list entries that are not strings', () => {
        const junk = [null, 52998224725, undefined] as unknown as string[];

        expect(new DigitsDoc('52998224725').denyList(junk).isValid()).toBe(true);
        expect(new DigitsDoc('52998224725').denyList([...junk, '111']).isValid()).toBe(true);
        expect(
            new DigitsDoc('52998224725').denyList([...junk, '529.982.247-25']).validate().reason,
        ).toBe('denied');

        const bad = (): DigitsDoc => new DigitsDoc('11111111111', ReasonCode.KnownInvalid);
        expect(bad().allowList(junk).isValid()).toBe(false);
        expect(
            bad()
                .allowList([...junk, '52998224725'])
                .isValid(),
        ).toBe(false);
        expect(
            bad()
                .allowList([...junk, '111.111.111-11'])
                .isValid(),
        ).toBe(true);
    });
});
