<?php

declare(strict_types=1);

namespace Capibr\PixCopiaECola;

use Capibr\Core\Contracts\AbstractValidatableDocument;
use Capibr\Core\Contracts\DocumentMeta;
use Capibr\Core\Contracts\ReasonCode;
use Capibr\Core\Contracts\ValidationResult;
use Capibr\Core\Support\Random;
use Capibr\Pix\Pix;

/**
 * Reads, validates and builds the PIX copia e cola: the BR Code text (EMV QRCPS
 * Merchant-Presented Mode, as the Banco Central adopts it for PIX) that a payer pastes into
 * the bank app.
 *
 * Validation checks the structure (ID, length and value objects, 00 first and 63 last, no
 * repeated object), the mandatory objects, the PIX Merchant Account Information (GUI
 * `br.gov.bcb.pix` with a key or a URL), the length and the content of each known object,
 * the PIX key (through capibr/pix) and the CRC16. It works offline: it does not fetch the
 * payload of a dynamic code or look the key up in the DICT.
 *
 * Use it as an object (`(new PixCopiaECola($value))->validate()`, with allow and deny lists)
 * or through the static shortcuts, which mirror the TypeScript helpers:
 *
 * | PHP                                    | TypeScript             |
 * | -------------------------------------- | ---------------------- |
 * | `PixCopiaECola::validateValue($v)`     | `validate(v)`          |
 * | `PixCopiaECola::isValidValue($v)`      | `isValid(v)`           |
 * | `PixCopiaECola::formatValue($v)`       | `format(v)`            |
 * | `PixCopiaECola::stripValue($v)`        | `strip(v)`             |
 * | `PixCopiaECola::generate($keyType)`    | `generate(keyType)`    |
 * | `PixCopiaECola::parseValue($v)`        | `parse(v)`             |
 * | `PixCopiaECola::build(key: ..., ...)`  | `build({ key, ... })`  |
 *
 * @api
 */
final class PixCopiaECola extends AbstractValidatableDocument
{
    /** The GUI of the PIX arrangement in a Merchant Account Information template. */
    private const GUI = 'br.gov.bcb.pix';

    /** Root objects every PIX BR Code carries besides 00 (first), 63 (last) and the PIX MAI (IDs as integers). */
    private const MANDATORY = [52, 53, 58, 59, 60, 62];

    /** Maximum length of each root object, by ID (EMV QRCPS and Manual do BR Code tables). */
    private const ROOT_MAX = [54 => 13, 59 => 25, 60 => 15];

    /** Fixed length of each root object that has one, by ID. */
    private const ROOT_FIXED = [0 => 2, 1 => 2, 52 => 4, 53 => 3, 58 => 2, 63 => 4];

    /** Validates $value; meta->type is 'static' or 'dynamic' and meta->keyType the key type. */
    public static function validateValue(string $value): ValidationResult
    {
        return (new self($value))->validate();
    }

    /** True when $value is a valid PIX copia e cola (BR Code). */
    public static function isValidValue(string $value): bool
    {
        return (new self($value))->isValid();
    }

    /** The BR Code has no mask: returns the code without the surrounding whitespace. */
    public static function formatValue(string $value): string
    {
        return (new self($value))->format();
    }

    /** Removes the surrounding whitespace; the code itself is kept as typed. */
    public static function stripValue(string $value): string
    {
        return (new self($value))->strip();
    }

    /** The fields of a valid BR Code (key, amount, payee, txid and the others), else null. */
    public static function parseValue(string $value): ?PixCopiaEColaInfo
    {
        return (new self($value))->parse();
    }

