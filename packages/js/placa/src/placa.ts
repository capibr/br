import {
    AbstractValidatableDocument,
    documentMeta,
    randomInt,
    ReasonCode,
    type DocumentMeta,
} from '@capibr/core';

/** Letters a plate draws from, in the order the generator draws them. */
const LETTERS = 'ABCDEFGHIJKLMNOPQRSTUVWXYZ';

/**
 * Validates Brazilian vehicle plates in the Mercosul layout: three letters, a digit, a
 * letter and two digits (LLLNLNN, as in BRA1A23).
 *
 * The plate has no separator, so format() returns the normalized value.
 */
export class Placa extends AbstractValidatableDocument {
    protected documentName(): string {
        return 'placa';
    }

    /**
     * Generates a valid plate in the Mercosul layout (LLLNLNN).
     *
     * @param _formatted The Mercosul plate has no separator, so the plate is the same
     *   either way; kept for the same signature as the other documents.
     * @returns A plate that always passes {@link validate}.
     */
    static generate(_formatted?: boolean): string {
        return (
            Placa.letter() +
            Placa.letter() +
            Placa.letter() +
            Placa.digit() +
            Placa.letter() +
            Placa.digit() +
            Placa.digit()
        );
    }

    /** One letter from A to Z. */
    private static letter(): string {
        return LETTERS[randomInt(0, 25)] as string;
    }

    /** One digit from 0 to 9. */
    private static digit(): string {
        return String(randomInt(0, 9));
    }

    /**
     * A plate keeps its letters, so it cannot strip to digits only: uppercases ASCII
     * letters and removes every character that is not A-Z or 0-9 (separators, spaces
     * and any non-ASCII character).
     */
    protected sanitize(value: string): string {
        return value.replace(/[a-z]/g, (c) => c.toUpperCase()).replace(/[^A-Z0-9]/g, '');
    }

    protected doValidate(): ReasonCode | null {
        const value = this.sanitize(this._raw);

        // A plate has exactly 7 characters.
        if (value.length !== 7) {
            return ReasonCode.WrongLength;
        }

        // Mercosul layout: three letters, a digit, a letter and two digits. The value has
        // 7 characters, so a 7-character pattern matches all of it without anchors.
        if (!/[A-Z]{3}\d[A-Z]\d{2}/.test(value)) {
            return ReasonCode.InvalidFormat;
        }

        return null;
    }

    /** Layout of a valid plate in meta.pattern: 'mercosul'. */
    protected extractMeta(): DocumentMeta {
        return documentMeta({ pattern: 'mercosul' });
    }
}
