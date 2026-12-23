import { supportedBanks } from '@capibr/conta-bancaria';
import { DOCUMENTS } from './documents.js';
import { GENERATORS, MAX_QTD } from './generators.js';

export type HelpTopic =
    | 'capibr'
    | 'validar'
    | 'formatar'
    | 'limpar'
    | 'gerar'
    | 'boleto'
    | 'pix'
    | 'nfe'
    | 'feriados'
    | 'dias-uteis'
    | 'extenso'
    | 'ddd'
    | 'telefone';

/** Name and description of each type, one per line, aligned, with the aliases at the end. */
function typeList(kinds: readonly { name: string; aliases: readonly string[]; label: string }[]) {
    const width = Math.max(...kinds.map((kind) => kind.name.length));
    return kinds
        .map((kind) => {
            const aliases =
                kind.aliases.length === 0
                    ? ''
                    : ` (${kind.aliases.length === 1 ? 'atalho' : 'atalhos'}: ${kind.aliases.join(', ')})`;
            return `  ${kind.name.padEnd(width)}  ${kind.label}${aliases}`;
        })
        .join('\n');
}

const STDIN = `Sem valor, ou com -, lê um valor por linha da entrada padrão (para validar em lote).`;

const EXIT = `Saída: 0 quando tudo é válido, 1 quando algum valor é inválido, 2 em erro de uso.`;

function documentHelp(action: 'validar' | 'formatar' | 'limpar'): string {
    const what = {
        validar: 'Valida documentos e diz o motivo quando um é inválido.',
        formatar: 'Aplica a máscara oficial (sem validar: o que não cabe na máscara sai limpo).',
        limpar: 'Tira a máscara e os separadores.',
    }[action];
    const exit = action === 'validar' ? EXIT : 'Saída: 0, ou 2 em erro de uso.';
    return `Uso: capibr ${action} <tipo> <valor> [opções]
     capibr ${action} conta-bancaria <agencia> <conta> --banco <codigo>

${what}
${STDIN}

Tipos:
${typeList(DOCUMENTS)}

Opções:
  --uf <UF>          ie (obrigatória) e rg
  --cin              rg: lê o número como CIN (o CPF)
  --banco <codigo>   conta-bancaria: código COMPE do banco (${supportedBanks().join(', ')})
  --e164             telefone, em formatar: dá a forma +55...
  -j, --json         saída em JSON (um objeto, ou uma lista quando há vários valores)
  -h, --help         mostra esta ajuda

${exit}
`;
}

