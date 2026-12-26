<?php

declare(strict_types=1);

namespace Capibr\Cnpj;

use Capibr\Core\Contracts\AbstractValidatableDocument;
use Capibr\Core\Contracts\DocumentMeta;
use Capibr\Core\Contracts\ReasonCode;
use Capibr\Core\Contracts\ValidationResult;
use Capibr\Core\Support\Random;

/**
 * Valida números de CNPJ (Cadastro Nacional da Pessoa Jurídica).
 *
 * Aceita o CNPJ numérico e o CNPJ alfanumérico que a Receita Federal emite a partir de
 * julho de 2026: as 12 primeiras posições podem ser dígitos ou letras A-Z e as duas
 * últimas (os dígitos verificadores) são sempre dígitos. Os dois usam o mesmo algoritmo
 * de módulo 11, com cada caractere valendo seu código ASCII menos 48 ('0'-'9' valem
 * 0-9, 'A'-'Z' valem 17-42).
 *
 * Use como objeto (`(new Cnpj($value))->validate()`, com listas de permissão e de bloqueio)
 * ou pelos atalhos estáticos, que espelham os auxiliares do TypeScript:
 *
 * | PHP                                         | TypeScript       |
 * | ------------------------------------------- | ---------------- |
 * | `Cnpj::validateValue($v)`                   | `validate(v)`    |
 * | `Cnpj::isValidValue($v)`                    | `isValid(v)`     |
 * | `Cnpj::formatValue($v)`                     | `format(v)`      |
 * | `Cnpj::stripValue($v)`                      | `strip(v)`       |
 * | `Cnpj::generate($formatted, $alphanumeric)` | `generate(f, a)` |
 *
 * @api
 */
final class Cnpj extends AbstractValidatableDocument
{
    /** Caracteres do corpo do CNPJ alfanumérico, na ordem em que o gerador os sorteia. */
    private const ALPHABET = '0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ';

    /** Valida $value e devolve o resultado completo (valid, reason, normalized, meta). */
    public static function validateValue(string $value): ValidationResult
    {
        return (new self($value))->validate();
    }

    /** True quando $value é um CNPJ válido (numérico ou alfanumérico), com ou sem máscara. */
    public static function isValidValue(string $value): bool
    {
        return (new self($value))->isValid();
    }

    /** Aplica a máscara 00.000.000/0000-00 (melhor esforço: um valor que não cabe nela volta limpo). */
    public static function formatValue(string $value): string
    {
        return (new self($value))->format();
    }

    /** Remove os separadores (espaços em branco, '.', '/', '-') e põe as letras em maiúsculas. */
    public static function stripValue(string $value): string
    {
        return (new self($value))->strip();
    }

    /**
     * Gera um CNPJ válido.
     *
     * @param bool $formatted Quando true, devolve a forma com máscara (00.000.000/0000-00).
     * @param bool $alphanumeric Quando true, as 12 primeiras posições são sorteadas entre 0-9 e A-Z
     *                           e têm ao menos uma letra; senão, são só dígitos.
     * @return string Um número que sempre passa em {@see validate()}.
     */
    public static function generate(bool $formatted = false, bool $alphanumeric = false): string
    {
        do {
            $base = $alphanumeric ? self::randomBody() : Random::randomDigits(12);
        } while ($alphanumeric ? preg_match('/[A-Z]/', $base) !== 1 : self::isRepeated($base));

        $dv1 = self::checkDigit($base);
        $value = $base . $dv1 . self::checkDigit($base . $dv1);

        return $formatted ? (new self($value))->format() : $value;
    }

    protected function documentName(): string
    {
        return 'cnpj';
    }

    /**
     * O CNPJ mantém letras, então não dá para reduzi-lo a dígitos: remove os separadores
     * (espaços em branco ASCII, '.', '/' e '-') e põe as letras ASCII em maiúsculas. Qualquer
     * outro caractere é mantido, para que a validação o aponte como invalid_format.
     */
    protected function sanitize(string $value): string
    {
        return preg_replace('/[\t\n\x0B\f\r .\-\/]/', '', strtoupper($value)) ?? '';
    }

    protected function doValidate(): ?ReasonCode
    {
        $value = $this->sanitize($this->raw());

        // Um CNPJ tem exatamente 14 caracteres (strlen() conta bytes, como faz o lado TypeScript).
        if (strlen($value) !== 14) {
            return ReasonCode::WrongLength;
        }

        // As 12 primeiras posições são [0-9A-Z]; os verificadores (posições 13 e 14) são dígitos.
        $body = substr($value, 0, 12);
        $checkDigits = substr($value, 12);
        if (preg_match('/[^0-9A-Z]/', $body) === 1 || preg_match('/\D/', $checkDigits) === 1) {
            return ReasonCode::InvalidFormat;
        }

        // A Receita Federal reserva as sequências de 14 dígitos iguais (00.000.000/0000-00 e
        // assim por diante). Os dígitos verificadores são dígitos, então só um valor todo
        // numérico pode repetir um caractere.
        if (self::isRepeated($value)) {
            return ReasonCode::KnownInvalid;
        }

        $dv1 = self::checkDigit($body);
        $dv2 = self::checkDigit($body . $dv1);

        return $checkDigits === $dv1 . $dv2 ? null : ReasonCode::BadCheckDigit;
    }

    /**
     * Matriz (o número de ordem, nas posições 9 a 12, é 0001) e se o número usa o
     * formato alfanumérico (alguma letra presente).
     */
    protected function extractMeta(string $normalized): DocumentMeta
    {
        return new DocumentMeta(
            isHeadOffice: substr($normalized, 8, 4) === '0001',
            isAlphanumeric: preg_match('/[A-Z]/', $normalized) === 1,
        );
    }

    /** Máscara canônica do CNPJ: XX.XXX.XXX/XXXX-00, com letras permitidas nas 12 primeiras posições. */
    protected function mask(string $stripped): string
    {
        return preg_replace(
            '/^([0-9A-Z]{2})([0-9A-Z]{3})([0-9A-Z]{3})([0-9A-Z]{4})(\d{2})$/',
            '$1.$2.$3/$4-$5',
            $stripped,
        ) ?? $stripped;
    }

    /** Doze caracteres sorteados entre 0-9 e A-Z. */
    private static function randomBody(): string
    {
        $body = '';
        for ($i = 0; $i < 12; $i++) {
            $body .= self::ALPHABET[Random::randomInt(0, strlen(self::ALPHABET) - 1)];
        }

        return $body;
    }

    /** True quando todos os caracteres de $value são iguais (000..., 111... e assim por diante). */
    private static function isRepeated(string $value): bool
    {
        return count(array_unique(str_split($value))) === 1;
    }

    /**
     * Dígito verificador de módulo 11 sobre $chars. Os pesos vão 2, 3, ..., 9 a partir do
     * caractere mais à direita e recomeçam em 2 (no DV1, sobre 12 caracteres: 5 4 3 2 9 8 7 6 5 4 3 2).
     * Resto menor que 2 dá 0; senão, 11 - resto.
     */
    private static function checkDigit(string $chars): int
    {
        $sum = 0;
        $weight = 2;
        for ($i = strlen($chars) - 1; $i >= 0; $i--) {
            $sum += (ord($chars[$i]) - 48) * $weight;
            $weight = $weight === 9 ? 2 : $weight + 1;
        }
        $rest = $sum % 11;

        return $rest < 2 ? 0 : 11 - $rest;
    }
}
