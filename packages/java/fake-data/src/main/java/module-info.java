/**
 * Dados de teste fictícios e coerentes, montados sobre os pacotes de documentos: {@link
 * io.github.capibr.fakedata.FakeData}.
 */
module io.github.capibr.fakedata {
    requires transitive io.github.capibr.core;
    requires transitive io.github.capibr.paymentcard;
    requires io.github.capibr.cep;
    requires io.github.capibr.cnh;
    requires io.github.capibr.cnpj;
    requires io.github.capibr.cns;
    requires io.github.capibr.cpf;
    requires io.github.capibr.ddd;
    requires io.github.capibr.ie;
    requires io.github.capibr.pis;
    requires io.github.capibr.pix;
    requires io.github.capibr.licenseplate;
    requires io.github.capibr.renavam;
    requires io.github.capibr.rg;
    requires io.github.capibr.phone;
    requires io.github.capibr.tituloeleitor;

    exports io.github.capibr.fakedata;
}
