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
 * Lê, valida e monta o PIX copia e cola: o texto do BR Code (EMV QRCPS Merchant-Presented
 * Mode, como o Banco Central o adota para o PIX) que o pagador cola no app do banco.
 *
 * A validação confere a estrutura (objetos de ID, tamanho e valor, 00 primeiro e 63 por
 * último, nenhum objeto repetido), os objetos obrigatórios, o Merchant Account Information
 * do PIX (GUI `br.gov.bcb.pix` com uma chave ou uma URL), o tamanho e o conteúdo de cada
 * objeto conhecido, a chave PIX (pelo capibr/pix) e o CRC16. Funciona offline: não busca o
 * payload de um código dinâmico nem consulta a chave no DICT.
 *
 * Use como objeto (`(new PixCopiaECola($value))->validate()`, com listas de permissão e de
 * bloqueio) ou pelos atalhos estáticos, que espelham os auxiliares do TypeScript:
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
    /** O GUI do arranjo PIX num template de Merchant Account Information. */
    private const GUI = 'br.gov.bcb.pix';

    /**
     * Objetos raiz que todo BR Code PIX traz além de 00 (primeiro), 63 (último) e o MAI do PIX
     * (IDs como inteiros).
     */
    private const MANDATORY = [52, 53, 58, 59, 60, 62];

    /** Tamanho máximo de cada objeto raiz, por ID (tabelas do EMV QRCPS e do Manual do BR Code). */
    private const ROOT_MAX = [54 => 13, 59 => 25, 60 => 15];

    /** Tamanho fixo de cada objeto raiz que tem um, por ID. */
    private const ROOT_FIXED = [0 => 2, 1 => 2, 52 => 4, 53 => 3, 58 => 2, 63 => 4];

    /** Valida $value; meta->type é 'static' ou 'dynamic' e meta->keyType é o tipo da chave. */
    public static function validateValue(string $value): ValidationResult
    {
        return (new self($value))->validate();
    }

    /** True quando $value é um PIX copia e cola (BR Code) válido. */
    public static function isValidValue(string $value): bool
    {
        return (new self($value))->isValid();
    }

    /** O BR Code não tem máscara: devolve o código sem os espaços em branco das pontas. */
    public static function formatValue(string $value): string
    {
        return (new self($value))->format();
    }

    /** Remove os espaços em branco das pontas; o código em si fica como foi digitado. */
    public static function stripValue(string $value): string
    {
        return (new self($value))->strip();
    }

    /** Os campos de um BR Code válido (chave, valor, recebedor, txid e os demais), ou null. */
    public static function parseValue(string $value): ?PixCopiaEColaInfo
    {
        return (new self($value))->parse();
    }

    /**
     * Monta um BR Code estático (PIX copia e cola) a partir dos campos.
     *
     * @param string $key A chave PIX (CPF, CNPJ, e-mail, telefone em E.164 ou chave aleatória).
     * @param string $merchantName O nome do recebedor, de 1 a 25 caracteres.
     * @param string $merchantCity A cidade do recebedor, de 1 a 15 caracteres.
     * @param int|null $amountInCents O valor em centavos (positivo); null deixa o pagador digitá-lo.
     * @param string $txid O identificador da transação: de 1 a 25 letras e dígitos, ou '***' (sem id).
     * @param string|null $additionalInfo Texto livre mostrado ao pagador (campo 26-02).
     * @param string|null $postalCode O CEP do recebedor (campo 61).
     * @param string $merchantCategoryCode Merchant Category Code, 4 dígitos ('0000' quando não informado).
     * @param bool $unique Quando true, escreve o campo 01 como '12': o código paga uma única vez.
     *
     * @throws \InvalidArgumentException Quando um campo não cabe no BR Code: um valor que não é
     *                                   inteiro positivo de centavos, um campo com mais de 99
     *                                   caracteres ou um código que não validaria.
     */
    public static function build(
        string $key,
        string $merchantName,
        string $merchantCity,
        ?int $amountInCents = null,
        string $txid = '***',
        ?string $additionalInfo = null,
        ?string $postalCode = null,
        string $merchantCategoryCode = '0000',
        bool $unique = false,
    ): string {
        if ($amountInCents !== null && $amountInCents < 1) {
            throw new \InvalidArgumentException('amountInCents must be a positive integer');
        }
        $mai = self::tlv('00', self::GUI)
            . self::tlv('01', $key)
            . ($additionalInfo === null ? '' : self::tlv('02', $additionalInfo));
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
     * Gera um BR Code estático válido para dados de teste: uma chave gerada do tipo informado
     * (chave aleatória por padrão), um recebedor fictício, um valor e um txid sorteados.
     *
     * @param string $keyType Um de 'cpf', 'cnpj', 'email', 'phone' ou 'evp'.
     *
     * @throws \InvalidArgumentException Quando $keyType não é um dos cinco tipos de chave.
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

    /**
     * Os campos lidos de um código válido, ou null. As listas de permissão e de bloqueio não
     * são consultadas.
     */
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
            additionalInfo: $mai[2] ?? null,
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
     * O BR Code é texto: o valor fica como foi digitado, sem os espaços em branco das pontas
     * que trim() remove (espaço, tabulação, quebra de linha, retorno de carro, NUL e tabulação
     * vertical). O lado TypeScript remove os mesmos caracteres.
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

        // Os limites da chave (77), do additionalInfo (72) e da URL (77) no manual dispensam uma
        // verificação própria: são o que o template de 99 caracteres deixa ao lado do GUI de 14.
        if (
            self::badLength($root, self::ROOT_FIXED, self::ROOT_MAX)
            || self::badLength($mai, [3 => 8], [])
            || self::badLength($additional, [], [5 => 25])
        ) {
            return ReasonCode::WrongLength;
        }

        // Uma URL ausente vale '' (uma presente tem ao menos 1 caractere), um fss ausente vale ''
        // e um txid ausente vale '***' (sem identificador), para que cada verificação abaixo
        // leia um só valor.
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

    /** Se o código é estático ou dinâmico, e o tipo da chave PIX dele. */
    protected function extractMeta(string $normalized): DocumentMeta
    {
        /** @var PixCopiaEColaInfo $info */
        $info = $this->parse();

        return new DocumentMeta(type: $info->type, keyType: $info->keyType);
    }

    /**
     * Divide o código em objetos e acha o template do PIX. Null quando o texto não é UTF-8,
     * não se divide em objetos, repete um objeto raiz, não começa com 00 ou não termina com 63,
     * falta um objeto obrigatório, tem um template que não se divide ou não tem template do PIX.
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
     * Divide $value em objetos de ID, tamanho e valor (EMV TLV): um ID de dois dígitos, um
     * tamanho de dois dígitos de 01 a 99 contado em caracteres, depois o valor. Null quando não
     * se divide ou não é UTF-8. Os IDs voltam como inteiros (00 é 0), já que o PHP indexa o
     * array por eles.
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
            // No máximo 4 caracteres: o ID e o tamanho, todos dígitos.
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
     * Os objetos indexados por ID (o último vence quando um ID se repete).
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
     * True quando um objeto presente em $objects desrespeita seu tamanho em $fixed ou $max.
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
     * Os caracteres (code points Unicode) de $value; vazio quando não é UTF-8.
     *
     * @return list<string>
     */
    private static function chars(string $value): array
    {
        $chars = preg_split('//u', $value, -1, PREG_SPLIT_NO_EMPTY);

        return $chars === false ? [] : $chars;
    }

    /** Um objeto de dados escrito como ID, tamanho de dois dígitos e valor. */
    private static function tlv(string $id, string $value): string
    {
        $length = count(self::chars($value));
        if ($length < 1 || $length > 99) {
            throw new \InvalidArgumentException("Field {$id} must have 1 to 99 characters");
        }

        return $id . str_pad((string) $length, 2, '0', STR_PAD_LEFT) . $value;
    }

    /**
     * CRC16-CCITT-FALSE (polinômio 0x1021, valor inicial 0xFFFF) sobre os bytes de $text,
     * como 4 dígitos hexadecimais maiúsculos.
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
