<?php

declare(strict_types=1);

namespace Capibr\Boleto;

use Capibr\Core\Contracts\AbstractValidatableDocument;
use Capibr\Core\Contracts\DocumentMeta;
use Capibr\Core\Contracts\ReasonCode;
use Capibr\Core\Contracts\ValidationResult;
use Capibr\Core\Support\Random;

/**
 * Valida, converte e decodifica boletos.
 *
 * Bancário (cobrança bancária, Carta-Circular 2.926 do Banco Central): código de barras de
 * 44 dígitos ou linha digitável de 47 dígitos, com o código da moeda 9 (real) ou 0 (outra
 * moeda) na posição 4, três dígitos verificadores de campo de módulo 10 e um dígito
 * verificador geral de módulo 11. Arrecadação (layout de arrecadação
 * da FEBRABAN): código de barras de 44 dígitos começando com 8 ou linha digitável de 48
 * dígitos, com dígitos verificadores de módulo 10 ou 11 conforme o identificador de valor.
 *
 * Use como objeto (`(new Boleto($value))->validate()`, com listas de permissão e de bloqueio)
 * ou pelos atalhos estáticos, que espelham os auxiliares do TypeScript:
 *
 * | PHP                                 | TypeScript                  |
 * | ----------------------------------- | --------------------------- |
 * | `Boleto::validateValue($v)`         | `validate(v)`               |
 * | `Boleto::isValidValue($v)`          | `isValid(v)`                |
 * | `Boleto::formatValue($v)`           | `format(v)`                 |
 * | `Boleto::stripValue($v)`            | `strip(v)`                  |
 * | `Boleto::generate($type, $f)`       | `generate(type, f)`         |
 * | `Boleto::parseValue($v)`            | `parse(v)`                  |
 * | `Boleto::toBarcodeValue($v)`        | `toBarcode(v)`              |
 * | `Boleto::toDigitableLineValue($v)` | `toDigitableLine(v)`       |
 *
 * @api
 */
final class Boleto extends AbstractValidatableDocument
{
    /** Códigos de segmento da arrecadação na FEBRABAN (posição 2) e seus nomes. */
    private const SEGMENTS = [
        '1' => 'Prefeituras',
        '2' => 'Saneamento',
        '3' => 'Energia Elétrica e Gás',
        '4' => 'Telecomunicações',
        '5' => 'Órgãos Governamentais',
        '6' => 'Carnes e Assemelhados ou demais',
        '7' => 'Multas de trânsito',
        '9' => 'Uso exclusivo do banco',
    ];

    /** Os códigos de segmento que a FEBRABAN define (0 e 8 não são definidos). */
    private const SEGMENT_CODES = '12345679';

    /** Identificadores de valor (posição 3): 6 e 7 usam módulo 10; 8 e 9 usam módulo 11. */
    private const VALUE_IDENTIFIERS = '6789';

    /**
     * Os códigos de moeda (posição 4) do bancário na FEBRABAN: 9 é o real e 0 é outra moeda (com
     * o valor em outra moeda, ou sem valor). Os demais dígitos não são definidos.
     */
    private const BANK_CURRENCIES = '90';

    /** Primeiros dígitos que o gerador sorteia para o código do banco: todos menos o 8, da arrecadação. */
    private const BANK_FIRST_DIGITS = '012345679';

    /** Valida $value e devolve o resultado completo; meta->type traz a família do boleto. */
    public static function validateValue(string $value): ValidationResult
    {
        return (new self($value))->validate();
    }

    /** True quando $value é um boleto válido: código de barras (44 dígitos) ou linha (47 ou 48). */
    public static function isValidValue(string $value): bool
    {
        return (new self($value))->isValid();
    }

    /** Aplica a máscara da linha digitável (47 ou 48 dígitos); o código de barras volta sem máscara. */
    public static function formatValue(string $value): string
    {
        return (new self($value))->format();
    }

    /** Remove tudo o que não é dígito. */
    public static function stripValue(string $value): string
    {
        return (new self($value))->strip();
    }

    /** Decodifica um boleto válido (tipo, barras, linha, banco, vencimento, valor, segmento), ou null. */
    public static function parseValue(string $value): ?BoletoInfo
    {
        return (new self($value))->parse();
    }

    /** O código de barras de 44 dígitos de um boleto válido, ou null. */
    public static function toBarcodeValue(string $value): ?string
    {
        return (new self($value))->toBarcode();
    }

    /** A linha digitável (só dígitos) de um boleto válido, ou null. */
    public static function toDigitableLineValue(string $value): ?string
    {
        return (new self($value))->toDigitableLine();
    }

