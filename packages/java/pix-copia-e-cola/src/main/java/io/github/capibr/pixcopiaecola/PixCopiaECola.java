package io.github.capibr.pixcopiaecola;

import io.github.capibr.core.AbstractValidatableDocument;
import io.github.capibr.core.DocumentMeta;
import io.github.capibr.core.RandomSource;
import io.github.capibr.core.ReasonCode;
import io.github.capibr.core.ValidationResult;
import io.github.capibr.pix.Pix;
import io.github.capibr.pix.PixKeyType;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Lê, valida e monta o PIX copia e cola: o texto do BR Code (EMV QRCPS Merchant-Presented Mode,
 * como o Banco Central o adota para o PIX) que o pagador cola no app do banco.
 *
 * <p>A validação confere a estrutura (objetos de ID, tamanho e valor, 00 primeiro e 63 por último,
 * nenhum objeto repetido), os objetos obrigatórios, o Merchant Account Information do PIX (GUI
 * {@code br.gov.bcb.pix} com uma chave ou uma URL), o tamanho e o conteúdo de cada objeto
 * conhecido, a chave PIX (por {@code capibr-pix}) e o CRC16. Funciona offline: não busca o payload
 * de um código dinâmico nem consulta a chave no DICT. Os tamanhos contam caracteres (code points
 * Unicode), como as outras linguagens fazem.
 */
public final class PixCopiaECola extends AbstractValidatableDocument {
    /** O GUI do arranjo PIX num template de Merchant Account Information. */
    private static final String GUI = "br.gov.bcb.pix";

    /**
     * O GUI com as letras ASCII em maiúsculas ou minúsculas: sem {@code UNICODE_CASE}, um padrão de
     * Java compara sem caixa só de A a Z, como as outras linguagens fazem (o I com ponto não vale
     * como i).
     */
    private static final Pattern GUI_ANY_CASE =
            Pattern.compile(Pattern.quote(GUI), Pattern.CASE_INSENSITIVE);

    /**
     * O que o trim() de PHP remove: espaço, tabulação, quebra de linha, retorno de carro, NUL e
     * tabulação vertical.
     */
    private static final String TRIMMED = " \t\n\r\0\u000B";

    /**
     * Objetos raiz que todo BR Code do PIX traz além de 00 (primeiro), 63 (último) e do MAI do PIX.
     */
    private static final List<String> MANDATORY = List.of("52", "53", "58", "59", "60", "62");

    /** Tamanho máximo de cada objeto raiz (tabelas do EMV QRCPS e do Manual do BR Code). */
    private static final Map<String, Integer> ROOT_MAX = Map.of("54", 13, "59", 25, "60", 15);

    /** Tamanho fixo de cada objeto raiz que tem um. */
    private static final Map<String, Integer> ROOT_FIXED =
            Map.of("00", 2, "01", 2, "52", 4, "53", 3, "58", 2, "63", 4);

    /** Tamanho fixo do fss (26-03) no template do PIX. */
    private static final Map<String, Integer> MAI_FIXED = Map.of("03", 8);

    /** Tamanho máximo do txid (62-05) no template de dados adicionais. */
    private static final Map<String, Integer> ADDITIONAL_MAX = Map.of("05", 25);

    /** Um ID e um tamanho: quatro dígitos ASCII. */
    private static final Pattern HEAD = Pattern.compile("[0-9]{4}");

    /** Um caractere que não é dígito ASCII. */
    private static final Pattern NON_DIGIT = Pattern.compile("[^0-9]");

    /** Um valor como o campo 54 o escreve: dígitos com um ponto decimal opcional. */
    private static final Pattern AMOUNT = Pattern.compile("[0-9]+\\.?[0-9]*|\\.[0-9]+");

    /** Um dígito de 1 a 9: um valor acima de zero. */
    private static final Pattern NONZERO = Pattern.compile("[1-9]");

