package io.github.capibr.core;

import java.security.SecureRandom;
import java.util.function.DoubleSupplier;
import java.util.function.IntBinaryOperator;
import java.util.function.Supplier;

/**
 * Auxiliares de sorteio compartilhados pelos geradores de documentos.
 *
 * <p>Feitos para produzir dados de teste, não para ser uma fonte criptográfica de identificadores.
 * Todo gerador dos pacotes da Capibr sorteia por {@link #randomInt(int, int)}, na mesma ordem e com
 * os mesmos intervalos dos geradores de TypeScript, PHP e Python, para que os mesmos números deem
 * os mesmos documentos em toda linguagem. A fonte é uma por JVM, como nas outras linguagens ({@code
 * use_source} de Python, {@code Random::useSource()} de PHP): troque-a em testes, não em código de
 * produção concorrente.
 */
public final class RandomSource {
    private static final SecureRandom SYSTEM = new SecureRandom();

    private static volatile IntBinaryOperator source;

    private RandomSource() {}

    /**
     * Devolve um inteiro sorteado no intervalo fechado [{@code min}, {@code max}].
     *
     * @param min o menor valor
     * @param max o maior valor, não menor que {@code min}
     * @return o número que a fonte atual dá
     */
    public static int randomInt(int min, int max) {
        IntBinaryOperator current = source;
        return current == null
                ? (int) SYSTEM.nextLong(min, (long) max + 1)
                : current.applyAsInt(min, max);
    }

    /**
     * Devolve uma string de {@code length} dígitos sorteados.
     *
     * @param length quantos dígitos
     * @return os dígitos
     */
    public static String randomDigits(int length) {
        return randomDigits(length, "");
    }

    /**
     * Devolve uma string de {@code length} dígitos sorteados, mantendo um prefixo fixo: só as
     * posições depois do prefixo são sorteadas, um {@code randomInt(0, 9)} cada.
     *
     * @param length o tamanho total, prefixo incluído
     * @param prefix o início fixo
     * @return o prefixo seguido dos dígitos sorteados
     */
    public static String randomDigits(int length, String prefix) {
        StringBuilder out = new StringBuilder(prefix);
        for (int i = prefix.length(); i < length; i++) {
            out.append(randomInt(0, 9));
        }
        return out.toString();
    }

    /**
     * Troca a fonte de números por trás de {@link #randomInt(int, int)}; {@code null} volta ao
     * padrão, que sorteia com {@link SecureRandom}.
     *
     * <p>Passe uma função de ({@code min}, {@code max}) que devolva números fixos nos testes, ou um
     * gerador com semente para tornar a geração repetível: {@code
     * RandomSource.useSource(RandomSource.fromUnitInterval(new java.util.Random(42)::nextDouble))}.
     *
     * @param newSource a fonte, ou {@code null} para o padrão
     */
    public static void useSource(IntBinaryOperator newSource) {
        source = newSource;
    }

    /**
     * Executa {@code action} com todo sorteio tirado de {@code newSource} e restaura a fonte que
     * havia antes, mesmo quando {@code action} lança exceção.
     *
     * @param <T> o que {@code action} devolve
     * @param newSource a fonte durante a chamada, ou {@code null} para o padrão
     * @param action o que executar
     * @return o que {@code action} devolveu
     */
    public static <T> T withSource(IntBinaryOperator newSource, Supplier<T> action) {
        IntBinaryOperator previous = source;
        source = newSource;
        try {
            return action.get();
        } finally {
            source = previous;
        }
    }

    /**
     * Transforma um fornecedor de números em [0, 1) numa fonte, com os passos do {@code
     * randomInt()} de TypeScript: {@code min + floor(next * (max - min + 1))}. Alimentada com os
     * mesmos números que o {@code Math.random()} de TypeScript, dá os mesmos sorteios.
     *
     * @param next um fornecedor de números de 0 (inclusive) a 1 (exclusive)
     * @return uma fonte para {@link #useSource(IntBinaryOperator)}
     */
    public static IntBinaryOperator fromUnitInterval(DoubleSupplier next) {
        return (min, max) ->
                (int) (min + Math.floor(next.getAsDouble() * ((double) max - min + 1)));
    }
}
