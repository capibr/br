import { describe, it, expect } from 'vitest';
import * as banks from '../src/index.js';

describe('package entry point', () => {
    it('exports the three functions and nothing else', () => {
        expect(Object.keys(banks).sort()).toEqual(['all', 'findByCode', 'findByIspb']);
    });
});