    /** Um caractere que não é dígito hexadecimal ASCII. */
    private static final Pattern NON_HEX = Pattern.compile("[^0-9A-Fa-f]");

    /**
     * O protocolo que a URL do payload não pode trazer, com as letras ASCII em maiúsculas ou
     * minúsculas.
     */
    private static final Pattern URL_PROTOCOL =
            Pattern.compile("https?://", Pattern.CASE_INSENSITIVE);

    /** Um identificador de transação: letras e dígitos, ou {@code ***} (sem identificador). */
    private static final Pattern TXID = Pattern.compile("\\*\\*\\*|[A-Za-z0-9]+");

    /**
     * Recebe um BR Code a validar.
     *
     * @param value o código como colado; {@code null} é informado como {@code invalid_format}
     */
    public PixCopiaECola(String value) {
        super(value);
    }

    /**
     * Verdadeiro quando {@code value} é um PIX copia e cola (BR Code) válido.
     *
     * @param value o código como colado
     * @return se é válido
     */
    public static boolean isValid(String value) {
        return new PixCopiaECola(value).isValid();
    }

    /**
     * Valida {@code value} e devolve o resultado completo; {@code meta().type()} é {@code "static"}
     * ou {@code "dynamic"} e {@code meta().keyType()} é o tipo da chave PIX.
     *
     * @param value o código como colado
     * @return o resultado
     */
    public static ValidationResult validate(String value) {
        return new PixCopiaECola(value).validate();
    }

    /**
     * O BR Code não tem máscara: devolve o código sem os espaços em branco das pontas.
     *
     * @param value o código como colado
     * @return o código aparado
     */
    public static String format(String value) {
        return new PixCopiaECola(value).format();
    }

    /**
     * Remove os espaços em branco das pontas; o código em si é mantido como digitado.
     *
     * @param value o código como colado
     * @return o código aparado
     */
    public static String strip(String value) {
        return new PixCopiaECola(value).strip();
    }

    /**
     * Os campos de um BR Code válido (chave, valor, recebedor, txid e os demais).
     *
     * @param value o código como colado
     * @return os campos, ou vazio quando o valor não é um BR Code válido
     */
    public static Optional<PixCopiaEColaInfo> parse(String value) {
        return new PixCopiaECola(value).parse();
    }

    /**
     * Monta um BR Code estático (PIX copia e cola) a partir dos seus campos.
     *
     * @param options os campos do código
     * @return um código que passa em {@link #validate(String)}
     * @throws IllegalArgumentException quando um campo não cabe no BR Code: um valor que não é
     *     inteiro positivo de centavos, um campo com mais de 99 caracteres ou um código que não
     *     validaria (uma chave inválida, um nome com mais de 25 caracteres, uma cidade com mais de
     *     15, um txid com caracteres que não sejam letras e dígitos e assim por diante)
     */
    public static String build(PixCopiaEColaOptions options) {
        Long amount = options.amountInCents();
        if (amount != null && amount < 1) {
            throw new IllegalArgumentException("amountInCents must be a positive integer");
        }
        String mai =
                tlv("00", GUI)
                        + tlv("01", options.key())
                        + (options.additionalInfo() == null
                                ? ""
                                : tlv("02", options.additionalInfo()));
        String txid = options.txid();
        String category = options.merchantCategoryCode();
        String payload =
                tlv("00", "01")
                        + (options.unique() ? tlv("01", "12") : "")
                        + tlv("26", mai)
                        + tlv("52", category == null ? "0000" : category)
                        + tlv("53", "986")
                        + (amount == null
                                ? ""
                                : tlv("54", amount / 100 + "." + twoDigits(amount % 100)))
                        + tlv("58", "BR")
                        + tlv("59", options.merchantName())
                        + tlv("60", options.merchantCity())
                        + (options.postalCode() == null ? "" : tlv("61", options.postalCode()))
                        + tlv("62", tlv("05", txid == null ? "***" : txid))
                        + "6304";
        String code = payload + crc16(payload);

        ValidationResult result = validate(code);
        if (!result.valid()) {
            throw new IllegalArgumentException("Invalid BR Code: " + result.reason().code());
        }
        return code;
    }

