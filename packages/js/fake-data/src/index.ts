export { cartao, empresa, pessoa, veiculo } from './fake-data.js';
export { withSeed } from './seed.js';
export type {
    CartaoOptions,
    CartaoTeste,
    Empresa,
    EmpresaOptions,
    GeradorOptions,
    Pessoa,
    PessoaOptions,
    PessoaPixType,
    PixKey,
    Sex,
    Veiculo,
    VeiculoOptions,
} from './types.js';

// Reexportados de @capibr/core para bastar um único import.
export { ReasonCode, ValidationException } from '@capibr/core';
