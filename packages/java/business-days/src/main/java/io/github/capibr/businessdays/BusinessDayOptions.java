package io.github.capibr.businessdays;

/**
 * Opções compartilhadas por todas as funções de {@link BusinessDays}: o objeto de opções de
 * TypeScript, os argumentos nomeados de PHP e os argumentos nomeados de Python. Comece com {@link
 * #defaults()} e mude um campo com os métodos {@code with}, cada um devolvendo um novo record.
 *
 * @param uf fecha também os feriados estaduais deste estado (a caixa e os espaços das pontas são
 *     ignorados), ou {@code null} para só os nacionais
 * @param optional fecha também os pontos facultativos federais
 */
public record BusinessDayOptions(String uf, boolean optional) {
    private static final BusinessDayOptions DEFAULTS = new BusinessDayOptions(null, false);

    /**
     * Sem estado e sem pontos facultativos: só fins de semana e feriados nacionais fecham.
     *
     * @return as opções
     */
    public static BusinessDayOptions defaults() {
        return DEFAULTS;
    }

    /**
     * Uma cópia que fecha também os feriados de {@code uf}.
     *
     * @param uf o estado, por exemplo {@code "SP"}, ou {@code null} para nenhum
     * @return as novas opções
     */
    public BusinessDayOptions withUf(String uf) {
        return new BusinessDayOptions(uf, optional);
    }

    /**
     * Uma cópia que fecha, ou não, os pontos facultativos federais.
     *
     * @param optional se os pontos facultativos fecham
     * @return as novas opções
     */
    public BusinessDayOptions withOptional(boolean optional) {
        return new BusinessDayOptions(uf, optional);
    }
}