    /**
     * Gera um boleto válido e devolve a linha digitável dele.
     *
     * @param string $type 'bank' (47 dígitos, o padrão) ou 'collection' (48 dígitos).
     * @param bool $formatted Quando true, devolve a linha com os separadores.
     *
     * @throws \InvalidArgumentException Quando $type não é 'bank' nem 'collection'.
     */
    public static function generate(string $type = 'bank', bool $formatted = false): string
    {
        if ($type === 'bank') {
            $bank = self::BANK_FIRST_DIGITS[Random::randomInt(0, strlen(self::BANK_FIRST_DIGITS) - 1)];
            $rest = Random::randomDigits(3, $bank) . '9';
            $tail = Random::randomInt(1000, 9999) . Random::randomDigits(35);
            $barcode = $rest . self::mod11Bank($rest . $tail) . $tail;
        } elseif ($type === 'collection') {
            $head = '8'
                . self::SEGMENT_CODES[Random::randomInt(0, strlen(self::SEGMENT_CODES) - 1)]
                . self::VALUE_IDENTIFIERS[Random::randomInt(0, strlen(self::VALUE_IDENTIFIERS) - 1)];
            $tail = Random::randomDigits(40);
            $barcode = $head . self::collectionCheckDigit($head . $tail) . $tail;
        } else {
            throw new \InvalidArgumentException("Unknown boleto type: {$type}");
        }
        $line = self::lineOf($barcode);

        return $formatted ? (new self($line))->format() : $line;
    }

    /**
     * Decodifica o boleto: tipo, código de barras, linha digitável, banco, vencimento, valor e
     * segmento. Devolve null quando o valor não é um boleto válido. As listas de permissão e de
     * bloqueio não são consultadas: isto lê o próprio número.
     */
    public function parse(): ?BoletoInfo
    {
        if ($this->doValidate() !== null) {
            return null;
        }
        $barcode = self::barcodeOf($this->sanitize($this->raw));
        $line = self::lineOf($barcode);

        if ($barcode[0] === '8') {
            $identifier = (int) $barcode[2];

            return new BoletoInfo(
                type: 'collection',
                barcode: $barcode,
                digitableLine: $line,
                bankCode: null,
                currencyCode: null,
                dueFactor: null,
                dueDate: null,
                amountInCents: $identifier % 2 === 0 ? (int) substr($barcode, 4, 11) : null,
                segment: (int) $barcode[1],
                segmentName: self::SEGMENTS[$barcode[1]],
                valueIdentifier: $identifier,
                freeField: null,
            );
        }

        $dueFactor = (int) substr($barcode, 5, 4);

        return new BoletoInfo(
            type: 'bank',
            barcode: $barcode,
            digitableLine: $line,
            bankCode: substr($barcode, 0, 3),
            currencyCode: $barcode[3],
            dueFactor: $dueFactor,
            dueDate: $dueFactor < 1000
                ? null
                : (new \DateTimeImmutable('2025-02-22', new \DateTimeZone('UTC')))
                    ->modify('+' . ($dueFactor - 1000) . ' days')
                    ->format('Y-m-d'),
            amountInCents: (int) substr($barcode, 9, 10),
            segment: null,
            segmentName: null,
            valueIdentifier: null,
            freeField: substr($barcode, 19),
        );
    }

    /** O código de barras de 44 dígitos, ou null quando o valor não é um boleto válido. */
    public function toBarcode(): ?string
    {
        return $this->parse()?->barcode;
    }

    /** A linha digitável (só dígitos), ou null quando o valor não é um boleto válido. */
    public function toDigitableLine(): ?string
    {
        return $this->parse()?->digitableLine;
    }

    protected function documentName(): string
    {
        return 'boleto';
    }

    protected function doValidate(): ?ReasonCode
    {
        $value = $this->sanitize($this->raw);
        $length = strlen($value);

        if ($length !== 44 && $length !== 47 && $length !== 48) {
            return ReasonCode::WrongLength;
        }
        if (self::typeOf($value) === 'collection') {
            // Uma linha digitável de 47 dígitos é só bancária, e um código de banco nunca usa o 8
            // que identifica a arrecadação, então essa linha não vira código de barras.
            if (
                $length === 47
                || $value[0] !== '8'
                || !str_contains(self::SEGMENT_CODES, $value[1])
                || !str_contains(self::VALUE_IDENTIFIERS, $value[2])
            ) {
                return ReasonCode::InvalidFormat;
            }
            if ($length === 48) {
                for ($i = 0; $i < 48; $i += 12) {
                    if ((string) self::fieldCheckDigit($value, substr($value, $i, 11)) !== $value[$i + 11]) {
                        return ReasonCode::BadCheckDigit;
                    }
                }
            }
        } elseif (!str_contains(self::BANK_CURRENCIES, $value[3])) {
            // A posição 4 do código de barras (e da linha digitável) é o código da moeda.
            return ReasonCode::InvalidFormat;
        } elseif ($length === 47) {
            foreach ([[0, 9], [10, 20], [21, 31]] as [$start, $end]) {
                if ((string) self::mod10(substr($value, $start, $end - $start)) !== $value[$end]) {
                    return ReasonCode::BadCheckDigit;
                }
            }
        }

        return self::generalCheckDigitOk(self::barcodeOf($value)) ? null : ReasonCode::BadCheckDigit;
    }

    /** A família do boleto. */
    protected function extractMeta(string $normalized): DocumentMeta
    {
        return new DocumentMeta(type: self::typeOf($normalized));
    }

