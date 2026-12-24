import { describe, it, expect } from 'vitest';
import { fold } from '../src/fold.js';

describe('fold()', () => {
    it('maps every accented letter of the list to its base letter', () => {
        expect(fold('ÁÀÂÃÄáàâãäÉÈÊËéèêëÍÌÎÏíìîïÓÒÔÕÖóòôõöÚÙÛÜúùûüÇçÑñ')).toBe(
            'aaaaaaaaaaeeeeeeeeiiiiiiiioooooooooouuuuuuuuccnn',
        );
    });

    it('lowercases the ASCII letters only', () => {
        expect(fold('@AZ[`az{')).toBe('@az[`az{');
        expect(fold('ΩÅŒ')).toBe('ΩÅŒ');
    });

    it('drops the combining marks of a decomposed letter', () => {
        expect(fold('E\u0301\u0300a\u036fb')).toBe('eab');
        expect(fold('Ç'.normalize('NFD'))).toBe('c');
        expect(fold('\u02ff\u0370')).toBe('\u02ff\u0370');
    });

    it('keeps anything else as it is', () => {
        expect(fold('')).toBe('');
        expect(fold('5.102 “x” ß\u00a0ñ')).toBe('5.102 “x” ß\u00a0n');
    });
});