    /**
     * Gera um BR Code estático válido para dados de teste, com uma chave aleatória (EVP).
     *
     * @return um código que passa em {@link #validate(String)}
     */
    public static String generate() {
        return generate(PixKeyType.EVP);
    }

    /**
     * Gera um BR Code estático válido para dados de teste: uma chave gerada do tipo pedido, um
     * recebedor fictício, um valor sorteado e um txid sorteado, nos mesmos sorteios das outras
     * linguagens.
     *
     * @param keyType o tipo da chave
     * @return um código que passa em {@link #validate(String)}
     * @throws IllegalArgumentException quando {@code keyType} é {@code null}
     */
    public static String generate(PixKeyType keyType) {
        return build(
                PixCopiaEColaOptions.of(Pix.generate(keyType), "FULANO DE TAL", "BRASILIA")
                        .withAmountInCents((long) RandomSource.randomInt(1, 1_000_000))
                        .withTxid("CAPIBR" + RandomSource.randomDigits(10)));
    }

    /**
     * Os campos lidos de um código válido. As listas de permissão e de bloqueio não são
     * consultadas.
     *
     * @return os campos, ou vazio quando o valor não é um BR Code válido
     */
    public Optional<PixCopiaEColaInfo> parse() {
        if (doValidate().isPresent()) {
            return Optional.empty();
        }
        Parsed parsed = structure(strip());
        Map<String, String> root = parsed.root();
        Map<String, String> mai = parsed.mai();
        String key = mai.get("01");
        String txid = parsed.additional().get("05");

        return Optional.of(
                new PixCopiaEColaInfo(
                        mai.containsKey("25") ? BrCodeType.DYNAMIC : BrCodeType.STATIC,
                        root.get("01"),
                        key,
                        key == null ? null : keyType(key),
                        mai.get("25"),
                        mai.get("02"),
                        mai.get("03"),
                        root.get("52"),
                        root.get("53"),
                        root.get("54"),
                        root.get("58"),
                        root.get("59"),
                        root.get("60"),
                        root.get("61"),
                        "***".equals(txid) ? null : txid,
                        root.get("63")));
    }

    @Override
    public PixCopiaECola denyList(Iterable<String> values) {
        super.denyList(values);
        return this;
    }

    @Override
    public PixCopiaECola denyList(String... values) {
        super.denyList(values);
        return this;
    }

    @Override
    public PixCopiaECola allowList(Iterable<String> values) {
        super.allowList(values);
        return this;
    }

    @Override
    public PixCopiaECola allowList(String... values) {
        super.allowList(values);
        return this;
    }

    @Override
    protected String documentName() {
        return "pix-copia-e-cola";
    }

