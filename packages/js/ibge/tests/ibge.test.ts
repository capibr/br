import { describe, it, expect } from 'vitest';
import {
    findMunicipality,
    findState,
    isValidMunicipalityCode,
    municipalities,
    searchMunicipalities,
    states,
} from '../src/ibge.js';

/** O dígito verificador pela regra do IBGE, escrito de novo aqui para conferir a tabela. */
function ruleDigit(firstSix: string): number {
    const total = [...firstSix].reduce((sum, digit, i) => {
        const product = Number(digit) * (i % 2 === 0 ? 1 : 2);
        return sum + Math.floor(product / 10) + (product % 10);
    }, 0);
    return (10 - (total % 10)) % 10;
}

const CUIABA = {
    code: 5103403,
    name: 'Cuiabá',
    uf: 'MT',
    intermediateRegionCode: 5101,
    intermediateRegionName: 'Cuiabá',
    immediateRegionCode: 510001,
    immediateRegionName: 'Cuiabá',
};

describe('states() and findState()', () => {
    it('lists the 27 UFs in code order, with their macro-region', () => {
        const all = states();
        expect(all).toHaveLength(27);
        expect(all[0]).toEqual({ code: 11, uf: 'RO', name: 'Rondônia', region: 'Norte' });
        expect(all.at(-1)).toEqual({
            code: 53,
            uf: 'DF',
            name: 'Distrito Federal',
            region: 'Centro-Oeste',
        });
        expect(all.map((s) => s.code)).toEqual([...all.map((s) => s.code)].sort((a, b) => a - b));
        expect(new Set(all.map((s) => s.region)).size).toBe(5);
        for (const s of all) {
            expect(Math.floor(s.code / 10), s.uf).toBe(
                ['Norte', 'Nordeste', 'Sudeste', 'Sul', 'Centro-Oeste'].indexOf(s.region) + 1,
            );
        }
    });

    it('finds a UF by code or abbreviation', () => {
        expect(findState('MT')).toEqual({
            code: 51,
            uf: 'MT',
            name: 'Mato Grosso',
            region: 'Centro-Oeste',
        });
        expect(findState(51)).toEqual(findState('MT'));
        expect(findState('51')).toEqual(findState('MT'));
        expect(findState('  51  ')?.uf).toBe('MT');
        expect(findState('\0\v51\t\r\n ')?.uf).toBe('MT');
        expect(findState('  mt  ')?.uf).toBe('MT');
    });

    it('rejects what names no UF', () => {
        for (const value of ['5 1', '051', '51 1', 'MTT', 'M', '1', '']) {
            expect(findState(value), JSON.stringify(value)).toBeNull();
        }
        expect(findState(51.5)).toBeNull();
        expect(findState(Number.NaN)).toBeNull();
        expect(findState(null as unknown as string)).toBeNull();
        expect(findState(undefined as unknown as string)).toBeNull();
        expect(findState(true as unknown as string)).toBeNull();
        expect(findState(['MT'] as unknown as string)).toBeNull();
    });

    it('gives a new object each time', () => {
        const first = findState('MT') as { name: string };
        first.name = 'x';
        expect(findState('MT')?.name).toBe('Mato Grosso');
        const list = states() as { name: string }[];
        (list[0] as { name: string }).name = 'x';
        expect(states()[0]?.name).toBe('Rondônia');
    });
});

