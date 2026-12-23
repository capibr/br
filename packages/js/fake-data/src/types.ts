import type { CardBrand } from '@capibr/payment-card';

/** Sexo de uma pessoa gerada: `F` (feminino) ou `M` (masculino). */
export type Sex = 'F' | 'M';

/** Tipos de chave PIX que uma pessoa gerada pode receber (pessoa não tem CNPJ). */
export type PessoaPixType = 'cpf' | 'email' | 'phone' | 'evp';

/** Opções que todo gerador aceita. */
export interface GeradorOptions {
    /**
     * Mesma semente, mesmos dados, em todas as linguagens. Qualquer inteiro dentro de
     * ±(2^53 - 1); omitida, cada chamada sorteia dados novos.
     */
    readonly seed?: number;
    /**
     * Quando `true`, os documentos com máscara vêm mascarados (CPF, CNPJ, CEP, telefones e outros).
     */
    readonly formatted?: boolean;
    /**
     * O dia a partir do qual datas e idades são contadas, como `YYYY-MM-DD` (do ano 1900 em
     * diante); hoje (UTC) quando omitido. Informe junto com `seed` para ter dados que não mudam
     * com o tempo.
     */
    readonly referenceDate?: string;
}

/** Opções de {@link pessoa}. */
export interface PessoaOptions extends GeradorOptions {
    /** Estado de residência (UF, em qualquer caixa); sorteado quando omitido. */
    readonly uf?: string;
    /** Sorteado quando omitido. */
    readonly sex?: Sex;
    /** Idade mínima, 18 por padrão (de 18 a 100). */
    readonly minAge?: number;
    /** Idade máxima, 80 por padrão (de 18 a 100, não abaixo de `minAge`). */
    readonly maxAge?: number;
    /**
     * Tipo de chave PIX a incluir, montada com os dados da própria pessoa; nenhuma quando omitido.
     */
    readonly pix?: PessoaPixType;
}

/** Opções de {@link empresa}. */
export interface EmpresaOptions extends GeradorOptions {
    /** Estado da matriz (UF, em qualquer caixa); sorteado quando omitido. */
    readonly uf?: string;
    /**
     * Quando `true`, o CNPJ é alfanumérico (o formato que a Receita Federal emite a partir de
     * 2026).
     */
    readonly alphanumeric?: boolean;
}

/** Opções de {@link veiculo}. */
export interface VeiculoOptions extends GeradorOptions {
    /** Quando `true`, a placa usa o layout antigo (ABC1234) em vez do Mercosul (ABC1D23). */
    readonly oldPlate?: boolean;
}

/** Opções de {@link cartao}. */
export interface CartaoOptions extends GeradorOptions {
    /** Bandeira do cartão, Visa por padrão. */
    readonly brand?: CardBrand;
}

/** Uma chave PIX de uma pessoa gerada. */
export interface PixKey {
    readonly type: PessoaPixType;
    /** A chave como o PIX a aceita, sem máscara (a chave telefone é `+55` e o número). */
    readonly key: string;
}

/** Uma pessoa fictícia cujos documentos concordam entre si e com o estado. */
export interface Pessoa {
    readonly name: string;
    readonly sex: Sex;
    /** `YYYY-MM-DD`. */
    readonly birthDate: string;
    /** Idade em anos completos na data de referência. */
    readonly age: number;
    readonly cpf: string;
    /**
     * Só o formato de um RG: nenhum estado publica um dígito verificador que se possa confirmar.
     */
    readonly rg: string;
    readonly cnh: string;
    /** Traz o código de `uf` nas posições 9 e 10. */
    readonly tituloEleitor: string;
    readonly pis: string;
    readonly cns: string;
    readonly uf: string;
    /** Dentro das faixas de CEP de `uf`. */
    readonly cep: string;
    /** Telefone fixo com um código de área de `uf`. */
    readonly phone: string;
    /** Celular com o mesmo código de área. */
    readonly mobile: string;
    /**
     * Montado a partir do nome, num domínio reservado para testes (`example.com`, `.net`, `.org`).
     */
    readonly email: string;
    readonly pix: PixKey | null;
}

/** Uma empresa fictícia cujos documentos concordam entre si e com o estado. */
export interface Empresa {
    /** Razão social. */
    readonly legalName: string;
    /** Nome fantasia. */
    readonly tradeName: string;
    readonly cnpj: string;
    /** Inscrição Estadual válida para `uf`, sem máscara. */
    readonly ie: string;
    readonly uf: string;
    /** `YYYY-MM-DD`, de 30 dias a cerca de 40 anos antes da data de referência. */
    readonly openingDate: string;
    readonly cep: string;
    readonly phone: string;
    /** Num subdomínio de `example.com`, reservado para testes. */
    readonly email: string;
}

/** Um veículo fictício. */
export interface Veiculo {
    readonly licensePlate: string;
    readonly renavam: string;
    /** De 20 anos antes do ano de referência até o ano seguinte a ele. */
    readonly modelYear: number;
}

/** Um cartão de pagamento fictício, só para testes: passa no Luhn, mas nenhum emissor o criou. */
export interface CartaoTeste {
    readonly number: string;
    readonly brand: CardBrand;
    /** `MM/AA`, de um a oito anos depois da data de referência. */
    readonly expiry: string;
}