const TOPICS: Readonly<Record<HelpTopic, () => string>> = {
    capibr: () => `Uso: capibr <comando> [argumentos] [opções]

Documentos brasileiros na linha de comando, offline, com os pacotes Capibr.

Comandos:
  validar, v      valida um documento (CPF, CNPJ, PIX, IE, boleto e outros)
  formatar, f     aplica a máscara de um documento
  limpar, l       tira a máscara de um documento
  gerar, g        gera documentos e dados de teste (pessoa, empresa, veículo, cartão)
  boleto          lê a linha digitável ou o código de barras de um boleto
  pix             lê um Pix copia e cola
  nfe             lê uma chave de acesso de NF-e, NFC-e, CT-e e afins
  feriados        lista os feriados de um ano
  dias-uteis, du  soma e conta dias úteis
  extenso         escreve números, valores em reais e ordinais por extenso
  ddd             diz a UF e as cidades de um DDD
  telefone, tel   diz o tipo de um telefone e dá as formas nacional e E.164

Opções:
  -h, --help      mostra a ajuda (capibr <comando> --help para cada comando)
  -v, --version   mostra a versão

Exemplos:
  capibr validar cpf 529.982.247-25
  capibr gerar pessoa --uf MT --formatado --json
  cat cnpjs.txt | capibr validar cnpj --json

${EXIT}
`,
    validar: () => documentHelp('validar'),
    formatar: () => documentHelp('formatar'),
    limpar: () => documentHelp('limpar'),
    gerar: () => `Uso: capibr gerar <tipo> [opções]

Gera documentos válidos e dados de teste. Os dados são fictícios: servem só para testes.

Tipos:
${typeList(GENERATORS)}

Opções:
  -n, --qtd <n>          quantos gerar (1 por padrão, até ${MAX_QTD})
  -s, --semente <n>      mesma semente, mesmos dados (inteiro)
  -f, --formatado        com máscara
  --uf <UF>              ie, pessoa e empresa
  --tipo <tipo>          pix e pix-copia-e-cola (tipo da chave), boleto e telefone
  --ddd <ddd>            telefone
  --modelo <codigo>      chave-nfe (55 NF-e, o padrão, 65 NFC-e, 57 CT-e e outros)
  --banco <codigo>       conta-bancaria (${supportedBanks().join(', ')})
  --alfanumerico         cnpj, chave-nfe e empresa: CNPJ alfanumérico
  --antiga               placa e veiculo: placa no padrão antigo
  --cin                  rg: gera uma CIN (o número do CPF)
  --sexo <F|M>           pessoa
  --idade-min <n>        pessoa (18 por padrão)
  --idade-max <n>        pessoa (80 por padrão)
  --pix <tipo>           pessoa: inclui uma chave PIX (cpf, email, phone ou evp)
  --bandeira <bandeira>  cartao (visa, mastercard, amex, elo ou hipercard)
  --referencia <data>    pessoa, empresa, veiculo e cartao: dia de onde contam as datas
  -j, --json             saída em JSON (sempre uma lista)
  -h, --help             mostra esta ajuda

Saída: 0, ou 2 em erro de uso.
`,
    boleto: () => `Uso: capibr boleto <linha digitável ou código de barras> [opções]

Valida o boleto e mostra o tipo, a linha digitável, o código de barras, o banco ou o
segmento, o vencimento e o valor.
${STDIN}

Opções:
  -j, --json   saída em JSON
  -h, --help   mostra esta ajuda

${EXIT}
`,
    pix: () => `Uso: capibr pix <copia e cola> [opções]

Valida um Pix copia e cola (BR Code) e mostra a chave, o valor, o recebedor e o txid.
${STDIN}

Opções:
  -j, --json   saída em JSON
  -h, --help   mostra esta ajuda

${EXIT}
`,
    nfe: () => `Uso: capibr nfe <chave de acesso> [opções]

Valida a chave de 44 posições e mostra o modelo, a UF, o mês de emissão, o emitente, a série
e o número.
${STDIN}

Opções:
  -j, --json   saída em JSON
  -h, --help   mostra esta ajuda

${EXIT}
`,
    feriados: () => `Uso: capibr feriados <ano> [opções]

Lista os feriados nacionais, os pontos facultativos federais e, com --uf, os feriados
estaduais do ano (de 1950 a 9999).

Opções:
  --uf <UF>    inclui os feriados do estado
  -j, --json   saída em JSON
  -h, --help   mostra esta ajuda

Saída: 0, ou 2 em erro de uso.
`,
    'dias-uteis': () => `Uso: capibr dias-uteis somar <data> <n> [opções]
     capibr dias-uteis contar <de> <ate> [opções]

somar: a data n dias úteis depois (antes, com n negativo).
contar: quantos dias úteis há de <de> (fora) até <ate> (dentro).
Datas em aaaa-mm-dd ou dd/mm/aaaa. Contam de segunda a sexta, menos os feriados nacionais.

Opções:
  --uf <UF>        também fecha nos feriados do estado
  --facultativos   também fecha nos pontos facultativos federais
  -j, --json       saída em JSON
  -h, --help       mostra esta ajuda

Saída: 0, ou 2 em erro de uso.
`,
    extenso: () => `Uso: capibr extenso <numero> [opções]

Escreve um número inteiro por extenso (até 999 quatrilhões).
${STDIN}

Opções:
  --reais      valor em reais, com centavos depois da vírgula ou do ponto (1234,56)
  --ordinal    ordinal (primeiro, vigésimo terceiro)
  --feminino   formas femininas (uma, duas, primeira)
  --quatorze   escreve 14 como quatorze, não catorze
  -j, --json   saída em JSON
  -h, --help   mostra esta ajuda

Saída: 0, ou 2 em erro de uso.
`,
    ddd: () => `Uso: capibr ddd <codigo> [opções]
     capibr ddd --uf <UF>

Mostra a UF e as principais cidades de um DDD, ou lista os DDDs de um estado.
${STDIN}

Opções:
  --uf <UF>    lista os DDDs usados no estado
  -j, --json   saída em JSON
  -h, --help   mostra esta ajuda

Saída: 0 quando todo DDD existe, 1 quando algum não existe, 2 em erro de uso.
`,
    telefone: () => `Uso: capibr telefone <numero> [opções]

Valida um telefone e diz o tipo (fixo, celular, 0800, utilidade pública), o DDD e a UF, com
as formas nacional e E.164.
${STDIN}

Opções:
  -j, --json   saída em JSON
  -h, --help   mostra esta ajuda

${EXIT}
`,
};

/** The help text of a command (or of the whole CLI, `capibr`). */
export function help(topic: HelpTopic): string {
    return TOPICS[topic]();
}