describe('findMunicipality()', () => {
    it('finds a municipality by its seven-digit code', () => {
        expect(findMunicipality('5103403')).toEqual(CUIABA);
        expect(findMunicipality(5103403)).toEqual(CUIABA);
        expect(findMunicipality('  5103403  ')).toEqual(CUIABA);
        expect(findMunicipality('\0\v5103403\t\r\n ')).toEqual(CUIABA);
        expect(findMunicipality(1100015)?.name).toBe("Alta Floresta D'Oeste");
        expect(findMunicipality(5300108)?.name).toBe('Brasília');
    });

    it('rejects what is not a code in the table', () => {
        for (const value of ['5103404', '510340', '51034030', '5103 403', '5103403x', '']) {
            expect(findMunicipality(value), JSON.stringify(value)).toBeNull();
        }
        expect(findMunicipality(5103403.5)).toBeNull();
        expect(findMunicipality(Number.POSITIVE_INFINITY)).toBeNull();
        expect(findMunicipality(null as unknown as string)).toBeNull();
        expect(findMunicipality({} as unknown as string)).toBeNull();
    });

    it('gives a new object each time', () => {
        const first = findMunicipality(5103403) as { name: string };
        first.name = 'x';
        expect(findMunicipality(5103403)?.name).toBe('Cuiabá');
    });
});

describe('the embedded table', () => {
    it('resolves every municipality to its UF and regions', () => {
        const all = municipalities();
        expect(all).toHaveLength(5571);
        expect(all[0]?.code).toBe(1100015);
        expect(all.at(-1)?.code).toBe(5300108);
        const ufs = new Map(states().map((s) => [s.code, s.uf]));
        let previous = 0;
        for (const m of all) {
            expect(m.code).toBeGreaterThan(previous);
            previous = m.code;
            expect(m.uf).toBe(ufs.get(Math.floor(m.code / 100000)));
            expect(Math.floor(m.intermediateRegionCode / 100)).toBe(Math.floor(m.code / 100000));
            expect(Math.floor(m.immediateRegionCode / 10000)).toBe(Math.floor(m.code / 100000));
            expect(m.intermediateRegionName).not.toBe('');
            expect(m.immediateRegionName).not.toBe('');
            expect(findMunicipality(m.code)).toEqual(m);
        }
    });

    it('splits the municipalities among the UFs', () => {
        const total = states().reduce((sum, s) => sum + municipalities(s.uf).length, 0);
        expect(total).toBe(5571);
        expect(municipalities('DF').map((m) => m.name)).toEqual(['Brasília']);
        expect(municipalities('MT')).toHaveLength(142);
        expect(municipalities('SP')).toHaveLength(645);
        expect(municipalities('MG')).toHaveLength(853);
    });

    it('follows the check digit rule but for nine codes', () => {
        const exceptions: number[] = [];
        for (const m of municipalities()) {
            const code = String(m.code);
            if (ruleDigit(code.slice(0, 6)) !== Number(code.charAt(6))) {
                exceptions.push(m.code);
            }
        }
        expect(exceptions).toEqual([
            2201919, 2201988, 2202251, 2611533, 3117836, 3152131, 4305871, 5203939, 5203962,
        ]);
    });
});

describe('isValidMunicipalityCode()', () => {
    it('accepts, among the ten last digits of a code, the table one and the rule one', () => {
        const known = new Set(municipalities().map((m) => m.code));
        for (const m of municipalities()) {
            const prefix = String(m.code).slice(0, 6);
            for (let digit = 0; digit <= 9; digit++) {
                const code = `${prefix}${digit}`;
                const expected = known.has(Number(code)) || digit === ruleDigit(prefix);
                expect(isValidMunicipalityCode(code), code).toBe(expected);
            }
        }
    });

    it('needs the code of a UF in the first two digits', () => {
        for (const uf of ['00', '10', '18', '20', '30', '34', '36', '40', '44', '49', '54', '99']) {
            const prefix = `${uf}0000`;
            expect(isValidMunicipalityCode(`${prefix}${ruleDigit(prefix)}`), uf).toBe(false);
        }
        expect(isValidMunicipalityCode(`510000${ruleDigit('510000')}`)).toBe(true);
    });

    it('reads only seven ASCII digits, trimmed as trim() trims', () => {
        expect(isValidMunicipalityCode('  5103403  ')).toBe(true);
        expect(isValidMunicipalityCode('51034039')).toBe(false);
        expect(isValidMunicipalityCode('95103403')).toBe(false);
        expect(isValidMunicipalityCode('5103403x')).toBe(false);
        expect(isValidMunicipalityCode('x5103403')).toBe(false);
        expect(isValidMunicipalityCode('51 03403')).toBe(false);
        expect(isValidMunicipalityCode(5103403.5)).toBe(false);
        expect(isValidMunicipalityCode(null as unknown as string)).toBe(false);
    });
});