    /**
     * Remove das pontas os caracteres que o trim() de PHP remove, e nada mais. O BR Code é texto: o
     * valor é mantido como digitado, para que toda linguagem apare do mesmo jeito.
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
        Parsed parsed = structure(value);
        if (parsed == null) {
            return Optional.of(ReasonCode.INVALID_FORMAT);
        }
        Map<String, String> root = parsed.root();
        Map<String, String> mai = parsed.mai();
        Map<String, String> additional = parsed.additional();

        // Os limites de chave (77), additionalInfo (72) e URL (77) do manual não precisam de
        // verificação própria: são o que o template de 99 caracteres deixa ao lado do GUI de 14
        // caracteres.
        if (badLength(root, ROOT_FIXED, ROOT_MAX)
                || badLength(mai, MAI_FIXED, Map.of())
                || badLength(additional, Map.of(), ADDITIONAL_MAX)) {
            return Optional.of(ReasonCode.WRONG_LENGTH);
        }

        // Uma URL ausente vale "" (uma presente tem ao menos 1 caractere), um fss ausente vale "" e
        // um txid ausente vale "***" (sem identificador), para que cada verificação abaixo leia um
        // só valor.
        String key = mai.get("01");
        String url = mai.getOrDefault("25", "");
        String amount = root.get("54");
        String initiation = root.getOrDefault("01", "11");
        if (!"01".equals(root.get("00"))
                || !("11".equals(initiation) || "12".equals(initiation))
                || NON_DIGIT.matcher(root.get("52")).find()
                || !"986".equals(root.get("53"))
                || (amount != null
                        && !(AMOUNT.matcher(amount).matches() && NONZERO.matcher(amount).find()))
                || !"BR".equals(root.get("58"))
                || NON_HEX.matcher(root.get("63")).find()
                || (key == null && url.isEmpty())
                || URL_PROTOCOL.matcher(url).lookingAt()
                || NON_DIGIT.matcher(mai.getOrDefault("03", "")).find()
                || !TXID.matcher(additional.getOrDefault("05", "***")).matches()) {
            return Optional.of(ReasonCode.INVALID_FORMAT);
        }
        if (key != null) {
            ValidationResult result = Pix.validate(key);
            if (!result.valid()) {
                return Optional.of(result.reason());
            }
            if (!result.normalized().equals(key)) {
                return Optional.of(ReasonCode.INVALID_FORMAT);
            }
        }

        String crc = root.get("63");
        return crc16(value.substring(0, value.length() - 4)).equals(crc.toUpperCase(Locale.ROOT))
                ? Optional.empty()
                : Optional.of(ReasonCode.BAD_CHECK_DIGIT);
    }

    /** Se o código é estático ou dinâmico, e o tipo da sua chave PIX. */
    @Override
    protected DocumentMeta extractMeta(String normalized) {
        PixCopiaEColaInfo info = parse().orElseThrow();
        return DocumentMeta.builder()
                .type(info.type().code())
                .keyType(info.keyType() == null ? null : info.keyType().code())
                .build();
    }

    /** Os objetos lidos de um BR Code bem formado. */
    private record Parsed(
            Map<String, String> root, Map<String, String> mai, Map<String, String> additional) {}

    /** Um objeto de dados: o seu ID de dois dígitos e o seu valor. */
    private record DataObject(String id, String value) {}

    /**
     * Divide o código nos seus objetos e acha o template do PIX. {@code null} quando o texto não é
     * Unicode, não se divide em objetos, repete um objeto raiz, não começa com 00 ou não termina
     * com 63, falta um objeto obrigatório, tem um template que não se divide ou não tem template do
     * PIX.
     */
    private static Parsed structure(String value) {
        // Um surrogate sozinho é uma string de Java que não é texto Unicode (UTF-8 inválido em
        // PHP).
        if (hasLoneSurrogate(value)) {
            return null;
        }
        List<DataObject> objects = parseTlv(value);
        if (objects == null || objects.isEmpty()) {
            return null;
        }
        Map<String, String> root = toMap(objects);
        if (root.size() != objects.size()
                || !"00".equals(objects.get(0).id())
                || !"63".equals(objects.get(objects.size() - 1).id())
                || !root.keySet().containsAll(MANDATORY)) {
            return null;
        }
        List<DataObject> additional = parseTlv(root.get("62"));
        Map<String, String> mai = null;
        for (DataObject object : objects) {
            int id = Integer.parseInt(object.id());
            if (id >= 26 && id <= 51) {
                List<DataObject> template = parseTlv(object.value());
                if (template == null) {
                    return null;
                }
                Map<String, String> sub = toMap(template);
                if (mai == null && GUI_ANY_CASE.matcher(sub.getOrDefault("00", "")).matches()) {
                    mai = sub;
                }
            }
        }
        if (additional == null || mai == null) {
            return null;
        }
        return new Parsed(root, mai, toMap(additional));
    }

