import { describe, expect, it } from 'vitest';
import * as api from '../src/index.js';

describe('public API', () => {
    it('exports the three functions', () => {
        expect(Object.keys(api).sort()).toEqual(['cardinal', 'currency', 'ordinal']);
    });
});
