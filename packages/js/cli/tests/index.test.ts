import { describe, expect, it } from 'vitest';
import * as cli from '../src/index.js';
import { run, version } from '../src/cli.js';
import { nodeIo } from '../src/io.js';

describe('package entry point', () => {
    it('exports run, version and nodeIo', () => {
        expect(Object.keys(cli).sort()).toEqual(['nodeIo', 'run', 'version']);
        expect(cli.run).toBe(run);
        expect(cli.version).toBe(version);
        expect(cli.nodeIo).toBe(nodeIo);
    });
});
