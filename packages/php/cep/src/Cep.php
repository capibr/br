<?php

declare(strict_types=1);

namespace Capibr\Cep;

use Capibr\Core\Contracts\AbstractValidatableDocument;
use Capibr\Core\Contracts\ReasonCode;
use Capibr\Core\Contracts\ValidationResult;
use Capibr\Core\Support\Random;

/**
 * Valida números de CEP (Código de Endereçamento Postal).
 *
 * Só formato: um CEP é válido quando restam exatamente 8 dígitos depois de removido
 * todo outro caractere. Não há dígito verificador.
 *
 * Use como objeto (`(new Cep($value))->validate()`, com listas de permissão e de bloqueio)
 * ou pelos atalhos estáticos, que espelham os auxiliares do TypeScript:
 *
 * | PHP                         | TypeScript        |
 * | --------------------------- | ----------------- |
 * | `Cep::validateValue($v)`    | `validate(v)`     |
 * | `Cep::isValidValue($v)`     | `isValid(v)`      |
 * | `Cep::formatValue($v)`      | `format(v)`       |
 * | `Cep::stripValue($v)`       | `strip(v)`        |
 * | `Cep::generate($formatted)` | `generate(f)`     |
 *
 * @api
 */
final class Cep extends AbstractValidatableDocument
{
    /** Valida $value e devolve o resultado completo (valid, reason, normalized, meta). */
    public static function validateValue(string $value): ValidationResult
    {
        return (new self($value))->validate();
    }

    /** True quando $value é um CEP válido, com ou sem máscara. */
    public static function isValidValue(string $value): bool
    {
        return (new self($value))->isValid();
    }

    /** Aplica a máscara 00000-000 (melhor esforço: um valor que não cabe nela volta limpo). */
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
     * Gera um CEP válido (8 dígitos sorteados; só formato, sem dígito verificador).
     *
     * @param bool $formatted Quando true, devolve a forma com máscara (00000-000).
     * @return string Um número que sempre passa em {@see validate()}.
     */
    public static function generate(bool $formatted = false): string
    {
        $value = Random::randomDigits(8);

        return $formatted ? (new self($value))->format() : $value;
    }

    protected function documentName(): string
    {
        return 'cep';
    }

    protected function doValidate(): ?ReasonCode
    {
        $digits = $this->sanitize($this->raw());

        // Verificação só de formato: faixas e localidades ficam com a aplicação que usa o pacote,
        // já que os Correios (ECT) podem atribuir faixas novas depois desta versão.
        return strlen($digits) === 8 ? null : ReasonCode::WrongLength;
    }

    /** Máscara canônica do CEP: 00000-000. */
    protected function mask(string $stripped): string
    {
        return preg_replace('/^(\d{5})(\d{3})$/', '$1-$2', $stripped) ?? $stripped;
    }
}
