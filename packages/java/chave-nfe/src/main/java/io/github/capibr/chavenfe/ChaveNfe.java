package io.github.capibr.chavenfe;

import io.github.capibr.cnpj.Cnpj;
import io.github.capibr.core.AbstractValidatableDocument;
import io.github.capibr.core.DocumentMeta;
import io.github.capibr.core.RandomSource;
import io.github.capibr.core.ReasonCode;
import io.github.capibr.core.ValidationResult;
import io.github.capibr.cpf.Cpf;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Valida, formata, decodifica e gera a chave de acesso de 44 caracteres de NF-e, NFC-e, CT-e, CT-e
 * OS, MDF-e, BP-e, GTV-e, NF3e, NFCom, NFAg, NFGas e DC-e.
 *
 * <p>Confere o tamanho, os caracteres (letras só nas 12 primeiras posições do CNPJ do emitente,
 * como o CNPJ alfanumérico permite), o estado, o mês, o modelo, o dígito verificador (módulo 11) e
 * o CNPJ (por {@code capibr-cnpj}) ou o CPF (por {@code capibr-cpf}) do emitente.
 */
public final class ChaveNfe extends AbstractValidatableDocument {
    /** Códigos do IBGE das 27 unidades federativas, em ordem crescente (a ordem de um sorteio). */
    private static final Map<String, String> UFS = ufs();

    /** Os códigos de {@link #UFS}, em ordem. */
    private static final List<String> UF_CODES = List.copyOf(UFS.keySet());

    /**
     * Os modelos de documento cuja chave de acesso tem este layout, com o nome, o identificador
     * curto e o tamanho do código numérico: 8 (cNF depois de tpEmis), 7 (nSiteAutoriz e depois o
     * código) ou 6 (DC-e: tpEmit, nSiteAutoriz e depois o código).
     */
    private static final Map<String, Model> MODELS =
            Map.ofEntries(
                    Map.entry("55", new Model("NF-e", "nfe", 8)),
                    Map.entry("57", new Model("CT-e", "cte", 8)),
                    Map.entry("58", new Model("MDF-e", "mdfe", 8)),
                    Map.entry("62", new Model("NFCom", "nfcom", 7)),
                    Map.entry("63", new Model("BP-e", "bpe", 8)),
                    Map.entry("64", new Model("GTV-e", "gtve", 8)),
                    Map.entry("65", new Model("NFC-e", "nfce", 8)),
                    Map.entry("66", new Model("NF3e", "nf3e", 7)),
                    Map.entry("67", new Model("CT-e OS", "cteos", 8)),
                    Map.entry("75", new Model("NFAg", "nfag", 7)),
                    Map.entry("76", new Model("NFGas", "nfgas", 7)),
                    Map.entry("99", new Model("DC-e", "dce", 6)));

    /**
     * As posições 7 a 18 (o corpo do CNPJ) podem ter letras; toda outra posição é dígito. A chave
     * tem 44 bytes, então casar estes 44 caracteres ASCII cobre a chave inteira.
     */
    private static final Pattern SHAPE = Pattern.compile("[0-9]{6}[0-9A-Z]{12}[0-9]{26}");

    /** Os separadores que a chave descarta: espaços em branco ASCII, '.', '/' e '-'. */
    private static final Pattern SEPARATORS = Pattern.compile("[\\t\\n\\x0B\\f\\r ./-]");

    /** Uma chave de 44 letras e dígitos, que a máscara divide em grupos de 4. */
    private static final Pattern MASKABLE = Pattern.compile("[0-9A-Z]{44}");

    /** Quatro caracteres, um grupo da máscara. */
    private static final Pattern GROUP = Pattern.compile("(.{4})(?!$)");

    /** Uma letra ASCII maiúscula: o CNPJ do emitente é alfanumérico. */
    private static final Pattern LETTER = Pattern.compile("[A-Z]");

