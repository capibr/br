/**
 * Dados de teste fictícios e coerentes, montados sobre os pacotes de documentos: {@link
 * io.github.capibr.gerador.Gerador}.
 */
module io.github.capibr.gerador {
    requires transitive io.github.capibr.core;
    requires transitive io.github.capibr.cartao;
    requires io.github.capibr.cep;
    requires io.github.capibr.cnh;
    requires io.github.capibr.cnpj;
    requires io.github.capibr.cns;
    requires io.github.capibr.cpf;
    requires io.github.capibr.ddd;
    requires io.github.capibr.ie;
    requires io.github.capibr.pis;
    requires io.github.capibr.pix;
    requires io.github.capibr.placa;
    requires io.github.capibr.renavam;
    requires io.github.capibr.rg;
    requires io.github.capibr.telefone;
    requires io.github.capibr.tituloeleitor;

    exports io.github.capibr.gerador;
}
