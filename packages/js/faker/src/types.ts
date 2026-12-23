import type { BoletoType } from '@capibr/boleto';
import type { EmpresaOptions, PessoaOptions, VeiculoOptions } from '@capibr/fake-data';
import type { PixKeyType } from '@capibr/pix';
import type { TelefoneType } from '@capibr/phone';

/** A opção `formatted` dos documentos que têm máscara. */
export interface FormattedOptions {
    /** Quando `true`, o valor vem com máscara (`123.456.789-09`); sem máscara por padrão. */
    readonly formatted?: boolean;
}

/** Opções de {@link CapibrFaker.cnpj}. */
export interface CnpjOptions extends FormattedOptions {
    /**
     * Quando `true`, o CNPJ é alfanumérico (o formato que a Receita Federal emite a partir de
     * 2026).
     */
    readonly alphanumeric?: boolean;
}

/** Opções de {@link CapibrFaker.ie}. */
export interface IeOptions {
    /**
     * Estado cuja regra a IE segue (UF em qualquer caixa, ou código IBGE); sorteado quando omitido.
     */
    readonly uf?: string | number;
}

/** Opções de {@link CapibrFaker.placa}. */
export interface PlacaOptions extends FormattedOptions {
    /** Quando `true`, a placa usa o layout antigo (ABC1234) em vez do Mercosul (ABC1D23). */
    readonly old?: boolean;
}

/** Opções de {@link CapibrFaker.telefone}. */
export interface TelefoneOptions extends FormattedOptions {
    /** Tipo de número, `mobile` por padrão. */
    readonly type?: TelefoneType;
    /** Código de área, nos tipos que têm um; sorteado quando omitido. */
    readonly ddd?: string | number | null;
}

/** Opções de {@link CapibrFaker.boleto}. */
export interface BoletoOptions extends FormattedOptions {
    /** Família do boleto, `bancario` por padrão. */
    readonly type?: BoletoType;
}

/** Opções de {@link CapibrFaker.pixKey}. */
export interface PixKeyOptions {
    /** Tipo de chave, chave aleatória (`evp`) por padrão. */
    readonly type?: PixKeyType;
}

/** Opções de {@link CapibrFaker.chaveNfe}. */
export interface ChaveNfeOptions extends FormattedOptions {
    /** Modelo do documento fiscal (`55` NF-e, `65` NFC-e e os demais), `55` por padrão. */
    readonly model?: string;
    /** Quando `true`, o emitente é um CNPJ alfanumérico. */
    readonly alphanumeric?: boolean;
}

/** Opções de {@link CapibrFaker.contaBancaria}. */
export interface ContaBancariaOptions extends FormattedOptions {
    /** Código COMPE de um banco suportado (`'001'`, `341`); sorteado entre eles quando omitido. */
    readonly bank?: string | number;
}

/** Uma agência e uma conta de um banco, como {@link CapibrFaker.contaBancaria} as devolve. */
export interface ContaBancariaTeste {
    /** O código COMPE de três dígitos do banco. */
    readonly bank: string;
    readonly agencia: string;
    readonly conta: string;
}

/** Opções de {@link CapibrFaker.pessoa}: as de `pessoa()` de `@capibr/fake-data`, menos `seed`. */
export type FakerPessoaOptions = Omit<PessoaOptions, 'seed'>;

/** Opções de {@link CapibrFaker.empresa}: as de `empresa()` de `@capibr/fake-data`, menos `seed`. */
export type FakerEmpresaOptions = Omit<EmpresaOptions, 'seed'>;

/** Opções de {@link CapibrFaker.veiculo}: as de `veiculo()` de `@capibr/fake-data`, menos `seed`. */
export type FakerVeiculoOptions = Omit<VeiculoOptions, 'seed'>;
