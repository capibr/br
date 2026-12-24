package io.github.capibr.fakedata;

import io.github.capibr.cep.Cep;
import io.github.capibr.cnh.Cnh;
import io.github.capibr.cnpj.Cnpj;
import io.github.capibr.cns.Cns;
import io.github.capibr.core.RandomSource;
import io.github.capibr.core.ReasonCode;
import io.github.capibr.core.Uf;
import io.github.capibr.core.ValidationException;
import io.github.capibr.cpf.Cpf;
import io.github.capibr.ddd.Ddd;
import io.github.capibr.ddd.DddInfo;
import io.github.capibr.ie.Ie;
import io.github.capibr.licenseplate.LicensePlate;
import io.github.capibr.paymentcard.CardBrand;
import io.github.capibr.paymentcard.PaymentCard;
import io.github.capibr.phone.Phone;
import io.github.capibr.phone.PhoneType;
import io.github.capibr.pis.Pis;
import io.github.capibr.pix.Pix;
import io.github.capibr.pix.PixKeyType;
import io.github.capibr.renavam.Renavam;
import io.github.capibr.rg.Rg;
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
 * Dados fictícios e coerentes para testes: pessoas, empresas, veículos e cartões de pagamento,
 * montados sobre os pacotes de documentos, para que todo documento passe na validação do seu
 * próprio pacote e combine com os outros (o título de eleitor, o CEP e os telefones de uma pessoa
 * são do estado dela).
 *
 * <p>Com uma semente ({@code withSeed(...)} nas opções, ou {@link #withSeed(long, Supplier)}), a
 * mesma semente dá os mesmos dados em Java, TypeScript, PHP e Python, byte a byte: todo sorteio
 * passa pelo {@code RandomSource} de {@code capibr-core}, alimentado pela sequência Mulberry32 da
 * semente. Para dados que não mudam com o tempo, informe também uma data de referência.
 */
public final class FakeData {
    /** Uma data do calendário como {@code YYYY-MM-DD}, em dígitos ASCII. */
    private static final Pattern ISO_DATE = Pattern.compile("([0-9]{4})-([0-9]{2})-([0-9]{2})");

    /** As letras ASCII de a a z. */
    private static final String LOWER = "abcdefghijklmnopqrstuvwxyz";

    /** A maiúscula de cada letra de {@link #LOWER}. */
    private static final String UPPER = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";

    private FakeData() {}

    /**
     * Executa {@code action} com todo sorteio dos geradores da Capibr tirado da sequência de {@code
     * seed}, para que a mesma semente dê os mesmos dados em toda linguagem; a fonte que havia antes
     * é restaurada, mesmo quando {@code action} lança exceção.
     *
     * @param <T> o que {@code action} devolve
     * @param seed qualquer inteiro dentro de ±(2^53 - 1)
     * @param action o que executar
     * @return o que {@code action} devolveu
     * @throws IllegalArgumentException quando {@code seed} está fora do intervalo
     */
    public static <T> T withSeed(long seed, Supplier<T> action) {
        LongSupplier next = Seed.sequence(Seed.check(seed));
        return RandomSource.withSource(
                RandomSource.fromUnitInterval(() -> next.getAsLong() / Seed.TWO_TO_THE_32), action);
    }

    /**
     * Uma pessoa fictícia, com as opções padrão.
     *
     * @return a pessoa
     */
    public static Person person() {
        return person(PersonOptions.defaults());
    }

    /**
     * Uma pessoa fictícia: nome, sexo, data de nascimento e idade, CPF, RG, CNH, título de eleitor
     * do estado, PIS, CNS, CEP dentro das faixas do estado, telefone fixo e celular com um código
     * de área do estado, e-mail num domínio reservado e, quando pedido, uma chave PIX montada com
     * os mesmos dados.
     *
     * @param options semente, data de referência, estado, sexo, idades, chave PIX e máscaras
     * @return a pessoa
     * @throws ValidationException com o motivo {@code unknown_uf} quando o estado não é um estado
     *     brasileiro
     * @throws IllegalArgumentException quando outra opção está fora do intervalo
     */
    public static Person person(PersonOptions options) {
        int minAge = checkAge(options.minAge());
        int maxAge = checkAge(options.maxAge());
        if (minAge > maxAge) {
            throw new IllegalArgumentException(
                    "fake-data: minAge (" + minAge + ") is above maxAge (" + maxAge + ")");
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
                    String tituloEleitor = voterIdFor(uf);
                    String pis = Pis.generate(formatted);
                    String cns = Cns.generate(formatted);
                    String cep = cepFor(uf, formatted);
                    String ddd = pick(dddsOf(uf));
                    String phone = Phone.generate(PhoneType.LANDLINE, ddd, formatted);
                    String mobile = Phone.generate(PhoneType.MOBILE, ddd, formatted);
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
                    return new Person(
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
     * Uma empresa fictícia, com as opções padrão.
     *
     * @return a empresa
     */
    public static Company company() {
        return company(CompanyOptions.defaults());
    }

    /**
     * Uma empresa fictícia: razão social e nome fantasia, CNPJ (numérico ou alfanumérico),
     * Inscrição Estadual válida para o estado, data de abertura, CEP e telefone fixo do estado e um
     * e-mail num subdomínio de {@code example.com}.
     *
     * @param options semente, data de referência, estado, tipo de CNPJ e máscaras
     * @return a empresa
     * @throws ValidationException com o motivo {@code unknown_uf} quando o estado não é um estado
     *     brasileiro
     * @throws IllegalArgumentException quando outra opção está fora do intervalo
     */
    public static Company company(CompanyOptions options) {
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
                    String phone = Phone.generate(PhoneType.LANDLINE, pick(dddsOf(uf)), formatted);
                    return new Company(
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
     * Um veículo fictício, com as opções padrão.
     *
     * @return o veículo
     */
    public static Vehicle vehicle() {
        return vehicle(VehicleOptions.defaults());
    }

    /**
     * Um veículo fictício: placa (Mercosul ou layout antigo), RENAVAM e ano do modelo.
     *
     * @param options semente, data de referência, layout da placa e máscaras
     * @return o veículo
     * @throws IllegalArgumentException quando uma opção está fora do intervalo
     */
    public static Vehicle vehicle(VehicleOptions options) {
        int year = referenceDay(options.referenceDate()).getYear();
        boolean formatted = options.formatted();
        return seeded(
                options.seed(),
                () ->
                        new Vehicle(
                                options.oldPlate()
                                        ? LicensePlate.generateOld(formatted)
                                        : LicensePlate.generate(),
                                Renavam.generate(),
                                RandomSource.randomInt(year - 20, year + 1)));
    }

    /**
     * Um cartão Visa fictício para testes, com as opções padrão.
     *
     * @return o cartão
     */
    public static TestPaymentCard paymentCard() {
        return paymentCard(PaymentCardOptions.defaults());
    }

    /**
     * Um cartão de pagamento fictício para testes: um número da bandeira que passa em Luhn e uma
     * data de validade. Nenhum emissor o criou, então ele não paga nada; use-o só onde um teste
     * precisa de um número bem formado.
     *
     * @param options semente, data de referência, bandeira e máscaras
     * @return o cartão
     * @throws IllegalArgumentException quando uma opção está fora do intervalo
     */
    public static TestPaymentCard paymentCard(PaymentCardOptions options) {
        int year = referenceDay(options.referenceDate()).getYear();
        boolean formatted = options.formatted();
        CardBrand brand = options.brand() == null ? CardBrand.VISA : options.brand();
        return seeded(
                options.seed(),
                () -> {
                    String number = PaymentCard.generate(brand, formatted);
                    String month = twoDigits(RandomSource.randomInt(1, 12));
                    String expiryYear = twoDigits((year + RandomSource.randomInt(1, 8)) % 100);
                    return new TestPaymentCard(number, brand, month + "/" + expiryYear);
                });
    }

    /**
     * Executa {@code action} com os sorteios de {@code seed}, ou com sorteios novos quando não há
     * semente.
     */
    private static <T> T seeded(Long seed, Supplier<T> action) {
        return seed == null ? action.get() : withSeed(seed, action);
    }

    /** Um item de {@code list}, sorteado. */
    private static <T> T pick(List<T> list) {
        return list.get(RandomSource.randomInt(0, list.size() - 1));
    }

    /** O dia a partir do qual as datas são contadas: a data ISO informada, ou hoje (UTC). */
    private static LocalDate referenceDay(String value) {
        return value == null ? LocalDate.now(ZoneOffset.UTC) : parseDate(value);
    }

    /** Lê uma data ISO ({@code YYYY-MM-DD}) de um dia real do calendário, do ano 1900 em diante. */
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
                "fake-data: the reference date must be a YYYY-MM-DD date from 1900 on, got \""
                        + value
                        + "\"");
    }

    /**
     * O estado informado, lido por {@link Uf#normalize(String)} (a regra de UF de todos os
     * pacotes), ou um sorteado.
     */
    private static String resolveUf(String uf) {
        if (uf == null) {
            return pick(Tables.UFS);
        }
        // O erro traz o valor dado com as letras ASCII em maiúscula, como nas outras linguagens.
        return Uf.normalize(uf)
                .orElseThrow(() ->
                        new ValidationException(
                                "fake-data", ReasonCode.UNKNOWN_UF, upperAscii(uf)));
    }

    /** Passa para maiúscula só as letras ASCII de a a z, como o strtoupper() de PHP faz. */
    private static String upperAscii(String value) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            int letter = LOWER.indexOf(c);
            out.append(letter >= 0 ? UPPER.charAt(letter) : c);
        }
        return out.toString();
    }

    /** Forma ASCII em minúsculas de um nome das tabelas, para endereços de e-mail. */
    private static String fold(String value) {
        StringBuilder out = new StringBuilder();
        for (char c : value.toLowerCase(Locale.ROOT).toCharArray()) {
            out.append(Tables.FOLD.getOrDefault(c, c));
        }
        return out.toString();
    }

    /**
     * Um CEP dentro das faixas de {@code uf}: cada prefixo de cinco dígitos das faixas tem a mesma
     * chance.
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
     * Os códigos de área cujo estado próprio é {@code uf} (o 61 é do DF, embora alcance Goiás
     * também).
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

    /**
     * Um título de eleitor emitido em {@code uf}: os títulos são sorteados até que um traga o
     * código do estado.
     */
    private static String voterIdFor(String uf) {
        String code = Tables.TITULO_UF_CODES.get(uf);
        String voterId;
        do {
            voterId = TituloEleitor.generate();
        } while (!voterId.substring(8, 10).equals(code));
        return voterId;
    }

    /** A chave PIX do tipo {@code type}, montada com os próprios dados da pessoa. */
    private static String pixKey(PersonPixType type, String cpf, String email, String mobile) {
        return switch (type) {
            case CPF -> Cpf.strip(cpf);
            case EMAIL -> email;
            case PHONE -> "+55" + Phone.strip(mobile);
            case EVP -> Pix.generate(PixKeyType.EVP);
        };
    }

    private static int checkAge(int age) {
        if (age < 18 || age > 100) {
            throw new IllegalArgumentException(
                    "fake-data: ages must be integers from 18 to 100, got " + age);
        }
        return age;
    }

    /** {@code value} (0 a 99) com dois dígitos. */
    private static String twoDigits(int value) {
        return value < 10 ? "0" + value : Integer.toString(value);
    }
}
