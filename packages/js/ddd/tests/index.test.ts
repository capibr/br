import { describe, it, expect } from 'vitest';
import * as ddd from '../src/index.js';

describe('package entry point', () => {
    it('exports the four functions and nothing else', () => {
        expect(Object.keys(ddd).sort()).toEqual(['all', 'byUf', 'info', 'isValid']);
    });
});
