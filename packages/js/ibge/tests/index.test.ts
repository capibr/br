import { describe, it, expect } from 'vitest';
import * as ibge from '../src/index.js';

describe('package entry point', () => {
    it('exports the six functions and nothing else', () => {
        expect(Object.keys(ibge).sort()).toEqual([
            'findMunicipality',
            'findState',
            'isValidMunicipalityCode',
            'municipalities',
            'searchMunicipalities',
            'states',
        ]);
    });
});
