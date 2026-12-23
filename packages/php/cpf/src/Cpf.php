<?php

declare(strict_types=1);

namespace Capibr\Cpf;

use Capibr\Core\Contracts\AbstractValidatableDocument;
use Capibr\Core\Contracts\DocumentMeta;
use Capibr\Core\Contracts\ReasonCode;
use Capibr\Core\Contracts\ValidationResult;
use Capibr\Core\Support\Random;

/**
 * Valida números de CPF (Cadastro de Pessoas Físicas).
 *
 * Aplica o algoritmo de módulo 11 com dois dígitos verificadores.
 *
 * Use como objeto (`(new Cpf($value))->validate()`, com listas de permissão e de bloqueio)
 * ou pelos atalhos estáticos, que espelham os auxiliares do TypeScript:
 *
 * | PHP                         | TypeScript        |
 * | --------------------------- | ----------------- |
 * | `Cpf::validateValue($v)`    | `validate(v)`     |
 * | `Cpf::isValidValue($v)`     | `isValid(v)`      |
 * | `Cpf::formatValue($v)`      | `format(v)`       |
 * | `Cpf::stripValue($v)`       | `strip(v)`        |
 * | `Cpf::generate($formatted)` | `generate(f)`     |
 *
 * @api
 */
final class Cpf extends AbstractValidatableDocument
{
    /**
     * Região fiscal pelo 9º dígito (índice 8). Cada dígito corresponde a um grupo de
     * estados, não a uma única UF, então o valor é a lista de estados da região.
     *
     * @var list<string>
     */
    private const FISCAL_REGIONS = [
        'RS',
        'DF-GO-MS-MT-TO',
        'AC-AM-AP-PA-RO-RR',
        'CE-MA-PI',
        'AL-PB-PE-RN',
        'BA-SE',
        'MG',
        'ES-RJ',
        'SP',
        'PR-SC',
    ];

    /** Valida $value e devolve o resultado completo (valid, reason, normalized, meta). */
    public static function validateValue(string $value): ValidationResult
    {
        return (new self($value))->validate();
    }

    /** True quando $value é um CPF válido, com ou sem máscara. */
    public static function isValidValue(string $value): bool
    {
        return (new self($value))->isValid();
    }

    /** Aplica a máscara 000.000.000-00 (melhor esforço: um valor que não cabe nela volta limpo). */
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
     * Gera um CPF válido.
     *
     * @param bool $formatted Quando true, devolve a forma com máscara (000.000.000-00).
     * @return string Um número que sempre passa em {@see validate()}.
     */
    public static function generate(bool $formatted = false): string
    {
        // 9 dígitos de base sorteados, evitando a sequência de dígitos todos iguais
        // (reservada como inválida).
        do {
            $base = Random::randomDigits(9);
        } while (self::isRepeated($base));

        $dv1 = self::checkDigit($base, 10);
        $dv2 = self::checkDigit($base . $dv1, 11);
        $value = $base . $dv1 . $dv2;

        return $formatted ? (new self($value))->format() : $value;
    }

    protected function documentName(): string
    {
        return 'cpf';
    }

    protected function doValidate(): ?ReasonCode
    {
        $digits = $this->sanitize($this->raw());

        if (strlen($digits) !== 11) {
            return ReasonCode::WrongLength;
        }

        // A Receita Federal reserva toda sequência de 11 dígitos iguais (000...000, 111...111)
        // como inválida: nenhum CPF válido tem todos os dígitos iguais.
        if (self::isRepeated($digits)) {
            return ReasonCode::KnownInvalid;
        }

        // DV1: soma ponderada dos 9 primeiros dígitos (pesos de 10 a 2), módulo 11.
        // DV2: soma ponderada dos 10 primeiros dígitos, DV1 incluído (pesos de 11 a 2), módulo 11.
        // Nos dois, resto menor que 2 dá 0; senão, 11 - resto.
        $dv1 = self::checkDigit(substr($digits, 0, 9), 10);
        $dv2 = self::checkDigit(substr($digits, 0, 10), 11);

        if ($digits[9] !== (string) $dv1 || $digits[10] !== (string) $dv2) {
            return ReasonCode::BadCheckDigit;
        }

        return null;
    }

    /** Região fiscal (grupo de estados) deduzida do 9º dígito. */
    protected function extractMeta(string $normalized): DocumentMeta
    {
        return new DocumentMeta(uf: self::FISCAL_REGIONS[intval($normalized[8])]);
    }

    /** Máscara canônica do CPF: 000.000.000-00. */
    protected function mask(string $stripped): string
    {
        return preg_replace('/^(\d{3})(\d{3})(\d{3})(\d{2})$/', '$1.$2.$3-$4', $stripped) ?? $stripped;
    }

    /** True quando todos os caracteres de $digits são iguais (000..., 111... e assim por diante). */
    private static function isRepeated(string $digits): bool
    {
        return count(array_unique(str_split($digits))) === 1;
    }

    /**
     * Dígito verificador de módulo 11 sobre $digits, com pesos decrescentes a partir
     * de $startWeight. Resto menor que 2 dá 0 (a convenção do CPF).
     */
    private static function checkDigit(string $digits, int $startWeight): int
    {
        $sum = 0;
        foreach (str_split($digits) as $i => $digit) {
            $sum += intval($digit) * ($startWeight - $i);
        }
        $rest = $sum % 11;

        return $rest < 2 ? 0 : 11 - $rest;
    }
}
