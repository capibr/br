package io.github.capibr.pix;

import io.github.capibr.cnpj.Cnpj;
import io.github.capibr.core.AbstractValidatableDocument;
import io.github.capibr.core.DocumentMeta;
import io.github.capibr.core.RandomSource;
import io.github.capibr.core.ReasonCode;
import io.github.capibr.core.ValidationResult;
import io.github.capibr.cpf.Cpf;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Valida chaves PIX (DICT do Banco Central), uma composição dos cinco tipos de chave.
 *
 * <p>CPF, CNPJ, e-mail, telefone (E.164) e a chave aleatória (EVP, um UUID). A validação confere só
 * o formato e os dígitos verificadores (as chaves de CPF e CNPJ passam pelos seus próprios
 * validadores); ela não consulta se a chave está registrada no DICT, que é uma consulta online. O
 * tipo detectado fica em {@code meta().keyType()}.
 */
public final class Pix extends AbstractValidatableDocument {
    /**
     * Chave aleatória (EVP): um UUID em grupos hexadecimais 8-4-4-4-12, de qualquer versão, em
     * maiúsculas ou minúsculas.
     */
    private static final Pattern EVP =
            Pattern.compile(
                    "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");

    /**
     * Chave de telefone em E.164: '+', um primeiro dígito diferente de zero, de 3 a 15 dígitos no
     * total.
     */
    private static final Pattern PHONE = Pattern.compile("\\+[1-9][0-9]{2,14}");

    /**
     * Formato pragmático de e-mail: algo, '@', algo, '.', algo, sem '@' nem espaço em branco ASCII
     * nas partes. A classe é escrita por extenso ({@code \s} casa espaços Unicode em algumas
     * linguagens e só os ASCII em outras), e a tabulação vertical é escrita {@code \x0B}: num
     * padrão de Java, {@code \v} é a classe inteira de espaços verticais.
     */
    private static final Pattern EMAIL =
            Pattern.compile(
                    "[^@\\t\\n\\x0B\\f\\r ]+@[^@\\t\\n\\x0B\\f\\r ]+\\.[^@\\t\\n\\x0B\\f\\r ]+");

    private static final Pattern CPF_DIGITS = Pattern.compile("[0-9]{11}");

    private static final Pattern CNPJ_DIGITS = Pattern.compile("[0-9]{14}");

    /** O DICT limita uma chave de e-mail a 77 caracteres (contados em bytes UTF-8). */
    private static final int EMAIL_MAX_LENGTH = 77;

    /**
     * O que o trim() de PHP remove: espaço, tabulação, quebra de linha, retorno de carro, NUL e
     * tabulação vertical.
     */
    private static final String TRIMMED = " \t\n\r\0\u000B";

    /**
     * Os 67 códigos de área (DDD) que a Anatel atribui no Brasil, usados pelo gerador de telefone.
     */
    private static final List<String> DDDS =
            List.of(
                    "11", "12", "13", "14", "15", "16", "17", "18", "19", "21", "22", "24", "27",
                    "28", "31", "32", "33", "34", "35", "37", "38", "41", "42", "43", "44", "45",
                    "46", "47", "48", "49", "51", "53", "54", "55", "61", "62", "63", "64", "65",
                    "66", "67", "68", "69", "71", "73", "74", "75", "77", "79", "81", "82", "83",
                    "84", "85", "86", "87", "88", "89", "91", "92", "93", "94", "95", "96", "97",
                    "98", "99");

    private static final String HEX = "0123456789abcdef";

    /**
     * Recebe uma chave a validar.
     *
     * @param value a chave como digitada; {@code null} é informado como {@code invalid_format}
     */
    public Pix(String value) {
        super(value);
    }

    /**
     * Verdadeiro quando {@code value} é uma chave PIX válida de qualquer um dos cinco tipos.
     *
     * @param value a chave como digitada
     * @return se é válida
     */
    public static boolean isValid(String value) {
        return new Pix(value).isValid();
    }

    /**
     * Valida {@code value} e devolve o resultado completo; {@code meta().keyType()} traz o tipo da
     * chave.
     *
     * @param value a chave como digitada
     * @return o resultado
     */
    public static ValidationResult validate(String value) {
        return new Pix(value).validate();
    }

    /**
     * Chaves PIX não têm máscara: devolve a chave sem os espaços em branco das pontas.
     *
     * @param value a chave como digitada
     * @return a chave aparada
     */
    public static String format(String value) {
        return new Pix(value).format();
    }

    /**
     * Remove os espaços em branco das pontas; a chave em si é mantida como digitada.
     *
     * @param value a chave como digitada
     * @return a chave aparada
     */
    public static String strip(String value) {
        return new Pix(value).strip();
    }

    /**
     * Gera uma chave aleatória (EVP) válida, em minúsculas.
     *
     * @return um UUID versão 4 que passa em {@link #validate(String)}
     */
    public static String generate() {
        return generate(PixKeyType.EVP);
    }

