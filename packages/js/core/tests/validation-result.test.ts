import { describe, it, expect } from 'vitest';
import { documentMeta } from '../src/contracts/validation-result.js';

describe(documentMeta.name, () => {
    it('fills every field with null when nothing is given', () => {
        expect(documentMeta({})).toEqual({
            uf: null,
            type: null,
            brand: null,
            keyType: null,
            isHeadOffice: null,
            isAlphanumeric: null,
            pattern: null,
        });
    });

    it('keeps every field that is given', () => {
        expect(
            documentMeta({
                uf: 'SP',
                type: 'definitive',
                brand: 'visa',
                keyType: 'email',
                isHeadOffice: true,
                isAlphanumeric: false,
                pattern: 'mercosul',
            }),
        ).toEqual({
            uf: 'SP',
            type: 'definitive',
            brand: 'visa',
            keyType: 'email',
            isHeadOffice: true,
            isAlphanumeric: false,
            pattern: 'mercosul',
        });
    });

    it('keeps a false boolean as false, not null', () => {
        const meta = documentMeta({ isHeadOffice: false, isAlphanumeric: false });
        expect(meta.isHeadOffice).toBe(false);
        expect(meta.isAlphanumeric).toBe(false);
    });

    it('always has the same keys, in the same order as the DocumentMeta of the other languages', () => {
        expect(Object.keys(documentMeta({ uf: 'MT' }))).toEqual([
            'uf',
            'type',
            'brand',
            'keyType',
            'isHeadOffice',
            'isAlphanumeric',
            'pattern',
        ]);
    });
});