    /**
     * Builds a static BR Code (PIX copia e cola) from its fields.
     *
     * @param string $key The PIX key (CPF, CNPJ, e-mail, phone in E.164 or random key).
     * @param string $merchantName The payee's name, 1 to 25 characters.
     * @param string $merchantCity The payee's city, 1 to 15 characters.
     * @param int|null $amountInCents The amount in cents (positive); null lets the payer type it.
     * @param string $txid The transaction id: 1 to 25 letters and digits, or '***' (no id).
     * @param string|null $infoAdicional Free text shown to the payer (field 26-02).
     * @param string|null $postalCode The payee's postal code (field 61).
     * @param string $merchantCategoryCode Merchant Category Code, 4 digits ('0000' when not informed).
     * @param bool $unique When true, writes field 01 as '12': the code pays only once.
     *
     * @throws \InvalidArgumentException When a field does not fit the BR Code: an amount that is
     *                                   not a positive integer of cents, a value longer than 99
     *                                   characters, or a code that would not validate.
     */
    public static function build(
        string $key,
        string $merchantName,
        string $merchantCity,
        ?int $amountInCents = null,
        string $txid = '***',
        ?string $infoAdicional = null,
        ?string $postalCode = null,
        string $merchantCategoryCode = '0000',
        bool $unique = false,
    ): string {
        if ($amountInCents !== null && $amountInCents < 1) {
            throw new \InvalidArgumentException('amountInCents must be a positive integer');
        }
        $mai = self::tlv('00', self::GUI)
            . self::tlv('01', $key)
            . ($infoAdicional === null ? '' : self::tlv('02', $infoAdicional));
        $payload = self::tlv('00', '01')
            . ($unique ? self::tlv('01', '12') : '')
            . self::tlv('26', $mai)
            . self::tlv('52', $merchantCategoryCode)
            . self::tlv('53', '986')
            . ($amountInCents === null
                ? ''
                : self::tlv('54', intdiv($amountInCents, 100) . '.' . str_pad((string) ($amountInCents % 100), 2, '0', STR_PAD_LEFT)))
            . self::tlv('58', 'BR')
            . self::tlv('59', $merchantName)
            . self::tlv('60', $merchantCity)
            . ($postalCode === null ? '' : self::tlv('61', $postalCode))
            . self::tlv('62', self::tlv('05', $txid))
            . '6304';
        $code = $payload . self::crc16($payload);

        $result = (new self($code))->validate();
        if (!$result->valid) {
            throw new \InvalidArgumentException('Invalid BR Code: ' . $result->reason?->value);
        }

        return $code;
    }

    /**
     * Generates a valid static BR Code for test data: a generated key of the given type
     * (a random key by default), a fictitious payee, a random amount and a random txid.
     *
     * @param string $keyType One of 'cpf', 'cnpj', 'email', 'phone' or 'evp'.
     *
     * @throws \InvalidArgumentException When $keyType is not one of the five key types.
     */
    public static function generate(string $keyType = 'evp'): string
    {
        return self::build(
            key: Pix::generate($keyType),
            merchantName: 'FULANO DE TAL',
            merchantCity: 'BRASILIA',
            amountInCents: Random::randomInt(1, 1_000_000),
            txid: 'CAPIBR' . Random::randomDigits(10),
        );
    }

    /** The parsed fields of a valid code, or null. The allow and deny lists are not consulted. */
    public function parse(): ?PixCopiaEColaInfo
    {
        if ($this->doValidate() !== null) {
            return null;
        }
        /** @var array{root: array<int, string>, mai: array<int, string>, additional: array<int, string>} $parsed */
        $parsed = self::structure($this->sanitize($this->raw));
        ['root' => $root, 'mai' => $mai, 'additional' => $additional] = $parsed;
        $key = $mai[1] ?? null;
        $txid = $additional[5] ?? null;

        return new PixCopiaEColaInfo(
            type: array_key_exists(25, $mai) ? 'dynamic' : 'static',
            pointOfInitiationMethod: $root[1] ?? null,
            key: $key,
            keyType: $key === null ? null : Pix::validateValue($key)->meta?->keyType,
            url: $mai[25] ?? null,
            infoAdicional: $mai[2] ?? null,
            fss: $mai[3] ?? null,
            merchantCategoryCode: $root[52],
            transactionCurrency: $root[53],
            amount: $root[54] ?? null,
            countryCode: $root[58],
            merchantName: $root[59],
            merchantCity: $root[60],
            postalCode: $root[61] ?? null,
            txid: $txid === '***' ? null : $txid,
            crc: $root[63],
        );
    }

