package io.github.capibr.gerador;

import io.github.capibr.cartao.CardBrand;
import io.github.capibr.cartao.Cartao;
import io.github.capibr.cep.Cep;
import io.github.capibr.cnh.Cnh;
import io.github.capibr.cnpj.Cnpj;
import io.github.capibr.cns.Cns;
import io.github.capibr.core.RandomSource;
import io.github.capibr.core.ReasonCode;
import io.github.capibr.core.ValidationException;
import io.github.capibr.cpf.Cpf;
import io.github.capibr.ddd.Ddd;
import io.github.capibr.ddd.DddInfo;
import io.github.capibr.ie.Ie;
import io.github.capibr.pis.Pis;
import io.github.capibr.pix.Pix;
import io.github.capibr.pix.PixKeyType;
import io.github.capibr.placa.Placa;
import io.github.capibr.renavam.Renavam;
import io.github.capibr.rg.Rg;
import io.github.capibr.telefone.Telefone;
import io.github.capibr.telefone.TelefoneType;
import io.github.capibr.tituloeleitor.TituloEleitor;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.LongSupplier;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Coherent fake data for tests: people, companies, vehicles and payment cards, built on the
 * document packages, so that every document passes its own package's validation and agrees with the
 * others (the título de eleitor, the CEP and the phones of a person are of their state).
 *
 * <p>With a seed ({@code withSeed(...)} on the options, or {@link #withSeed(long, Supplier)}), the
 * same seed gives the same data in Java, TypeScript, PHP and Python, byte for byte: every draw goes
 * through {@code RandomSource} of {@code capibr-core}, fed by the Mulberry32 sequence of the seed.
 * For data that does not change over time, give a reference date too.
 */
public final class Gerador {
    /** A calendar date as {@code YYYY-MM-DD}, in ASCII digits. */
    private static final Pattern ISO_DATE = Pattern.compile("([0-9]{4})-([0-9]{2})-([0-9]{2})");

    /** The ASCII letters a to z. */
    private static final String LOWER = "abcdefghijklmnopqrstuvwxyz";

    /** The upper case of each letter of {@link #LOWER}. */
    private static final String UPPER = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";

    private Gerador() {}

    /**
     * Runs {@code action} with every draw of the Capibr generators taken from the sequence of
     * {@code seed}, so that the same seed gives the same data in every language; the source that
     * was there before is restored, even when {@code action} throws.
     *
     * @param <T> what {@code action} returns
     * @param seed any integer within ±(2^53 - 1)
     * @param action what to run
     * @return what {@code action} returned
     * @throws IllegalArgumentException when {@code seed} is out of range
     */
    public static <T> T withSeed(long seed, Supplier<T> action) {
        LongSupplier next = Seed.sequence(Seed.check(seed));
        return RandomSource.withSource(
                RandomSource.fromUnitInterval(() -> next.getAsLong() / Seed.TWO_TO_THE_32), action);
    }

    /**
     * A fake person, with the default options.
     *
     * @return the person
     */
    public static Pessoa pessoa() {
        return pessoa(PessoaOptions.defaults());
    }

    /**
     * A fake person: name, sex, birth date and age, CPF, RG, CNH, título de eleitor of the state,
     * PIS, CNS, CEP inside the state's ranges, landline and mobile with an area code of the state,
     * e-mail on a reserved domain and, when asked, a PIX key built from the same data.
     *
     * @param options seed, reference date, state, sex, ages, PIX key and masks
     * @return the person
     * @throws ValidationException with reason {@code unknown_uf} when the state is not a Brazilian
     *     state
     * @throws IllegalArgumentException when another option is out of range
     */
    public static Pessoa pessoa(PessoaOptions options) {
        int minAge = checkAge(options.minAge());
        int maxAge = checkAge(options.maxAge());
        if (minAge > maxAge) {
            throw new IllegalArgumentException(
                    "gerador: minAge (" + minAge + ") is above maxAge (" + maxAge + ")");
        }
        LocalDate reference = referenceDay(options.referenceDate());
        boolean formatted = options.formatted();
        return seeded(
                options.seed(),
                () -> {
                    String uf = resolveUf(options.uf());
                    Sex sex =
                            options.sex() != null
                                    ? options.sex()
                                    : (RandomSource.randomInt(0, 1) == 0 ? Sex.F : Sex.M);
                    String firstName = pick(Tables.FIRST_NAMES.get(sex));
                    int middle = RandomSource.randomInt(0, Tables.SURNAMES.size() - 1);
                    int last = RandomSource.randomInt(0, Tables.SURNAMES.size() - 2);
                    if (last >= middle) {
                        last++;
                    }
                    String lastName = Tables.SURNAMES.get(last);
                    int age = RandomSource.randomInt(minAge, maxAge);
                    LocalDate latest = reference.minusYears(age);
                    LocalDate earliest = reference.minusYears(age + 1L).plusDays(1);
                    LocalDate birth =
                            earliest.plusDays(
                                    RandomSource.randomInt(
                                            0,
                                            (int) (latest.toEpochDay() - earliest.toEpochDay())));
                    String cpf = Cpf.generate(formatted);
                    String rg = Rg.generate();
                    String cnh = Cnh.generate();
                    String tituloEleitor = tituloFor(uf);
                    String pis = Pis.generate(formatted);
                    String cns = Cns.generate(formatted);
                    String cep = cepFor(uf, formatted);
                    String ddd = pick(dddsOf(uf));
                    String phone = Telefone.generate(TelefoneType.LANDLINE, ddd, formatted);
                    String mobile = Telefone.generate(TelefoneType.MOBILE, ddd, formatted);
                    String email =
                            fold(firstName)
                                    + "."
                                    + fold(lastName)
                                    + RandomSource.randomInt(10, 99)
                                    + "@"
                                    + pick(Tables.EMAIL_DOMAINS);
                    PixKey pix =
                            options.pix() == null
                                    ? null
                                    : new PixKey(
                                            options.pix(),
                                            pixKey(options.pix(), cpf, email, mobile));
                    return new Pessoa(
                            firstName + " " + Tables.SURNAMES.get(middle) + " " + lastName,
                            sex,
                            birth,
                            age,
                            cpf,
                            rg,
                            cnh,
                            tituloEleitor,
                            pis,
                            cns,
                            uf,
                            cep,
                            phone,
                            mobile,
                            email,
                            pix);
                });
    }

    /**
     * A fake company, with the default options.
     *
     * @return the company
     */
    public static Empresa empresa() {
        return empresa(EmpresaOptions.defaults());
    }

    /**
     * A fake company: razão social and nome fantasia, CNPJ (numeric or alphanumeric), Inscrição
     * Estadual valid for the state, opening date, CEP and landline of the state and an e-mail on a
     * subdomain of {@code example.com}.
     *
     * @param options seed, reference date, state, kind of CNPJ and masks
     * @return the company
     * @throws ValidationException with reason {@code unknown_uf} when the state is not a Brazilian
     *     state
     * @throws IllegalArgumentException when another option is out of range
     */
    public static Empresa empresa(EmpresaOptions options) {
        LocalDate reference = referenceDay(options.referenceDate());
        boolean formatted = options.formatted();
        return seeded(
                options.seed(),
                () -> {
                    String uf = resolveUf(options.uf());
                    String surname = pick(Tables.SURNAMES);
                    Tables.Activity activity = pick(Tables.ACTIVITIES);
                    String legalName =
                            surname + " " + activity.legal() + " " + pick(Tables.COMPANY_SUFFIXES);
                    String tradeName = activity.trade() + " " + surname;
                    String cnpj =
                            options.alphanumeric()
                                    ? Cnpj.generateAlphanumeric(formatted)
                                    : Cnpj.generate(formatted);
                    String ie = Ie.generate(uf);
                    LocalDate openingDate = reference.minusDays(RandomSource.randomInt(30, 14_600));
                    String cep = cepFor(uf, formatted);
                    String phone =
                            Telefone.generate(TelefoneType.LANDLINE, pick(dddsOf(uf)), formatted);
                    return new Empresa(
                            legalName,
                            tradeName,
                            cnpj,
                            ie,
                            uf,
                            openingDate,
                            cep,
                            phone,
                            "contato@" + fold(tradeName).replace(' ', '-') + ".example.com");
                });
    }

    /**
     * A fake vehicle, with the default options.
     *
     * @return the vehicle
     */
    public static Veiculo veiculo() {
        return veiculo(VeiculoOptions.defaults());
    }

    /**
     * A fake vehicle: plate (Mercosul or old layout), RENAVAM and model year.
     *
     * @param options seed, reference date, plate layout and masks
     * @return the vehicle
     * @throws IllegalArgumentException when an option is out of range
     */
    public static Veiculo veiculo(VeiculoOptions options) {
        int year = referenceDay(options.referenceDate()).getYear();
        boolean formatted = options.formatted();
        return seeded(
                options.seed(),
                () ->
                        new Veiculo(
                                options.oldPlate()
                                        ? Placa.generateOld(formatted)
                                        : Placa.generate(),
                                Renavam.generate(),
                                RandomSource.randomInt(year - 20, year + 1)));
    }

    /**
     * A fake Visa card for tests, with the default options.
     *
     * @return the card
     */
    public static CartaoTeste cartao() {
        return cartao(CartaoOptions.defaults());
    }

    /**
     * A fake payment card for tests: a number of the brand that passes Luhn, and an expiry date. No
     * issuer made it, so it pays for nothing; use it only where a test needs a well-formed number.
     *
     * @param options seed, reference date, brand and masks
     * @return the card
     * @throws IllegalArgumentException when an option is out of range
     */
    public static CartaoTeste cartao(CartaoOptions options) {
        int year = referenceDay(options.referenceDate()).getYear();
        boolean formatted = options.formatted();
        CardBrand brand = options.brand() == null ? CardBrand.VISA : options.brand();
        return seeded(
                options.seed(),
                () -> {
                    String number = Cartao.generate(brand, formatted);
                    String month = twoDigits(RandomSource.randomInt(1, 12));
                    String expiryYear = twoDigits((year + RandomSource.randomInt(1, 8)) % 100);
                    return new CartaoTeste(number, brand, month + "/" + expiryYear);
                });
    }

    /**
     * Runs {@code action} with the draws of {@code seed}, or with fresh draws when there is none.
     */
    private static <T> T seeded(Long seed, Supplier<T> action) {
        return seed == null ? action.get() : withSeed(seed, action);
    }

    /** One item of {@code list}, drawn. */
    private static <T> T pick(List<T> list) {
        return list.get(RandomSource.randomInt(0, list.size() - 1));
    }

    /** The day dates are counted from: the given ISO date, or today (UTC). */
    private static LocalDate referenceDay(String value) {
        return value == null ? LocalDate.now(ZoneOffset.UTC) : parseDate(value);
    }

    /** Reads an ISO date ({@code YYYY-MM-DD}) of a real calendar day from year 1900 on. */
    private static LocalDate parseDate(String value) {
        Matcher match = ISO_DATE.matcher(value);
        if (match.matches()) {
            int year = Integer.parseInt(match.group(1));
            int month = Integer.parseInt(match.group(2));
            int day = Integer.parseInt(match.group(3));
            if (year >= 1900
                    && month >= 1
                    && month <= 12
                    && day >= 1
                    && day <= LocalDate.of(year, month, 1).lengthOfMonth()) {
                return LocalDate.of(year, month, day);
            }
        }
        throw new IllegalArgumentException(
                "gerador: the reference date must be a YYYY-MM-DD date from 1900 on, got \""
                        + value
                        + "\"");
    }

    /** The given state, checked (any case of the ASCII letters), or one drawn. */
    private static String resolveUf(String uf) {
        if (uf == null) {
            return pick(Tables.UFS);
        }
        StringBuilder value = new StringBuilder();
        for (int i = 0; i < uf.length(); i++) {
            char c = uf.charAt(i);
            int letter = LOWER.indexOf(c);
            value.append(letter >= 0 ? UPPER.charAt(letter) : c);
        }
        String code = value.toString();
        if (!Tables.UFS.contains(code)) {
            throw new ValidationException("gerador", ReasonCode.UNKNOWN_UF, code);
        }
        return code;
    }

    /** Lowercase ASCII form of a name of the tables, for e-mail addresses. */
    private static String fold(String value) {
        StringBuilder out = new StringBuilder();
        for (char c : value.toLowerCase(Locale.ROOT).toCharArray()) {
            out.append(Tables.FOLD.getOrDefault(c, c));
        }
        return out.toString();
    }

    /**
     * A CEP inside the ranges of {@code uf}: each five-digit prefix of the ranges is equally
     * likely.
     */
    private static String cepFor(String uf, boolean formatted) {
        List<int[]> ranges = Tables.CEP_RANGES.get(uf);
        int total = 0;
        for (int[] range : ranges) {
            total += range[1] - range[0] + 1;
        }
        int offset = RandomSource.randomInt(0, total - 1);
        int index = 0;
        while (offset > ranges.get(index)[1] - ranges.get(index)[0]) {
            offset -= ranges.get(index)[1] - ranges.get(index)[0] + 1;
            index++;
        }
        String prefix = Integer.toString(ranges.get(index)[0] + offset);
        String cep = "0".repeat(5 - prefix.length()) + prefix + RandomSource.randomDigits(3);
        return formatted ? Cep.format(cep) : cep;
    }

    /**
     * The area codes whose own state is {@code uf} (61 belongs to DF, though it reaches Goiás too).
     */
    private static List<String> dddsOf(String uf) {
        List<String> codes = new ArrayList<>();
        for (DddInfo entry : Ddd.all()) {
            if (entry.uf().equals(uf)) {
                codes.add(entry.ddd());
            }
        }
        return codes;
    }

    /** A título de eleitor issued in {@code uf}: titles are drawn until one carries its code. */
    private static String tituloFor(String uf) {
        String code = Tables.TITULO_UF_CODES.get(uf);
        String titulo;
        do {
            titulo = TituloEleitor.generate();
        } while (!titulo.substring(8, 10).equals(code));
        return titulo;
    }

    /** The PIX key of {@code type}, built from the person's own data. */
    private static String pixKey(PessoaPixType type, String cpf, String email, String mobile) {
        return switch (type) {
            case CPF -> Cpf.strip(cpf);
            case EMAIL -> email;
            case PHONE -> "+55" + Telefone.strip(mobile);
            case EVP -> Pix.generate(PixKeyType.EVP);
        };
    }

    private static int checkAge(int age) {
        if (age < 18 || age > 100) {
            throw new IllegalArgumentException(
                    "gerador: ages must be integers from 18 to 100, got " + age);
        }
        return age;
    }

    /** {@code value} (0 to 99) with two digits. */
    private static String twoDigits(int value) {
        return value < 10 ? "0" + value : Integer.toString(value);
    }
}