    /** Um modelo da chave de acesso: o nome, o identificador curto e o tamanho do código. */
    private record Model(String name, String type, int codeSize) {}

    /**
     * Recebe uma chave a validar, com ou sem separadores.
     *
     * @param value a chave como digitada; {@code null} é informado como {@code invalid_format}
     */
    public ChaveNfe(String value) {
        super(value);
    }

    /**
     * Verdadeiro quando {@code value} é uma chave de acesso válida, com ou sem separadores.
     *
     * @param value a chave como digitada
     * @return se é válida
     */
    public static boolean isValid(String value) {
        return new ChaveNfe(value).isValid();
    }

    /**
     * Valida {@code value} e devolve o resultado completo; {@code meta()} traz o estado ({@code
     * uf}), o modelo ({@code type}) e se o CNPJ do emitente tem letras ({@code isAlphanumeric}).
     *
     * @param value a chave como digitada
     * @return o resultado
     */
    public static ValidationResult validate(String value) {
        return new ChaveNfe(value).validate();
    }

    /**
     * Agrupa os 44 caracteres em blocos de 4, como o DANFE imprime a chave; qualquer outra coisa é
     * devolvida como {@link #strip(String)} a dá.
     *
     * @param value a chave como digitada
     * @return o valor formatado
     */
    public static String format(String value) {
        return new ChaveNfe(value).format();
    }

    /**
     * Remove os separadores (espaços em branco ASCII, '.', '/' e '-') e passa as letras ASCII para
     * maiúscula; qualquer outro caractere é mantido, para que a validação o informe como {@code
     * invalid_format}.
     *
     * @param value a chave como digitada
     * @return a chave sem separadores
     */
    public static String strip(String value) {
        return new ChaveNfe(value).strip();
    }

    /**
     * Os campos decodificados de uma chave válida: estado, data, emitente, modelo, série, número e
     * códigos.
     *
     * @param value a chave como digitada
     * @return os campos, ou vazio quando o valor não é uma chave válida
     */
    public static Optional<ChaveNfeInfo> parse(String value) {
        return new ChaveNfe(value).parse();
    }

    /**
     * Gera uma chave válida de NF-e (modelo 55) com CNPJ numérico, sem formatação.
     *
     * @return uma chave que passa em {@link #validate(String)}
     */
    public static String generate() {
        return generate("55", false);
    }

    /**
     * Gera uma chave válida do modelo {@code model} com CNPJ numérico, sem formatação.
     *
     * @param model o código do modelo, por exemplo {@code "65"} (NFC-e)
     * @return uma chave que passa em {@link #validate(String)}
     * @throws IllegalArgumentException quando {@code model} não é um dos modelos conhecidos
     */
    public static String generate(String model) {
        return generate(model, false);
    }

    /**
     * Gera uma chave válida do modelo {@code model} cujo emitente é um CNPJ numérico. Sorteia como
     * as outras linguagens: o estado, o ano, o mês, o CNPJ e depois os 21 dígitos que vêm após o
     * modelo.
     *
     * @param model o código do modelo, por exemplo {@code "55"} (NF-e)
     * @param formatted se agrupa a chave em blocos de 4
     * @return uma chave que passa em {@link #validate(String)}
     * @throws IllegalArgumentException quando {@code model} não é um dos modelos conhecidos
     */
    public static String generate(String model, boolean formatted) {
        return generate(model, formatted, false);
    }

    /**
     * Gera uma chave válida de NF-e (modelo 55) cujo emitente é um CNPJ alfanumérico, sem
     * formatação.
     *
     * @return uma chave que passa em {@link #validate(String)}
     */
    public static String generateAlphanumeric() {
        return generate("55", false, true);
    }