    /**
     * Divide {@code value} em objetos de ID, tamanho e valor (TLV do EMV): um ID de dois dígitos,
     * um tamanho de dois dígitos de 01 a 99 contado em caracteres e depois o valor. {@code null}
     * quando não se divide.
     */
    private static List<DataObject> parseTlv(String value) {
        int[] chars = value.codePoints().toArray();
        List<DataObject> objects = new ArrayList<>();
        int i = 0;
        while (i < chars.length) {
            // O ID e o tamanho (4 dígitos), depois ao menos 1 caractere de valor.
            if (i + 5 > chars.length) {
                return null;
            }
            String head = new String(chars, i, 4);
            if (!HEAD.matcher(head).matches()) {
                return null;
            }
            int length = Integer.parseInt(head.substring(2));
            if (length == 0 || i + 4 + length > chars.length) {
                return null;
            }
            objects.add(new DataObject(head.substring(0, 2), new String(chars, i + 4, length)));
            i += 4 + length;
        }
        return objects;
    }

    /** Os objetos por ID; um ID repetido fica com o último valor, como num Map de JavaScript. */
    private static Map<String, String> toMap(List<DataObject> objects) {
        Map<String, String> map = new LinkedHashMap<>();
        for (DataObject object : objects) {
            map.put(object.id(), object.value());
        }
        return map;
    }

    /**
     * Verdadeiro quando um objeto presente em {@code objects} desrespeita o seu tamanho em {@code
     * fixed} ou {@code max}.
     */
    private static boolean badLength(
            Map<String, String> objects, Map<String, Integer> fixed, Map<String, Integer> max) {
        for (Map.Entry<String, String> entry : objects.entrySet()) {
            int length = charLength(entry.getValue());
            Integer exact = fixed.get(entry.getKey());
            Integer most = max.get(entry.getKey());
            if ((exact != null && length != exact) || (most != null && length > most)) {
                return true;
            }
        }
        return false;
    }

    /** Quantidade de caracteres (code points Unicode) de {@code value}. */
    private static int charLength(String value) {
        return value.codePointCount(0, value.length());
    }

    /** Verdadeiro quando {@code value} tem um surrogate que não faz parte de um par. */
    private static boolean hasLoneSurrogate(String value) {
        return value.codePoints()
                .anyMatch(c -> c >= Character.MIN_SURROGATE && c <= Character.MAX_SURROGATE);
    }

    /** Um objeto de dados escrito como ID, tamanho de dois dígitos e valor. */
    private static String tlv(String id, String value) {
        int length = charLength(value);
        if (length < 1 || length > 99) {
            throw new IllegalArgumentException("Field " + id + " must have 1 to 99 characters");
        }
        return id + twoDigits(length) + value;
    }

    /** {@code value} (0 a 99) com dois dígitos. */
    private static String twoDigits(long value) {
        return value < 10 ? "0" + value : String.valueOf(value);
    }

    /**
     * CRC16-CCITT-FALSE (polinômio 0x1021, valor inicial 0xFFFF) sobre os bytes UTF-8 de {@code
     * text}, como 4 dígitos hexadecimais maiúsculos.
     */
    private static String crc16(String text) {
        int crc = 0xFFFF;
        for (byte b : text.getBytes(StandardCharsets.UTF_8)) {
            crc ^= (b & 0xFF) << 8;
            for (int bit = 0; bit < 8; bit++) {
                crc = (crc & 0x8000) != 0 ? ((crc << 1) ^ 0x1021) & 0xFFFF : (crc << 1) & 0xFFFF;
            }
        }
        return String.format(Locale.ROOT, "%04X", crc);
    }

    /** O tipo de uma chave PIX válida. */
    private static PixKeyType keyType(String key) {
        return PixKeyType.valueOf(Pix.validate(key).meta().keyType().toUpperCase(Locale.ROOT));
    }
}
