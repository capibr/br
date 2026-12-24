import { describe, it, expect } from 'vitest';
import * as ncm from '../src/index.js';

describe('package entry point', () => {
    it('exports the six functions and nothing else', () => {
        expect(Object.keys(ncm).sort()).toEqual([
            'chapter',
            'find',
            'format',
            'isValid',
            'isValidOn',
            'search',
        ]);
    });
});