    /**
     * Gera uma chave válida do modelo {@code model} cujo emitente é um CNPJ alfanumérico: o {@code
     * generate(model, formatted, true)} das outras linguagens.
     *
     * @param model o código do modelo, por exemplo {@code "55"} (NF-e)
     * @param formatted se agrupa a chave em blocos de 4
     * @return uma chave que passa em {@link #validate(String)}
     * @throws IllegalArgumentException quando {@code model} não é um dos modelos conhecidos
     */
    public static String generateAlphanumeric(String model, boolean formatted) {
        return generate(model, formatted, true);
    }

    private static String generate(String model, boolean formatted, boolean alphanumeric) {
        if (model == null || !MODELS.containsKey(model)) {
            throw new IllegalArgumentException("Unknown model: " + model);
        }
        String body =
                UF_CODES.get(RandomSource.randomInt(0, UF_CODES.size() - 1))
                        + RandomSource.randomDigits(2)
                        + twoDigits(RandomSource.randomInt(1, 12))
                        + (alphanumeric ? Cnpj.generateAlphanumeric() : Cnpj.generate())
                        + model
                        + RandomSource.randomDigits(21);
        String key = body + checkDigit(body);
        return formatted ? format(key) : key;
    }

    /**
     * Os campos decodificados da chave. As listas de permissão e de bloqueio não são consultadas:
     * isto lê a própria chave.
     *
     * @return os campos, ou vazio quando o valor não é uma chave válida
     */
    public Optional<ChaveNfeInfo> parse() {
        if (doValidate().isPresent()) {
            return Optional.empty();
        }
        String value = strip();
        IssuerType issuerType = issuerType(value);
        String code = value.substring(20, 22);
        Model model = MODELS.get(code);
        int size = model.codeSize();

        return Optional.of(
                new ChaveNfeInfo(
                        UFS.get(value.substring(0, 2)),
                        value.substring(0, 2),
                        2000 + Integer.parseInt(value.substring(2, 4)),
                        Integer.parseInt(value.substring(4, 6)),
                        value.substring(issuerType == IssuerType.CNPJ ? 6 : 9, 20),
                        issuerType,
                        code,
                        model.name(),
                        model.type(),
                        value.substring(22, 25),
                        value.substring(25, 34),
                        value.substring(34, 35),
                        size < 8 ? value.substring(43 - size - 1, 43 - size) : null,
                        size == 6 ? value.substring(35, 36) : null,
                        value.substring(43 - size, 43),
                        value.substring(43)));
    }

    @Override
    public ChaveNfe denyList(Iterable<String> values) {
        super.denyList(values);
        return this;
    }

    @Override
    public ChaveNfe denyList(String... values) {
        super.denyList(values);
        return this;
    }

    @Override
    public ChaveNfe allowList(Iterable<String> values) {
        super.allowList(values);
        return this;
    }

    @Override
    public ChaveNfe allowList(String... values) {
        super.allowList(values);
        return this;
    }

    @Override
    protected String documentName() {
        return "chave-nfe";
    }

    /**
     * A chave mantém letras (CNPJ alfanumérico), então não pode ser reduzida só a dígitos: remove
     * os separadores (espaços em branco ASCII, '.', '/' e '-') e passa as letras ASCII para
     * maiúscula. Qualquer outro caractere é mantido, para que a validação o informe como
     * invalid_format.
     */
    @Override
    protected String sanitize(String value) {
        String kept = SEPARATORS.matcher(value).replaceAll("");
        StringBuilder out = new StringBuilder(kept.length());
        for (int i = 0; i < kept.length(); i++) {
            char c = kept.charAt(i);
            out.append(c >= 'a' && c <= 'z' ? (char) (c - 32) : c);
        }
        return out.toString();
    }

