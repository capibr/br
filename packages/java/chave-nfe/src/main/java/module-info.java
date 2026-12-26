/**
 * Validação, formatação, decodificação e geração da chave de acesso dos documentos fiscais
 * eletrônicos: {@link io.github.capibr.chavenfe.ChaveNfe}.
 */
module io.github.capibr.chavenfe {
    requires transitive io.github.capibr.core;
    requires io.github.capibr.cpf;
    requires io.github.capibr.cnpj;

    exports io.github.capibr.chavenfe;
}
