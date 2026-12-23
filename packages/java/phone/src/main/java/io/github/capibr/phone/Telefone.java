package io.github.capibr.telefone;

import io.github.capibr.core.AbstractValidatableDocument;
import io.github.capibr.core.DocumentMeta;
import io.github.capibr.core.RandomSource;
import io.github.capibr.core.ReasonCode;
import io.github.capibr.core.ValidationException;
import io.github.capibr.core.ValidationResult;
import io.github.capibr.ddd.Ddd;
import io.github.capibr.ddd.DddInfo;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Valida números de telefone brasileiros pelo plano de numeração da Anatel (Resolução Anatel
 * 749/2022): números com código de área (fixo, celular, satélite), números não geográficos (0300,
 * 0303, 0500, 0800, 0900) e códigos curtos designados (190, 192 e outros).
 *
 * <p>A entrada pode trazer o código do país ({@code +55}), o prefixo nacional {@code 0}, um código
 * de seleção de prestadora ({@code 0 21 11 ...}), espaços em branco ASCII, pontos, hifens e
 * parênteses.
 */
public final class Telefone extends AbstractValidatableDocument {
    /**
     * Séries dos códigos não geográficos (Código Não Geográfico, 10 dígitos discados depois do
     * prefixo nacional 0), Resolução Anatel 749/2022, art. 18.
     */
    private static final Map<String, TelefoneType> NON_GEOGRAPHIC = nonGeographic();

    /** O que o strip() descarta: espaços em branco ASCII, pontos, hifens e parênteses. */
    private static final Pattern SEPARATORS = Pattern.compile("[\\t\\n\\x0B\\f\\r ().-]");

    /** O código do país sem o sinal de mais, antes de 10 ou 11 dígitos. */
    private static final Pattern COUNTRY = Pattern.compile("55[0-9]{10,11}");

    /** O prefixo nacional 0 e um código de seleção de prestadora, antes de 10 ou 11 dígitos. */
    private static final Pattern CARRIER = Pattern.compile("0[1-9]{2}[0-9]{10,11}");

    /** O prefixo nacional 0, antes de 10 ou 11 dígitos. */
    private static final Pattern PREFIX = Pattern.compile("0[0-9]{10,11}");

    /** 0 e 10 dígitos: o formato de um número não geográfico. */
    private static final Pattern NON_GEOGRAPHIC_SHAPE = Pattern.compile("0[0-9]{10}");

    /** Um caractere que não é dígito ASCII. */
    private static final Pattern NON_DIGIT = Pattern.compile("[^0-9]");

    /** Um número com código de área, como o E.164 o recebe depois de +55. */
    private static final Pattern WITH_AREA_CODE = Pattern.compile("[1-9][0-9]{9,10}");

    /** Máscaras nacionais: (11) 2345-6789, (11) 98765-4321 e 0800 123 4567. */
    private static final Pattern LANDLINE_MASK =
            Pattern.compile("([1-9][0-9])([0-9]{4})([0-9]{4})");

    private static final Pattern MOBILE_MASK = Pattern.compile("([1-9][0-9])([0-9]{5})([0-9]{4})");

    private static final Pattern NON_GEOGRAPHIC_MASK =
            Pattern.compile("(0[0-9]{3})([0-9]{3})([0-9]{4})");

    /**
     * Recebe um número a validar.
     *
     * @param value o número como digitado; {@code null} é informado como {@code invalid_format}
     */
    public Telefone(String value) {
        super(value);
    }

    /**
     * Verdadeiro quando {@code value} é um número de telefone brasileiro válido.
     *
     * @param value o número como digitado
     * @return se é válido
     */
    public static boolean isValid(String value) {
        return new Telefone(value).isValid();
    }

    /**
     * Valida {@code value} e devolve o resultado completo; {@code meta().type()} traz o tipo e
     * {@code meta().uf()} o estado do código de área, quando há um.
     *
     * @param value o número como digitado
     * @return o resultado
     */
    public static ValidationResult validate(String value) {
        return new Telefone(value).validate();
    }

    /**
     * Tipo, código de área e estado de um número válido.
     *
     * @param value o número como digitado
     * @return as informações, ou vazio quando o número não é válido
     */
    public static Optional<TelefoneInfo> info(String value) {
        return new Telefone(value).info();
    }

