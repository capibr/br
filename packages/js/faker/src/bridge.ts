import type { SimpleFaker } from '@faker-js/faker';

/**
 * A parte de uma instância do Faker de que o plugin tira os sorteios: o módulo number, que lê
 * o gerador com semente da instância, e a data de referência. Todo `Faker` e `SimpleFaker` de
 * `@faker-js/faker` tem os dois.
 */
export type FakerLike = Pick<SimpleFaker, 'number' | 'defaultRefDate'>;

/**
 * Roda `fn` com todo sorteio dos geradores da Capibr tirado de `faker`, para que
 * `faker.seed(n)` torne os valores da Capibr reproduzíveis também. Os pacotes da Capibr
 * sorteiam por meio do `randomInt()` de `@capibr/core`, que lê `Math.random()`: ele é trocado
 * por `faker.number.float()` (um número de 0, inclusive, a 1, exclusive, do gerador da própria
 * instância) enquanto `fn` roda, e a função que estava lá antes volta depois, mesmo quando
 * `fn` lança exceção. `fn` tem de ser síncrona, já que a troca acaba quando ela retorna.
 */
export function withFaker<T>(faker: FakerLike, fn: () => T): T {
    const previous = Math.random;
    Math.random = () => faker.number.float();
    try {
        return fn();
    } finally {
        Math.random = previous;
    }
}