    @Override
    protected Optional<ReasonCode> doValidate() {
        String value = strip();

        // 44 caracteres, contados em bytes UTF-8 como PHP faz.
        if (utf8Length(value) != 44) {
            return Optional.of(ReasonCode.WRONG_LENGTH);
        }
        if (!SHAPE.matcher(value).matches()) {
            return Optional.of(ReasonCode.INVALID_FORMAT);
        }
        if (!UFS.containsKey(value.substring(0, 2))) {
            return Optional.of(ReasonCode.UNKNOWN_UF);
        }
        int month = Integer.parseInt(value.substring(4, 6));
        if (month < 1 || month > 12 || !MODELS.containsKey(value.substring(20, 22))) {
            return Optional.of(ReasonCode.INVALID_FORMAT);
        }
        if (checkDigit(value.substring(0, 43)) != value.charAt(43) - '0') {
            return Optional.of(ReasonCode.BAD_CHECK_DIGIT);
        }
        return issuerType(value) == null
                ? Optional.of(ReasonCode.BAD_CHECK_DIGIT)
                : Optional.empty();
    }

    /** O estado, o modelo ({@code nfe}, {@code cte} e assim por diante) e se o CNPJ tem letras. */
    @Override
    protected DocumentMeta extractMeta(String normalized) {
        return DocumentMeta.builder()
                .uf(UFS.get(normalized.substring(0, 2)))
                .type(MODELS.get(normalized.substring(20, 22)).type())
                .isAlphanumeric(LETTER.matcher(normalized).find())
                .build();
    }

    /** Grupos de 4 caracteres separados por espaços, como o DANFE imprime a chave. */
    @Override
    protected String mask(String stripped) {
        return MASKABLE.matcher(stripped).matches()
                ? GROUP.matcher(stripped).replaceAll("$1 ")
                : stripped;
    }

    /**
     * {@code CNPJ} quando as posições 7 a 20 são um CNPJ válido, {@code CPF} quando são 000 seguido
     * de um CPF válido (o MOC completa o CPF com zeros à esquerda), senão {@code null}.
     */
    private static IssuerType issuerType(String value) {
        String issuer = value.substring(6, 20);
        if (Cnpj.isValid(issuer)) {
            return IssuerType.CNPJ;
        }
        return issuer.startsWith("000") && Cpf.isValid(issuer.substring(3)) ? IssuerType.CPF : null;
    }

    /**
     * Dígito verificador de módulo 11 sobre os 43 primeiros caracteres, cada um valendo o seu
     * código ASCII menos 48 (dígitos valem 0 a 9, letras de A a Z valem 17 a 42): pesos de 2 a 9 a
     * partir do caractere mais à direita, recomeçando em 2; 0 quando o resto é 0 ou 1, senão 11
     * menos o resto.
     */
    private static int checkDigit(String chars) {
        int sum = 0;
        int weight = 2;
        for (int i = chars.length() - 1; i >= 0; i--) {
            sum += (chars.charAt(i) - 48) * weight;
            weight = weight == 9 ? 2 : weight + 1;
        }
        int rest = sum % 11;
        return rest < 2 ? 0 : 11 - rest;
    }

    /** {@code value} (1 a 12) com dois dígitos. */
    private static String twoDigits(int value) {
        return value < 10 ? "0" + value : String.valueOf(value);
    }

    /**
     * Tamanho de {@code value} em bytes UTF-8, como o strlen() de PHP e o TextEncoder de TypeScript
     * o contam, com um surrogate sozinho contado como 3 (o TextEncoder escreve U+FFFD no lugar
     * dele).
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

    private static Map<String, String> ufs() {
        Map<String, String> ufs = new LinkedHashMap<>();
        String[] pairs = {
            "11", "RO", "12", "AC", "13", "AM", "14", "RR", "15", "PA", "16", "AP", "17", "TO",
            "21", "MA", "22", "PI", "23", "CE", "24", "RN", "25", "PB", "26", "PE", "27", "AL",
            "28", "SE", "29", "BA", "31", "MG", "32", "ES", "33", "RJ", "35", "SP", "41", "PR",
            "42", "SC", "43", "RS", "50", "MS", "51", "MT", "52", "GO", "53", "DF"
        };
        for (int i = 0; i < pairs.length; i += 2) {
            ufs.put(pairs[i], pairs[i + 1]);
        }
        return ufs;
    }
}