    /**
     * A forma nacional: {@code (11) 2345-6789}, {@code (11) 98765-4321}, {@code 0800 123 4567}.
     * Melhor esforço: um código curto ou um valor que não cabe em nenhuma máscara é devolvido
     * limpo.
     *
     * @param value o número como digitado
     * @return o valor formatado
     */
    public static String format(String value) {
        return new Telefone(value).format();
    }

    /**
     * A forma E.164 ({@code +5511987654321}) de um número com código de área; qualquer outro valor
     * é devolvido limpo (melhor esforço, não valida).
     *
     * @param value o número como digitado
     * @return a forma E.164
     */
    public static String formatE164(String value) {
        return new Telefone(value).formatE164();
    }

    /**
     * A forma nacional sem separadores: descarta espaços em branco, pontos, hifens, parênteses, o
     * código do país, o prefixo nacional e um código de seleção de prestadora.
     *
     * @param value o número como digitado
     * @return o valor limpo
     */
    public static String strip(String value) {
        return new Telefone(value).strip();
    }

    /**
     * Gera um número de celular válido com um código de área em vigor sorteado, sem formatação.
     *
     * @return um número que passa em {@link #validate(String)}
     */
    public static String generate() {
        return generate(TelefoneType.MOBILE, (String) null, false);
    }

    /**
     * Gera um número válido do tipo {@code type}, com um código de área sorteado quando o tipo usa
     * um, sem formatação.
     *
     * @param type o tipo de número
     * @return um número que passa em {@link #validate(String)} como esse tipo
     * @throws IllegalArgumentException quando {@code type} é {@code null}
     */
    public static String generate(TelefoneType type) {
        return generate(type, (String) null, false);
    }

    /**
     * Gera um número válido do tipo {@code type}, com um código de área sorteado quando o tipo usa
     * um.
     *
     * @param type o tipo de número
     * @param formatted se devolve a forma nacional
     * @return um número que passa em {@link #validate(String)} como esse tipo
     * @throws IllegalArgumentException quando {@code type} é {@code null}
     */
    public static String generate(TelefoneType type, boolean formatted) {
        return generate(type, (String) null, formatted);
    }

    /**
     * Gera um número válido do tipo {@code type} com o código de área {@code ddd} (como número).
     *
     * @param type o tipo de número
     * @param ddd o código de área; ignorado pelos tipos sem código de área
     * @param formatted se devolve a forma nacional
     * @return um número que passa em {@link #validate(String)} como esse tipo
     * @throws IllegalArgumentException quando {@code type} é {@code null}
     * @throws ValidationException com o motivo {@code unknown_uf} quando {@code ddd} não é um
     *     Código Nacional em vigor (nos tipos com código de área)
     */
    public static String generate(TelefoneType type, int ddd, boolean formatted) {
        return generate(type, Integer.toString(ddd), formatted);
    }

    /**
     * Gera um número válido do tipo pedido, para dados de teste. Os celulares começam com 9 e os
     * fixos com 2 a 5, as faixas em uso; o plano também reserva 7 e 8 (celular) e 6 (fixo) para uso
     * futuro. Sorteia como as outras linguagens.
     *
     * @param type o tipo de número
     * @param ddd o código de área ({@code "11"}, {@code "(011)"}), ou {@code null} para um em vigor
     *     sorteado; ignorado pelos tipos sem código de área
     * @param formatted se devolve a forma nacional
     * @return um número que passa em {@link #validate(String)} como esse tipo
     * @throws IllegalArgumentException quando {@code type} é {@code null}
     * @throws ValidationException com o motivo {@code unknown_uf} quando {@code ddd} não é um
     *     Código Nacional em vigor (nos tipos com código de área)
     */
    public static String generate(TelefoneType type, String ddd, boolean formatted) {
        String value = draw(type, ddd);
        return formatted ? format(value) : value;
    }

    /**
     * Tipo, código de área e estado do número; vazio quando ele não é válido ou foi aceito só pela
     * lista de permissão (que nada prova sobre o seu formato).
     *
     * @return as informações, ou vazio
     */
    public Optional<TelefoneInfo> info() {
        ValidationResult result = validate();
        DocumentMeta meta = result.meta();
        if (meta == null) {
            return Optional.empty();
        }
        TelefoneType type = typeOf(result.normalized());
        return Optional.of(
                new TelefoneInfo(
                        type,
                        hasAreaCode(type) ? result.normalized().substring(0, 2) : null,
                        meta.uf()));
    }