describe('municipalities()', () => {
    it('lists every municipality without a UF or with null', () => {
        expect(municipalities()).toHaveLength(5571);
        expect(municipalities(undefined)).toHaveLength(5571);
        expect(municipalities(null)).toHaveLength(5571);
    });

    it('takes the UF by code or abbreviation and gives [] for an unknown one', () => {
        expect(municipalities(51)).toEqual(municipalities('MT'));
        expect(municipalities(' 51 ')).toEqual(municipalities('mt'));
        expect(municipalities('XX')).toEqual([]);
        expect(municipalities(10)).toEqual([]);
        expect(municipalities(51.5)).toEqual([]);
    });
});

describe('searchMunicipalities()', () => {
    it('puts the exact name first, then prefixes, then the rest, each in code order', () => {
        expect(searchMunicipalities('São Paulo').map((m) => m.name)).toEqual([
            'São Paulo',
            'São Paulo de Olivença',
            'São Paulo do Potengi',
            'São Paulo das Missões',
        ]);
        const names = searchMunicipalities('paulo').map((m) => m.name);
        expect(names.slice(0, 7).every((n) => n.startsWith('Paulo'))).toBe(true);
        expect(names.slice(7).every((n) => !n.startsWith('Paulo'))).toBe(true);
    });

    it('ignores accents, case and punctuation, and trims spaces', () => {
        const cuiaba = [5103403];
        for (const query of [
            'Cuiabá',
            'cuiaba',
            'CUIABA',
            '  cuiabá!  ',
            'Cuiaba\u0301',
            '-cuiaba-',
        ]) {
            expect(
                searchMunicipalities(query).map((m) => m.code),
                JSON.stringify(query),
            ).toEqual(cuiaba);
        }
        expect(searchMunicipalities("alta floresta d'oeste").map((m) => m.code)).toEqual([1100015]);
        expect(searchMunicipalities('alta  floresta  d oeste').map((m) => m.code)).toEqual([
            1100015,
        ]);
    });

    it('gives [] for a query with no letter or digit', () => {
        for (const query of ['', ' ', '!!!', "'", '\u0301', '\u00d7', '\uff43\uff55']) {
            expect(searchMunicipalities(query), JSON.stringify(query)).toEqual([]);
        }
        expect(searchMunicipalities(null as unknown as string)).toEqual([]);
        expect(searchMunicipalities(42 as unknown as string)).toEqual([]);
    });

    it('keeps a non-ASCII letter it does not know as a separator', () => {
        expect(searchMunicipalities('cuiab\u00e6').map((m) => m.code)).toEqual(
            searchMunicipalities('cuiab').map((m) => m.code),
        );
    });

    it('filters by UF, by code or abbreviation', () => {
        expect(searchMunicipalities('bom jesus', 'PI').map((m) => m.code)).toEqual([2201903]);
        expect(searchMunicipalities('bom jesus', 22)).toEqual(
            searchMunicipalities('bom jesus', 'PI'),
        );
        expect(searchMunicipalities('bom jesus', null)).toEqual(searchMunicipalities('bom jesus'));
        expect(searchMunicipalities('bom jesus', undefined)).toEqual(
            searchMunicipalities('bom jesus'),
        );
        expect(searchMunicipalities('bom jesus', 'XX')).toEqual([]);
        expect(searchMunicipalities('', 'XX')).toEqual([]);
    });
});
