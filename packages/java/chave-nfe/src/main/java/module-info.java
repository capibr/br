/**
 * Validation, formatting, decoding and generation of the access key of the electronic fiscal
 * documents: {@link io.github.capibr.chavenfe.ChaveNfe}.
 */
module io.github.capibr.chavenfe {
    requires transitive io.github.capibr.core;
    requires io.github.capibr.cpf;
    requires io.github.capibr.cnpj;

    exports io.github.capibr.chavenfe;
}