    /**
     * A forma E.164 ({@code +5511987654321}) quando o número tem código de área; qualquer outro
     * valor é devolvido como {@link #strip()} o dá (melhor esforço, não valida).
     *
     * @return a forma E.164
     */
    public String formatE164() {
        String n = strip();
        return WITH_AREA_CODE.matcher(n).matches() ? "+55" + n : n;
    }

    @Override
    public Telefone denyList(Iterable<String> values) {
        super.denyList(values);
        return this;
    }

    @Override
    public Telefone denyList(String... values) {
        super.denyList(values);
        return this;
    }

    @Override
    public Telefone allowList(Iterable<String> values) {
        super.allowList(values);
        return this;
    }

    @Override
    public Telefone allowList(String... values) {
        super.allowList(values);
        return this;
    }

    @Override
    protected String documentName() {
        return "telefone";
    }

    /**
     * Leva o número à forma nacional: descarta espaços em branco ASCII, pontos, hifens e parênteses
     * e depois o código do país ({@code +55}, ou {@code 55} antes de 10 ou 11 dígitos), o prefixo
     * nacional {@code 0} com um código de seleção de prestadora ({@code 0} + 2 dígitos antes de 10
     * ou 11 dígitos) ou sozinho (antes de 10 ou 11 dígitos). Um número não geográfico mantém o seu
     * {@code 0}. Qualquer outro caractere é mantido, para que a validação o informe como
     * invalid_format.
     */
    @Override
    protected String sanitize(String value) {
        String s = SEPARATORS.matcher(value).replaceAll("");
        if (s.startsWith("+55")) {
            return s.substring(3);
        }
        if (COUNTRY.matcher(s).matches()) {
            return s.substring(2);
        }
        if (CARRIER.matcher(s).matches()) {
            return s.substring(3);
        }
        if (PREFIX.matcher(s).matches() && !isNonGeographic(s)) {
            return s.substring(1);
        }
        return s;
    }

    @Override
    protected Optional<ReasonCode> doValidate() {
        String n = strip();

        if (NON_DIGIT.matcher(n).find()) {
            return Optional.of(ReasonCode.INVALID_FORMAT);
        }

        // Códigos curtos: 3 dígitos (art. 13), alguns com dígitos de extensão (art. 14, § 3º).
        int length = n.length();
        if (length >= 3 && length <= 5) {
            return ShortCodes.SHORT_CODES.containsKey(n)
                    ? Optional.empty()
                    : Optional.of(ReasonCode.INVALID_FORMAT);
        }

        // Um número que ainda começa com 0 só pode ser não geográfico (art. 18).
        if (n.startsWith("0")) {
            return isNonGeographic(n) ? Optional.empty() : Optional.of(ReasonCode.WRONG_LENGTH);
        }

        // Código de área + código de usuário de 8 dígitos começando com 2 a 6 (art. 11), ou +
        // código de usuário de 9 dígitos começando com 7, 8 ou 9 (art. 12).
        String first;
        if (length == 10) {
            first = "23456";
        } else if (length == 11) {
            first = "789";
        } else {
            return Optional.of(ReasonCode.WRONG_LENGTH);
        }
        if (first.indexOf(n.charAt(2)) < 0) {
            return Optional.of(ReasonCode.INVALID_FORMAT);
        }

        return Ddd.isValid(n.substring(0, 2))
                ? Optional.empty()
                : Optional.of(ReasonCode.UNKNOWN_UF);
    }

    /** Tipo de um número válido e o estado do seu código de área, quando ele tem um. */
    @Override
    protected DocumentMeta extractMeta(String normalized) {
        TelefoneType type = typeOf(normalized);
        // Um número válido com código de área tem um código em vigor, então info() está presente
        // aqui.
        String uf =
                hasAreaCode(type) ? Ddd.info(normalized.substring(0, 2)).orElseThrow().uf() : null;
        return DocumentMeta.builder().type(type.code()).uf(uf).build();
    }

