import { describe, it, expect } from 'vitest';
import * as entry from '../src/index.js';

describe('package entry point', () => {
    it('exports capibr and withFaker', () => {
        expect(Object.keys(entry).sort()).toEqual(['capibr', 'withFaker']);
    });
});
