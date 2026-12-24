/** As letras acentuadas que a busca reconhece, cada uma na mesma posição da sua letra base. */
const ACCENTED = 'ÁÀÂÃÄáàâãäÉÈÊËéèêëÍÌÎÏíìîïÓÒÔÕÖóòôõöÚÙÛÜúùûüÇçÑñ';
const BASE = 'aaaaaaaaaaeeeeeeeeiiiiiiiioooooooooouuuuuuuuccnn';

/** As marcas combinantes (U+0300 a U+036F), que uma letra decomposta (NFD) traz à parte. */
const COMBINING = /[\u0300-\u036f]/g;

/**
 * O texto como a busca o compara: sem marcas combinantes, cada letra acentuada da tabela trocada
 * pela sua letra base e as letras ASCII em minúsculas. Nada mais muda, então o resultado é o
 * mesmo em toda linguagem.
 *
 * @internal
 */
export function fold(text: string): string {
    let out = '';
    for (const char of text.replace(COMBINING, '')) {
        const index = ACCENTED.indexOf(char);
        if (index >= 0) {
            out += BASE.charAt(index);
        } else if (char >= 'A' && char <= 'Z') {
            out += char.toLowerCase();
        } else {
            out += char;
        }
    }
    return out;
}