    /**
     * Forma nacional: {@code (11) 2345-6789}, {@code (11) 98765-4321}, {@code 0800 123 4567}; um
     * código curto ou um valor que não cabe em nenhuma máscara é devolvido como {@link #strip()} o
     * dá.
     */
    @Override
    protected String mask(String stripped) {
        Matcher landline = LANDLINE_MASK.matcher(stripped);
        if (landline.matches()) {
            return landline.replaceFirst("($1) $2-$3");
        }
        Matcher mobile = MOBILE_MASK.matcher(stripped);
        if (mobile.matches()) {
            return mobile.replaceFirst("($1) $2-$3");
        }
        Matcher nonGeographic = NON_GEOGRAPHIC_MASK.matcher(stripped);
        return nonGeographic.matches() ? nonGeographic.replaceFirst("$1 $2 $3") : stripped;
    }

    private static String draw(TelefoneType type, String ddd) {
        if (type == null) {
            throw new IllegalArgumentException("telefone: unknown type null");
        }
        List<String> shortCodes = keysOf(ShortCodes.SHORT_CODES, type);
        if (!shortCodes.isEmpty()) {
            return shortCodes.get(RandomSource.randomInt(0, shortCodes.size() - 1));
        }
        List<String> series = keysOf(NON_GEOGRAPHIC, type);
        if (!series.isEmpty()) {
            return "0"
                    + series.get(RandomSource.randomInt(0, series.size() - 1))
                    + RandomSource.randomDigits(7);
        }
        String area = areaCode(ddd);
        if (type == TelefoneType.MOBILE) {
            return area + "9" + RandomSource.randomDigits(8);
        }
        return type == TelefoneType.LANDLINE
                ? area + RandomSource.randomInt(2, 5) + RandomSource.randomDigits(7)
                : area + "700" + RandomSource.randomDigits(6);
    }

    /** O código de área dado, conferido, ou um em vigor sorteado. */
    private static String areaCode(String ddd) {
        if (ddd == null) {
            List<DddInfo> codes = Ddd.all();
            return codes.get(RandomSource.randomInt(0, codes.size() - 1)).ddd();
        }
        return Ddd.info(ddd)
                .map(DddInfo::ddd)
                .orElseThrow(() -> new ValidationException("telefone", ReasonCode.UNKNOWN_UF, ddd));
    }

    /** As chaves de {@code map} cujo valor é {@code type}, em ordem. */
    private static List<String> keysOf(Map<String, TelefoneType> map, TelefoneType type) {
        List<String> keys = new ArrayList<>();
        map.forEach((key, value) -> {
            if (value == type) {
                keys.add(key);
            }
        });
        return keys;
    }

    /** Verdadeiro para 0 + uma das séries não geográficas + 7 dígitos. */
    private static boolean isNonGeographic(String value) {
        return NON_GEOGRAPHIC_SHAPE.matcher(value).matches()
                && NON_GEOGRAPHIC.containsKey(value.substring(1, 4));
    }

    private static boolean hasAreaCode(TelefoneType type) {
        return type == TelefoneType.LANDLINE
                || type == TelefoneType.MOBILE
                || type == TelefoneType.SATELLITE;
    }

    /**
     * Tipo de um número válido. Um número com código de área nunca casa com uma série não
     * geográfica nas posições 2 a 4: o seu código de usuário começa com 2 a 9, e toda série tem um
     * 0 no meio.
     */
    private static TelefoneType typeOf(String n) {
        TelefoneType shortCode = ShortCodes.SHORT_CODES.get(n);
        if (shortCode != null) {
            return shortCode;
        }
        if (n.startsWith("0")) {
            return NON_GEOGRAPHIC.get(n.substring(1, 4));
        }
        if (n.length() == 10) {
            return TelefoneType.LANDLINE;
        }
        return n.startsWith("700", 2) ? TelefoneType.SATELLITE : TelefoneType.MOBILE;
    }

    private static Map<String, TelefoneType> nonGeographic() {
        Map<String, TelefoneType> series = new LinkedHashMap<>();
        series.put("300", TelefoneType.SHARED_COST);
        series.put("303", TelefoneType.SHARED_COST);
        series.put("500", TelefoneType.DONATION);
        series.put("800", TelefoneType.TOLL_FREE);
        series.put("900", TelefoneType.PREMIUM_RATE);
        return series;
    }
}
