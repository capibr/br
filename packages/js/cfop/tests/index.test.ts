import { describe, it, expect } from 'vitest';
import * as cfop from '../src/index.js';

describe('package entry point', () => {
    it('exports the five functions and nothing else', () => {
        expect(Object.keys(cfop).sort()).toEqual(['all', 'find', 'format', 'isValid', 'search']);
    });
});
