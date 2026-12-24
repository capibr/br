package io.github.capibr.rg;

/**
 * Como ler um número de identidade: o objeto de opções de TypeScript, os argumentos nomeados de PHP
 * e os argumentos nomeados de Python. Comece com {@link #defaults()} e mude um campo com os métodos
 * {@code with}, cada um devolvendo um novo record.
 *
 * @param uf o estado emissor: a sigla da UF em maiúsculas ou minúsculas (só as letras ASCII), com
 *     os caracteres do trim() de PHP permitidos nas pontas ({@code " sp "}) e nenhum outro espaço
 *     ({@code "S P"} não é estado), devolvido em {@code meta().uf()}; um valor que não indica
 *     nenhum estado torna o número {@code unknown_uf}; {@code null} para nenhum
 * @param cin lê o número como Carteira de Identidade Nacional, cujo número é o CPF (Decreto
 *     10.977/2022, art. 3º): validado com os dígitos verificadores do CPF
 */
public record RgOptions(String uf, boolean cin) {
    private static final RgOptions DEFAULTS = new RgOptions(null, false);

    /**
     * Um RG sem estado informado.
     *
     * @return as opções
     */
    public static RgOptions defaults() {
        return DEFAULTS;
    }

    /**
     * Uma cópia com o estado emissor.
     *
     * @param uf o estado, por exemplo {@code "SP"}, ou {@code null} para nenhum
     * @return as novas opções
     */
    public RgOptions withUf(String uf) {
        return new RgOptions(uf, cin);
    }

    /**
     * Uma cópia que lê o número como CIN, ou como RG.
     *
     * @param cin se o número é de CIN
     * @return as novas opções
     */
    public RgOptions withCin(boolean cin) {
        return new RgOptions(uf, cin);
    }
}
