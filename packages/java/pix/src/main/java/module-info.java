/** Validação e geração de chaves PIX: {@link io.github.capibr.pix.Pix}. */
module io.github.capibr.pix {
    requires transitive io.github.capibr.core;
    requires io.github.capibr.cpf;
    requires io.github.capibr.cnpj;

    exports io.github.capibr.pix;
}