    /**
     * Gera uma chave PIX válida do tipo pedido, para dados de teste: nenhuma delas está registrada
     * no DICT. As chaves de CPF e CNPJ vêm sem máscara; o e-mail usa o domínio reservado {@code
     * example.com}; o telefone é um celular brasileiro em E.164 ({@code +55}, um código de área
     * real e 9 dígitos começando por 9).
     *
     * @param type o tipo da chave
     * @return uma chave que passa em {@link #validate(String)} como esse tipo
     * @throws IllegalArgumentException quando {@code type} é {@code null}
     */
    public static String generate(PixKeyType type) {
        if (type == PixKeyType.CPF) {
            return Cpf.generate();
        }
        if (type == PixKeyType.CNPJ) {
            return Cnpj.generate();
        }
        if (type == PixKeyType.EMAIL) {
            return "pix" + RandomSource.randomDigits(8) + "@example.com";
        }
        if (type == PixKeyType.PHONE) {
            return "+55"
                    + DDDS.get(RandomSource.randomInt(0, DDDS.size() - 1))
                    + "9"
                    + RandomSource.randomDigits(8);
        }
        if (type == PixKeyType.EVP) {
            return randomUuid();
        }
        throw new IllegalArgumentException("Unknown PIX key type: null");
    }

    @Override
    public Pix denyList(Iterable<String> values) {
        super.denyList(values);
        return this;
    }

    @Override
    public Pix denyList(String... values) {
        super.denyList(values);
        return this;
    }

    @Override
    public Pix allowList(Iterable<String> values) {
        super.allowList(values);
        return this;
    }

    @Override
    public Pix allowList(String... values) {
        super.allowList(values);
        return this;
    }

    @Override
    protected String documentName() {
        return "pix";
    }

    /**
     * Remove das pontas os caracteres que o trim() de PHP remove, e nada mais. As chaves PIX não
     * são só dígitos: o valor é mantido como digitado, para que toda linguagem apare do mesmo
     * jeito.
     */
    @Override
    protected String sanitize(String value) {
        int start = 0;
        int end = value.length();
        while (start < end && TRIMMED.indexOf(value.charAt(start)) >= 0) {
            start++;
        }
        while (end > start && TRIMMED.indexOf(value.charAt(end - 1)) >= 0) {
            end--;
        }
        return value.substring(start, end);
    }

    @Override
    protected Optional<ReasonCode> doValidate() {
        String value = strip();
        PixKeyType type = detectType(value);
        if (type == null) {
            return Optional.of(ReasonCode.INVALID_FORMAT);
        }
        boolean checksum =
                type == PixKeyType.CPF
                        ? Cpf.isValid(value)
                        : type != PixKeyType.CNPJ || Cnpj.isValid(value);
        return checksum ? Optional.empty() : Optional.of(ReasonCode.BAD_CHECK_DIGIT);
    }

    /** O tipo de chave detectado. */
    @Override
    protected DocumentMeta extractMeta(String normalized) {
        return DocumentMeta.builder().keyType(detectType(normalized).code()).build();
    }

    /**
     * Classifica a chave pelo formato, ou {@code null} quando ela não se encaixa em nenhum. A ordem
     * importa: '+' e '@' não deixam dúvida; o UUID é verificado antes dos tamanhos só de dígitos do
     * CPF (11) e do CNPJ (14).
     */
    private static PixKeyType detectType(String value) {
        if (value.startsWith("+")) {
            return PHONE.matcher(value).matches() ? PixKeyType.PHONE : null;
        }
        if (value.contains("@")) {
            // Contado em bytes UTF-8, como fazem o strlen() de PHP e o TextEncoder de TypeScript
            // (um surrogate sozinho conta 3, como o U+FFFD do TextEncoder).
            return utf8Length(value) <= EMAIL_MAX_LENGTH && EMAIL.matcher(value).matches()
                    ? PixKeyType.EMAIL
                    : null;
        }
        if (EVP.matcher(value).matches()) {
            return PixKeyType.EVP;
        }
        if (CPF_DIGITS.matcher(value).matches()) {
            return PixKeyType.CPF;
        }
        return CNPJ_DIGITS.matcher(value).matches() ? PixKeyType.CNPJ : null;
    }

    /**
     * Um UUID versão 4 sorteado, em minúsculas (a variante é sorteada primeiro, como em
     * TypeScript).
     */
    private static String randomUuid() {
        char variant = "89ab".charAt(RandomSource.randomInt(0, 3));
        return hex(8) + "-" + hex(4) + "-4" + hex(3) + "-" + variant + hex(3) + "-" + hex(12);
    }

    /** {@code count} dígitos hexadecimais sorteados, em minúsculas. */
    private static String hex(int count) {
        StringBuilder out = new StringBuilder(count);
        for (int i = 0; i < count; i++) {
            out.append(HEX.charAt(RandomSource.randomInt(0, 15)));
        }
        return out.toString();
    }

    /**
     * Tamanho de {@code value} em bytes UTF-8, com um surrogate sozinho contado como 3 (o
     * TextEncoder escreve U+FFFD no lugar dele; {@link String#getBytes} escreveria um '?' de 1
     * byte).
     */
    static int utf8Length(String value) {
        int bytes = 0;
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c < 0x80) {
                bytes += 1;
            } else if (c < 0x800) {
                bytes += 2;
            } else if (Character.isHighSurrogate(c)
                    && i + 1 < value.length()
                    && Character.isLowSurrogate(value.charAt(i + 1))) {
                bytes += 4;
                i++;
            } else {
                bytes += 3;
            }
        }
        return bytes;
    }
}
