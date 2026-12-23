<?php

declare(strict_types=1);

namespace Capibr\TituloEleitor;

use Capibr\Core\Contracts\AbstractValidatableDocument;
use Capibr\Core\Contracts\ReasonCode;
use Capibr\Core\Contracts\ValidationResult;
use Capibr\Core\Support\Random;

/**
 * Valida números de título de eleitor (número de inscrição eleitoral).
 *
 * Os 12 dígitos são um número sequencial de 8 dígitos, o código de 2 dígitos da
 * unidade da Federação onde a inscrição foi feita (01 a 28) e dois dígitos
 * verificadores de módulo 11: o primeiro sobre o número sequencial, o segundo sobre
 * o código da UF seguido do primeiro dígito verificador (Resolução TSE nº 23.659/2021,
 * art. 36).
 *
 * Use como objeto (`(new TituloEleitor($value))->validate()`, com listas de permissão
 * e de bloqueio) ou pelos atalhos estáticos, que espelham os auxiliares do TypeScript:
 *
 * | PHP                                   | TypeScript        |
 * | ------------------------------------- | ----------------- |
 * | `TituloEleitor::validateValue($v)`    | `validate(v)`     |
 * | `TituloEleitor::isValidValue($v)`     | `isValid(v)`      |
 * | `TituloEleitor::formatValue($v)`      | `format(v)`       |
 * | `TituloEleitor::stripValue($v)`       | `strip(v)`        |
 * | `TituloEleitor::generate($formatted)` | `generate(f)`     |
 *
 * @api
 */
final class TituloEleitor extends AbstractValidatableDocument
{
    /** Valida $value e devolve o resultado completo (valid, reason, normalized, meta). */
    public static function validateValue(string $value): ValidationResult
    {
        return (new self($value))->validate();
    }

    /** True quando $value é um título de eleitor válido, com ou sem separadores. */
    public static function isValidValue(string $value): bool
    {
        return (new self($value))->isValid();
    }

    /**
     * O título de eleitor não tem máscara canônica: devolve só os dígitos, como
     * {@see stripValue()}. Mantido para todo pacote da Capibr ter os mesmos atalhos.
     */
    public static function formatValue(string $value): string
    {
        return (new self($value))->format();
    }

    /** Remove todo caractere que não é dígito. */
    public static function stripValue(string $value): string
    {
        return (new self($value))->strip();
    }

    /**
     * Gera um número de título de eleitor válido.
     *
     * @param bool|null $formatted Ignorado: o título de eleitor não tem máscara canônica, então o
     *                             valor é o mesmo em qualquer caso. O parâmetro é mantido para todo
     *                             gerador da Capibr receber os mesmos argumentos.
     * @return string Um número que sempre passa em {@see validate()}.
     */
    public static function generate(?bool $formatted = null): string
    {
        // Número sequencial de 8 dígitos e um código de UF de 01 a 28.
        $serial = str_pad((string) Random::randomInt(1, 99999999), 8, '0', STR_PAD_LEFT);
        $uf = str_pad((string) Random::randomInt(1, 28), 2, '0', STR_PAD_LEFT);

        $dv1 = self::firstCheckDigit($serial);
        $dv2 = self::secondCheckDigit($uf, $dv1);
        return $serial . $uf . $dv1 . $dv2;
    }

    protected function documentName(): string
    {
        return 'titulo-eleitor';
    }

    protected function doValidate(): ?ReasonCode
    {
        $digits = $this->sanitize($this->raw());

        if (strlen($digits) !== 12) {
            return ReasonCode::WrongLength;
        }

        // A Justiça Eleitoral não emite sequências de dígitos todos iguais.
        if (self::isRepeated($digits)) {
            return ReasonCode::KnownInvalid;
        }

        $uf = substr($digits, 8, 2);
        $dv1 = self::firstCheckDigit(substr($digits, 0, 8));
        $dv2 = self::secondCheckDigit($uf, $dv1);

        if ($digits[10] !== (string) $dv1 || $digits[11] !== (string) $dv2) {
            return ReasonCode::BadCheckDigit;
        }

        // O código da UF vai de 01 (SP) a 28 (Exterior, ZZ): Resolução TSE nº 23.659/2021,
        // art. 36, parágrafo único, alínea b.
        $code = intval($uf);
        if ($code < 1 || $code > 28) {
            return ReasonCode::UnknownUf;
        }

        return null;
    }

    /** True quando todos os caracteres de $digits são iguais (000..., 111... e assim por diante). */
    private static function isRepeated(string $digits): bool
    {
        return count(array_unique(str_split($digits))) === 1;
    }

    /** Soma ponderada do número sequencial (pesos de 2 a 9), módulo 11; 10 dá 0. */
    private static function firstCheckDigit(string $serial): int
    {
        $sum = 0;
        foreach (str_split($serial) as $i => $digit) {
            $sum += intval($digit) * ($i + 2);
        }
        $dv = $sum % 11;

        return $dv === 10 ? 0 : $dv;
    }

    /** Dígitos do código da UF e primeiro dígito verificador (pesos 7, 8, 9), módulo 11; 10 dá 0. */
    private static function secondCheckDigit(string $uf, int $dv1): int
    {
        $sum = $dv1 * 9;
        foreach (str_split($uf) as $i => $digit) {
            $sum += intval($digit) * ($i + 7);
        }
        $dv = $sum % 11;

        return $dv === 10 ? 0 : $dv;
    }
}