    protected function documentName(): string
    {
        return 'pix-copia-e-cola';
    }

    /**
     * The BR Code is text: the value is kept as typed, without the surrounding whitespace
     * that trim() removes (space, tab, line feed, carriage return, NUL and vertical tab).
     * The TypeScript side trims the same characters.
     */
    protected function sanitize(string $value): string
    {
        return trim($value);
    }

    protected function doValidate(): ?ReasonCode
    {
        $value = $this->sanitize($this->raw);
        $parsed = self::structure($value);
        if ($parsed === null) {
            return ReasonCode::InvalidFormat;
        }
        ['root' => $root, 'mai' => $mai, 'additional' => $additional] = $parsed;

        // The key (77), infoAdicional (72) and URL (77) limits of the manual need no check of
        // their own: they are what the 99-character template leaves next to the 14-character GUI.
        if (
            self::badLength($root, self::ROOT_FIXED, self::ROOT_MAX)
            || self::badLength($mai, [3 => 8], [])
            || self::badLength($additional, [], [5 => 25])
        ) {
            return ReasonCode::WrongLength;
        }

        // An absent URL reads as '' (a present one has at least 1 character), an absent fss
        // as '' and an absent txid as '***' (no id), so that each check below reads one value.
        $key = $mai[1] ?? null;
        $url = $mai[25] ?? '';
        $amount = $root[54] ?? null;
        if (
            $root[0] !== '01'
            || (isset($root[1]) && $root[1] !== '11' && $root[1] !== '12')
            || preg_match('/\D/', $root[52]) === 1
            || $root[53] !== '986'
            || ($amount !== null && !(preg_match('/^(\d+\.?\d*|\.\d+)$/D', $amount) === 1 && preg_match('/[1-9]/', $amount) === 1))
            || $root[58] !== 'BR'
            || preg_match('/[^0-9A-Fa-f]/', $root[63]) === 1
            || ($key === null && $url === '')
            || preg_match('/^https?:\/\//i', $url) === 1
            || preg_match('/\D/', $mai[3] ?? '') === 1
            || preg_match('/^(\*\*\*|[A-Za-z0-9]+)$/D', $additional[5] ?? '***') !== 1
        ) {
            return ReasonCode::InvalidFormat;
        }
        if ($key !== null) {
            $result = Pix::validateValue($key);
            if (!$result->valid) {
                return $result->reason;
            }
            if ($result->normalized !== $key) {
                return ReasonCode::InvalidFormat;
            }
        }

        return self::crc16(substr($value, 0, -4)) === strtoupper($root[63]) ? null : ReasonCode::BadCheckDigit;
    }

    /** Whether the code is static or dynamic, and the type of its PIX key. */
    protected function extractMeta(string $normalized): DocumentMeta
    {
        /** @var PixCopiaEColaInfo $info */
        $info = $this->parse();

        return new DocumentMeta(type: $info->type, keyType: $info->keyType);
    }

    /**
     * Splits the code into its objects and finds the PIX template. Null when the text is not
     * UTF-8, does not split into objects, repeats a root object, does not start with 00 or end
     * with 63, lacks a mandatory object, has a template that does not split, or has no PIX
     * template.
     *
     * @return array{root: array<int, string>, mai: array<int, string>, additional: array<int, string>}|null
     */
    private static function structure(string $value): ?array
    {
        $objects = self::parseTlv($value);
        if ($objects === null) {
            return null;
        }
        $root = self::toMap($objects);
        $ids = array_column($objects, 0);
        if (
            $objects === []
            || count($root) !== count($objects)
            || $ids[0] !== 0
            || $ids[count($ids) - 1] !== 63
            || array_diff(self::MANDATORY, $ids) !== []
        ) {
            return null;
        }
        $additional = self::parseTlv($root[62]);
        $mai = null;
        foreach ($objects as [$id, $content]) {
            if ($id >= 26 && $id <= 51) {
                $template = self::parseTlv($content);
                if ($template === null) {
                    return null;
                }
                $sub = self::toMap($template);
                if ($mai === null && isset($sub[0]) && strtolower($sub[0]) === self::GUI) {
                    $mai = $sub;
                }
            }
        }
        if ($additional === null || $mai === null) {
            return null;
        }

        return ['root' => $root, 'mai' => $mai, 'additional' => self::toMap($additional)];
    }