    /**
     * Máscaras da linha digitável: `00000.00000 00000.000000 00000.000000 0 00000000000000`
     * (bancário, 47 dígitos) e `00000000000-0 00000000000-0 00000000000-0 00000000000-0`
     * (arrecadação, 48 dígitos). O código de barras (44 dígitos) não tem máscara.
     */
    protected function mask(string $stripped): string
    {
        $bank = preg_replace(
            '/^(\d{5})(\d{5})(\d{5})(\d{6})(\d{5})(\d{6})(\d)(\d{14})$/',
            '$1.$2 $3.$4 $5.$6 $7 $8',
            $stripped,
        ) ?? $stripped;

        return preg_replace(
            '/^(\d{11})(\d)(\d{11})(\d)(\d{11})(\d)(\d{11})(\d)$/',
            '$1-$2 $3-$4 $5-$6 $7-$8',
            $bank,
        ) ?? $bank;
    }

    /**
     * A família do boleto: um valor que começa com 8 (o identificador de produto da
     * arrecadação na FEBRABAN) ou tem 48 dígitos é arrecadação; qualquer outro é bancário.
     *
     * @return 'bank'|'collection'
     */
    private static function typeOf(string $value): string
    {
        return $value[0] === '8' || strlen($value) === 48 ? 'collection' : 'bank';
    }

    /**
     * Dígito verificador de módulo 10: pesos 2, 1, 2, 1, ... a partir do dígito mais à
     * direita, os algarismos de cada produto somados e 10 menos o resto da soma por 10
     * (0 quando o resto é 0).
     */
    private static function mod10(string $digits): int
    {
        $sum = 0;
        for ($i = strlen($digits) - 1, $w = 2; $i >= 0; $i--, $w = 3 - $w) {
            $product = (ord($digits[$i]) - 48) * $w;
            $sum += $product > 9 ? $product - 9 : $product;
        }
        $rest = $sum % 10;

        return $rest === 0 ? 0 : 10 - $rest;
    }

    /** Soma ponderada do módulo 11: pesos 2, 3, ..., 9 do dígito mais à direita, recomeçando em 2. */
    private static function sum11(string $digits): int
    {
        $sum = 0;
        for ($i = strlen($digits) - 1, $w = 2; $i >= 0; $i--, $w = $w === 9 ? 2 : $w + 1) {
            $sum += (ord($digits[$i]) - 48) * $w;
        }

        return $sum % 11;
    }

    /** Módulo 11 da arrecadação: 11 menos o resto; 0 quando o resto é 0 ou 1. */
    private static function mod11Collection(string $digits): int
    {
        $rest = self::sum11($digits);

        return $rest < 2 ? 0 : 11 - $rest;
    }

    /** Módulo 11 do bancário (verificador geral): 11 menos o resto; 1 quando isso dá 0, 10 ou 11. */
    private static function mod11Bank(string $digits): int
    {
        $rest = self::sum11($digits);

        return $rest < 2 ? 1 : 11 - $rest;
    }

    /** Módulo 10 para os identificadores de valor 6 e 7; módulo 11 para 8 e 9. */
    private static function fieldCheckDigit(string $value, string $field): int
    {
        return $value[2] === '6' || $value[2] === '7' ? self::mod10($field) : self::mod11Collection($field);
    }

    /** O dígito verificador geral de um código de barras de arrecadação, sobre os outros 43 dígitos. */
    private static function collectionCheckDigit(string $digits): int
    {
        return self::fieldCheckDigit($digits, $digits);
    }

    /** Se o dígito verificador geral de um código de barras de 44 dígitos confere. */
    private static function generalCheckDigitOk(string $barcode): bool
    {
        if ($barcode[0] === '8') {
            $rest = substr($barcode, 0, 3) . substr($barcode, 4);

            return (string) self::collectionCheckDigit($rest) === $barcode[3];
        }

        return (string) self::mod11Bank(substr($barcode, 0, 4) . substr($barcode, 5)) === $barcode[4];
    }

    /** O código de barras de 44 dígitos de um código de barras ou de uma linha digitável (47 ou 48). */
    private static function barcodeOf(string $value): string
    {
        if (strlen($value) === 47) {
            return substr($value, 0, 4) . substr($value, 32) . substr($value, 4, 5)
                . substr($value, 10, 10) . substr($value, 21, 10);
        }
        if (strlen($value) === 48) {
            return substr($value, 0, 11) . substr($value, 12, 11) . substr($value, 24, 11) . substr($value, 36, 11);
        }

        return $value;
    }

    /** A linha digitável (só dígitos) de um código de barras válido de 44 dígitos. */
    private static function lineOf(string $barcode): string
    {
        if ($barcode[0] === '8') {
            $line = '';
            for ($i = 0; $i < 44; $i += 11) {
                $field = substr($barcode, $i, 11);
                $line .= $field . self::fieldCheckDigit($barcode, $field);
            }

            return $line;
        }
        $field1 = substr($barcode, 0, 4) . substr($barcode, 19, 5);
        $field2 = substr($barcode, 24, 10);
        $field3 = substr($barcode, 34);

        return $field1 . self::mod10($field1) . $field2 . self::mod10($field2) . $field3 . self::mod10($field3)
            . substr($barcode, 4, 15);
    }
}
