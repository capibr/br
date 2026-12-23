import type { BoletoType } from '@capibr/boleto';
import type { EmpresaOptions, PessoaOptions, VeiculoOptions } from '@capibr/gerador';
import type { PixKeyType } from '@capibr/pix';
import type { TelefoneType } from '@capibr/telefone';

/** The `formatted` option of the documents that have a mask. */
export interface FormattedOptions {
    /** When true, the value comes masked (`123.456.789-09`); unmasked by default. */
    readonly formatted?: boolean;
}

/** Options of {@link CapibrFaker.cnpj}. */
export interface CnpjOptions extends FormattedOptions {
    /** When true, the CNPJ is alphanumeric (the format the Receita Federal issues from 2026). */
    readonly alphanumeric?: boolean;
}

/** Options of {@link CapibrFaker.ie}. */
export interface IeOptions {
    /** State whose rule the IE follows (UF, any case, or IBGE code); drawn when left out. */
    readonly uf?: string | number;
}

/** Options of {@link CapibrFaker.placa}. */
export interface PlacaOptions extends FormattedOptions {
    /** When true, the plate uses the old layout (ABC1234) instead of Mercosul (ABC1D23). */
    readonly old?: boolean;
}

/** Options of {@link CapibrFaker.telefone}. */
export interface TelefoneOptions extends FormattedOptions {
    /** Kind of number, `mobile` by default. */
    readonly type?: TelefoneType;
    /** Area code, for the kinds that have one; drawn when left out. */
    readonly ddd?: string | number | null;
}

/** Options of {@link CapibrFaker.boleto}. */
export interface BoletoOptions extends FormattedOptions {
    /** Boleto family, `bancario` by default. */
    readonly type?: BoletoType;
}

/** Options of {@link CapibrFaker.pixKey}. */
export interface PixKeyOptions {
    /** Kind of key, a random key (`evp`) by default. */
    readonly type?: PixKeyType;
}

/** Options of {@link CapibrFaker.chaveNfe}. */
export interface ChaveNfeOptions extends FormattedOptions {
    /** Fiscal document model (`55` NF-e, `65` NFC-e and the others), `55` by default. */
    readonly model?: string;
    /** When true, the issuer is an alphanumeric CNPJ. */
    readonly alphanumeric?: boolean;
}

/** Options of {@link CapibrFaker.contaBancaria}. */
export interface ContaBancariaOptions extends FormattedOptions {
    /** COMPE code of a supported bank (`'001'`, `341`); drawn among them when left out. */
    readonly bank?: string | number;
}

/** An agency and an account of a bank, as {@link CapibrFaker.contaBancaria} gives them. */
export interface ContaBancariaTeste {
    /** The bank's three-digit COMPE code. */
    readonly bank: string;
    readonly agencia: string;
    readonly conta: string;
}

/** Options of {@link CapibrFaker.pessoa}: those of `pessoa()` of `@capibr/gerador`, but `seed`. */
export type FakerPessoaOptions = Omit<PessoaOptions, 'seed'>;

/** Options of {@link CapibrFaker.empresa}: those of `empresa()` of `@capibr/gerador`, but `seed`. */
export type FakerEmpresaOptions = Omit<EmpresaOptions, 'seed'>;

/** Options of {@link CapibrFaker.veiculo}: those of `veiculo()` of `@capibr/gerador`, but `seed`. */
export type FakerVeiculoOptions = Omit<VeiculoOptions, 'seed'>;