    /**
     * Splits $value into ID, length and value objects (EMV TLV): a two-digit ID, a two-digit
     * length from 01 to 99 counted in characters, then the value. Null when it does not split
     * or is not UTF-8. The IDs come back as integers (00 is 0), as PHP keys an array by them.
     *
     * @return list<array{0: int, 1: string}>|null
     */
    private static function parseTlv(string $value): ?array
    {
        if (preg_match('//u', $value) !== 1) {
            return null;
        }
        $chars = self::chars($value);
        $objects = [];
        $i = 0;
        $count = count($chars);
        while ($i < $count) {
            // At most 4 characters: the ID and the length, all digits.
            $head = implode('', array_slice($chars, $i, 4));
            $length = (int) substr($head, 2);
            if (preg_match('/\d{4}/', $head) !== 1 || $length === 0 || $i + 4 + $length > $count) {
                return null;
            }
            $objects[] = [(int) substr($head, 0, 2), implode('', array_slice($chars, $i + 4, $length))];
            $i += 4 + $length;
        }

        return $objects;
    }

    /**
     * The objects keyed by ID (the last one wins when an ID repeats).
     *
     * @param list<array{0: int, 1: string}> $objects
     * @return array<int, string>
     */
    private static function toMap(array $objects): array
    {
        $map = [];
        foreach ($objects as [$id, $content]) {
            $map[$id] = $content;
        }

        return $map;
    }

    /**
     * True when an object present in $objects breaks its length in $fixed or $max.
     *
     * @param array<int, string> $objects
     * @param array<int, int> $fixed
     * @param array<int, int> $max
     */
    private static function badLength(array $objects, array $fixed, array $max): bool
    {
        foreach ($objects as $id => $content) {
            $length = count(self::chars($content));
            if ((isset($fixed[$id]) && $length !== $fixed[$id]) || (isset($max[$id]) && $length > $max[$id])) {
                return true;
            }
        }

        return false;
    }

    /**
     * The characters (Unicode code points) of $value; empty when it is not UTF-8.
     *
     * @return list<string>
     */
    private static function chars(string $value): array
    {
        $chars = preg_split('//u', $value, -1, PREG_SPLIT_NO_EMPTY);

        return $chars === false ? [] : $chars;
    }

    /** One data object written as ID, two-digit length and value. */
    private static function tlv(string $id, string $value): string
    {
        $length = count(self::chars($value));
        if ($length < 1 || $length > 99) {
            throw new \InvalidArgumentException("Field {$id} must have 1 to 99 characters");
        }

        return $id . str_pad((string) $length, 2, '0', STR_PAD_LEFT) . $value;
    }

    /**
     * CRC16-CCITT-FALSE (polynomial 0x1021, initial value 0xFFFF) over the bytes of $text,
     * as 4 upper-case hexadecimal digits.
     */
    private static function crc16(string $text): string
    {
        $crc = 0xFFFF;
        $length = strlen($text);
        for ($i = 0; $i < $length; $i++) {
            $crc ^= ord($text[$i]) << 8;
            for ($bit = 0; $bit < 8; $bit++) {
                $crc = ($crc & 0x8000) !== 0 ? (($crc << 1) ^ 0x1021) & 0xFFFF : ($crc << 1) & 0xFFFF;
            }
        }

        return strtoupper(str_pad(dechex($crc), 4, '0', STR_PAD_LEFT));
    }
}
