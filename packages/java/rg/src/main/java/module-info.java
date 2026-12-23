/**
 * Validation, formatting and generation of the RG and the Carteira de Identidade Nacional (CIN):
 * {@link io.github.capibr.rg.Rg}.
 */
module io.github.capibr.rg {
    requires transitive io.github.capibr.core;
    requires io.github.capibr.cpf;

    exports io.github.capibr.rg;
}
